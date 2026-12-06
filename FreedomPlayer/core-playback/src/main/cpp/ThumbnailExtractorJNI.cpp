#include <jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <cmath>
#include <algorithm>
#include <vector>
#include <cstring>

extern "C" {
#include "libavformat/avformat.h"
#include "libavcodec/avcodec.h"
#include "libswscale/swscale.h"
#include "libavutil/imgutils.h"
#include "libavutil/pixdesc.h"
#include "libavutil/display.h"
}

#define TAG "FreedomThumbnailer"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)

static int getStreamRotation(AVStream *st) {
    if (!st) return 0;
    AVDictionaryEntry *tag = av_dict_get(st->metadata, "rotate", nullptr, 0);
    if (tag && tag->value) {
        int rot = atoi(tag->value);
        return (rot % 360 + 360) % 360;
    }
    if (st->codecpar) {
        for (int i = 0; i < st->codecpar->nb_coded_side_data; i++) {
            const AVPacketSideData *sd = &st->codecpar->coded_side_data[i];
            if (sd && sd->type == AV_PKT_DATA_DISPLAYMATRIX && sd->data) {
                int32_t *matrix = (int32_t *) sd->data;
                double scale[2];
                scale[0] = hypot((double) matrix[0], (double) matrix[1]);
                scale[1] = hypot((double) matrix[3], (double) matrix[4]);
                if (scale[0] != 0 && scale[1] != 0) {
                    double angle = -atan2((double) matrix[1] / scale[0], (double) matrix[0] / scale[0]) * 180.0 / 3.14159265358979323846;
                    int rot = (int) round(angle);
                    return (rot % 360 + 360) % 360;
                }
            }
        }
    }
    return 0;
}

static const AVCodec *findSoftwareDecoder(enum AVCodecID codecId) {
    // 1. Prioritize known pure-software decoders to bypass Android MediaCodec / v4l2m2m hardware wrappers
    switch (codecId) {
        case AV_CODEC_ID_VP9:
            if (const AVCodec *c = avcodec_find_decoder_by_name("vp9")) return c;
            break;
        case AV_CODEC_ID_AV1:
            if (const AVCodec *c = avcodec_find_decoder_by_name("libdav1d")) return c;
            if (const AVCodec *c = avcodec_find_decoder_by_name("av1")) return c;
            break;
        case AV_CODEC_ID_HEVC:
            if (const AVCodec *c = avcodec_find_decoder_by_name("hevc")) return c;
            break;
        case AV_CODEC_ID_H264:
            if (const AVCodec *c = avcodec_find_decoder_by_name("h264")) return c;
            break;
        case AV_CODEC_ID_VP8:
            if (const AVCodec *c = avcodec_find_decoder_by_name("vp8")) return c;
            break;
        default:
            break;
    }

    // 2. Scan available decoders, rejecting hardware wrappers (mediacodec / v4l2m2m)
    void *opaque = nullptr;
    const AVCodec *c = nullptr;
    while ((c = av_codec_iterate(&opaque))) {
        if (av_codec_is_decoder(c) && c->id == codecId) {
            if (strstr(c->name, "mediacodec") || strstr(c->name, "v4l2m2m")) {
                continue;
            }
            return c;
        }
    }

    // 3. Ultimate fallback
    return avcodec_find_decoder(codecId);
}

static bool scaleFrameToBitmap(
        JNIEnv *env,
        AVFrame *frame,
        jobject outBitmap,
        const AndroidBitmapInfo &bmpInfo,
        AVPixelFormat dstPixFmt,
        int rotation) {

    if (!frame || frame->width <= 0 || frame->height <= 0) return false;

    void *dstPixels = nullptr;
    if (AndroidBitmap_lockPixels(env, outBitmap, &dstPixels) < 0 || !dstPixels) {
        return false;
    }

    const int targetW = (int) bmpInfo.width;
    const int targetH = (int) bmpInfo.height;
    const int bytesPerPixel = (bmpInfo.format == ANDROID_BITMAP_FORMAT_RGBA_8888) ? 4 : 2;
    const int stridePixels = (int) (bmpInfo.stride / bytesPerPixel);
    const double targetAspect = (double) targetW / (double) targetH;

    const int rawW = frame->width;
    const int rawH = frame->height;
    const int rot = rotation;

    int cropX = 0;
    int cropY = 0;
    int cropW = rawW;
    int cropH = rawH;

    int scaleDestW = targetW;
    int scaleDestH = targetH;

    if (rot == 90 || rot == 270) {
        // Displayed orientation is vertical (rawH x rawW).
        scaleDestW = targetH;
        scaleDestH = targetW;

        double displayAspect = (double) rawH / (double) rawW;
        if (displayAspect > targetAspect) {
            int dispCropH = rawW;
            int dispCropW = (int) round(dispCropH * targetAspect);
            cropW = dispCropH;
            cropH = std::min(dispCropW, rawH);
        } else {
            int dispCropW = rawH;
            int dispCropH = (int) round(dispCropW / targetAspect);
            cropW = std::min(dispCropH, rawW);
            cropH = dispCropW;
        }
    } else {
        // Standard 0 or 180 degrees
        double displayAspect = (double) rawW / (double) rawH;
        if (displayAspect > targetAspect) {
            cropH = rawH;
            cropW = (int) round(cropH * targetAspect);
        } else {
            cropW = rawW;
            cropH = (int) round(cropW / targetAspect);
        }
    }

    // Align crop coordinates to even numbers for YUV subsampling safety
    cropW = std::min((cropW / 2) * 2, rawW);
    cropH = std::min((cropH / 2) * 2, rawH);
    cropX = std::max(0, ((rawW - cropW) / 4) * 2);
    cropY = std::max(0, ((rawH - cropH) / 4) * 2);

    // Prepare source plane pointers with crop offsets (depth-aware for 8-bit, 10-bit & 12-bit)
    uint8_t *srcData[4] = {nullptr};
    int srcLinesize[4] = {0};
    for (int i = 0; i < 4; i++) {
        srcData[i] = frame->data[i];
        srcLinesize[i] = frame->linesize[i];
    }

    const AVPixFmtDescriptor *desc = av_pix_fmt_desc_get((AVPixelFormat) frame->format);
    if (desc && (desc->flags & AV_PIX_FMT_FLAG_PLANAR)) {
        int hShift = desc->log2_chroma_w;
        int vShift = desc->log2_chroma_h;
        int bytesPerSample = (desc->comp[0].depth > 8) ? 2 : 1;
        srcData[0] += cropY * srcLinesize[0] + cropX * bytesPerSample;
        if (srcData[1]) srcData[1] += (cropY >> vShift) * srcLinesize[1] + (cropX >> hShift) * bytesPerSample;
        if (srcData[2]) srcData[2] += (cropY >> vShift) * srcLinesize[2] + (cropX >> hShift) * bytesPerSample;
    }

    // Helper: configure SwsContext with full dynamic range [0..255] and accurate color matrix
    auto configureColorspace = [](struct SwsContext *swsCtx, const AVFrame *f) {
        if (!swsCtx || !f) return;
        int srcRange = (f->color_range == AVCOL_RANGE_JPEG) ? 1 : 0;
        int dstRange = 1; // RGB/ARGB output is always full dynamic range [0..255]

        int swsCs = SWS_CS_ITU709;
        if (f->colorspace == AVCOL_SPC_BT2020_NCL || f->colorspace == AVCOL_SPC_BT2020_CL) {
            swsCs = SWS_CS_BT2020;
        } else if (f->colorspace == AVCOL_SPC_SMPTE170M || f->colorspace == AVCOL_SPC_BT470BG) {
            swsCs = SWS_CS_ITU601;
        } else if (f->colorspace == AVCOL_SPC_UNSPECIFIED || f->colorspace == AVCOL_SPC_RESERVED) {
            swsCs = (f->width >= 1024 || f->height >= 600) ? SWS_CS_ITU709 : SWS_CS_ITU601;
        }

        const int *invTbl = sws_getCoefficients(swsCs);
        const int *tbl = sws_getCoefficients(SWS_CS_ITU709);
        if (invTbl && tbl) {
            sws_setColorspaceDetails(swsCtx, invTbl, srcRange, tbl, dstRange, 0, 1 << 16, 1 << 16);
        }
    };

    bool ok = false;

    if (rot == 0) {
        // Zero rotation: scale directly into dstPixels with SWS_BICUBIC clarity & full color range!
        struct SwsContext *swsCtx = sws_getContext(
                cropW, cropH, (AVPixelFormat) frame->format,
                targetW, targetH, dstPixFmt,
                SWS_BICUBIC, nullptr, nullptr, nullptr);

        if (swsCtx) {
            configureColorspace(swsCtx, frame);
            uint8_t *dstData[4] = {(uint8_t *) dstPixels, nullptr, nullptr, nullptr};
            int dstLinesize[4] = {(int) bmpInfo.stride, 0, 0, 0};
            sws_scale(swsCtx, srcData, srcLinesize, 0, cropH, dstData, dstLinesize);
            sws_freeContext(swsCtx);
            ok = true;
        }
    } else {
        // Rotation required (90, 180, or 270): scale into temporary buffer then rotate
        std::vector<uint8_t> tempBuf(scaleDestW * scaleDestH * bytesPerPixel);
        struct SwsContext *swsCtx = sws_getContext(
                cropW, cropH, (AVPixelFormat) frame->format,
                scaleDestW, scaleDestH, dstPixFmt,
                SWS_BICUBIC, nullptr, nullptr, nullptr);

        if (swsCtx) {
            configureColorspace(swsCtx, frame);
            uint8_t *dstData[4] = {tempBuf.data(), nullptr, nullptr, nullptr};
            int dstLinesize[4] = {scaleDestW * bytesPerPixel, 0, 0, 0};
            sws_scale(swsCtx, srcData, srcLinesize, 0, cropH, dstData, dstLinesize);
            sws_freeContext(swsCtx);

            if (bytesPerPixel == 4) {
                const uint32_t *src = (const uint32_t *) tempBuf.data();
                uint32_t *out = (uint32_t *) dstPixels;
                if (rot == 90) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[(targetW - 1 - x) * scaleDestW + y];
                        }
                    }
                } else if (rot == 270) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[x * scaleDestW + (targetH - 1 - y)];
                        }
                    }
                } else if (rot == 180) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[(targetH - 1 - y) * scaleDestW + (targetW - 1 - x)];
                        }
                    }
                }
            } else {
                const uint16_t *src = (const uint16_t *) tempBuf.data();
                uint16_t *out = (uint16_t *) dstPixels;
                if (rot == 90) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[(targetW - 1 - x) * scaleDestW + y];
                        }
                    }
                } else if (rot == 270) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[x * scaleDestW + (targetH - 1 - y)];
                        }
                    }
                } else if (rot == 180) {
                    for (int y = 0; y < targetH; y++) {
                        for (int x = 0; x < targetW; x++) {
                            out[y * stridePixels + x] = src[(targetH - 1 - y) * scaleDestW + (targetW - 1 - x)];
                        }
                    }
                }
            }
            ok = true;
        }
    }

    AndroidBitmap_unlockPixels(env, outBitmap);
    return ok;
}

static bool isFrameUnderexposedOrBlack(const AVFrame *frame, int *outAvgLuma = nullptr) {
    if (!frame || !frame->data[0] || frame->width <= 0 || frame->height <= 0) return true;

    const AVPixFmtDescriptor *desc = av_pix_fmt_desc_get((AVPixelFormat) frame->format);
    bool isPlanar = desc && (desc->flags & AV_PIX_FMT_FLAG_PLANAR);
    if (!isPlanar) return false;

    bool isHighDepth = desc && (desc->comp[0].depth > 8);
    const int w = frame->width;
    const int h = frame->height;
    const int stride = frame->linesize[0];

    // Sample 5 representative points across the frame (center and 4 quadrants)
    if (isHighDepth) {
        const uint16_t *yPlane16 = (const uint16_t *) frame->data[0];
        int stride16 = stride / 2;
        int p1 = yPlane16[(h / 2) * stride16 + (w / 2)];
        int p2 = yPlane16[(h / 3) * stride16 + (w / 3)];
        int p3 = yPlane16[((h * 2) / 3) * stride16 + ((w * 2) / 3)];
        int p4 = yPlane16[(h / 3) * stride16 + ((w * 2) / 3)];
        int p5 = yPlane16[((h * 2) / 3) * stride16 + (w / 3)];
        int avg = (p1 + p2 + p3 + p4 + p5) / 5;
        if (outAvgLuma) *outAvgLuma = avg;
        // In 10-bit, studio black is 64; average < 180 is underexposed fade-in
        return (avg < 180);
    } else {
        const uint8_t *yPlane = frame->data[0];
        int p1 = yPlane[(h / 2) * stride + (w / 2)];
        int p2 = yPlane[(h / 3) * stride + (w / 3)];
        int p3 = yPlane[((h * 2) / 3) * stride + ((w * 2) / 3)];
        int p4 = yPlane[(h / 3) * stride + ((w * 2) / 3)];
        int p5 = yPlane[((h * 2) / 3) * stride + (w / 3)];
        int avg = (p1 + p2 + p3 + p4 + p5) / 5;
        if (outAvgLuma) *outAvgLuma = avg;
        // In 8-bit, studio black is 16; average < 45 is underexposed fade-in
        return (avg < 45);
    }
}

static bool readAndDecodeOneVideoFrame(
        JNIEnv *env,
        AVFormatContext *fmtCtx,
        int videoStreamIdx,
        AVCodecContext *codecCtx,
        AVPacket *pkt,
        AVFrame *frame,
        jobject outBitmap,
        const AndroidBitmapInfo &bmpInfo,
        AVPixelFormat dstPixFmt,
        int rotation,
        int maxVideoPackets,
        bool skipBlackFrames = true,
        int64_t targetPts = -1) {

    int videoPacketsRead = 0;
    int darkFramesSkipped = 0;
    AVFrame *bestFallback = av_frame_alloc();
    int bestFallbackLuma = -1;
    bool success = false;
    bool keyframeFound = false;

    // Discard non-keyframes at the decoder level until the first clean keyframe arrives
    codecCtx->skip_frame = AVDISCARD_NONKEY;

    while (av_read_frame(fmtCtx, pkt) >= 0) {
        if (pkt->stream_index == videoStreamIdx) {
            videoPacketsRead++;

            bool isKey = (pkt->flags & AV_PKT_FLAG_KEY) != 0;
            if (!keyframeFound) {
                if (!isKey) {
                    av_packet_unref(pkt);
                    if (videoPacketsRead >= maxVideoPackets) break;
                    continue; // Skip delta frames before first keyframe at zero CPU cost
                }
                keyframeFound = true;
                codecCtx->skip_frame = AVDISCARD_DEFAULT;
            }

            if (avcodec_send_packet(codecCtx, pkt) == 0) {
                while (avcodec_receive_frame(codecCtx, frame) == 0) {
                    int avgLuma = 0;
                    bool isDark = isFrameUnderexposedOrBlack(frame, &avgLuma);

                    if (skipBlackFrames && darkFramesSkipped < 35 && isDark) {
                        darkFramesSkipped++;
                        if (avgLuma > bestFallbackLuma) {
                            bestFallbackLuma = avgLuma;
                            av_frame_unref(bestFallback);
                            av_frame_ref(bestFallback, frame);
                        }
                        continue;
                    }

                    if (targetPts >= 0) {
                        int64_t pts = (frame->best_effort_timestamp != AV_NOPTS_VALUE) ? frame->best_effort_timestamp : frame->pts;
                        if (pts != AV_NOPTS_VALUE && pts < targetPts) {
                            // Retain current decoded frame as best fallback and continue decoding forward to target timestamp
                            av_frame_unref(bestFallback);
                            av_frame_ref(bestFallback, frame);
                            continue;
                        }
                    }

                    if (scaleFrameToBitmap(env, frame, outBitmap, bmpInfo, dstPixFmt, rotation)) {
                        av_packet_unref(pkt);
                        av_frame_free(&bestFallback);
                        return true;
                    }
                }
            }
            if (videoPacketsRead >= maxVideoPackets) {
                av_packet_unref(pkt);
                break;
            }
        }
        av_packet_unref(pkt);
    }

    // Flush any pending frame inside codec buffer (e.g. frame-threading or alt-ref superframes)
    avcodec_send_packet(codecCtx, nullptr);
    while (avcodec_receive_frame(codecCtx, frame) == 0) {
        int avgLuma = 0;
        bool isDark = isFrameUnderexposedOrBlack(frame, &avgLuma);

        if (skipBlackFrames && darkFramesSkipped < 35 && isDark) {
            darkFramesSkipped++;
            if (avgLuma > bestFallbackLuma) {
                bestFallbackLuma = avgLuma;
                av_frame_unref(bestFallback);
                av_frame_ref(bestFallback, frame);
            }
            continue;
        }

        if (targetPts >= 0) {
            int64_t pts = (frame->best_effort_timestamp != AV_NOPTS_VALUE) ? frame->best_effort_timestamp : frame->pts;
            if (pts != AV_NOPTS_VALUE && pts < targetPts) {
                av_frame_unref(bestFallback);
                av_frame_ref(bestFallback, frame);
                continue;
            }
        }

        if (scaleFrameToBitmap(env, frame, outBitmap, bmpInfo, dstPixFmt, rotation)) {
            av_frame_free(&bestFallback);
            return true;
        }
    }

    // Fallback: If all sampled frames were dark/fade-in, render the brightest one we found
    if (bestFallback && bestFallback->data[0] != nullptr) {
        if (scaleFrameToBitmap(env, bestFallback, outBitmap, bmpInfo, dstPixFmt, rotation)) {
            success = true;
        }
    }

    av_frame_free(&bestFallback);
    return success;
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_freedom_player_core_playback_NativeThumbnailer_nativeExtractFrame(
        JNIEnv *env,
        jclass /* clazz */,
        jstring filePath,
        jfloat targetPercent,
        jlong timeUs,
        jobject outBitmap,
        jboolean exactFrame) {

    if (!filePath || !outBitmap) {
        return JNI_FALSE;
    }

    AndroidBitmapInfo bmpInfo;
    if (AndroidBitmap_getInfo(env, outBitmap, &bmpInfo) < 0) {
        LOGE("Failed to get bitmap info");
        return JNI_FALSE;
    }

    AVPixelFormat dstPixFmt;
    if (bmpInfo.format == ANDROID_BITMAP_FORMAT_RGB_565) {
        dstPixFmt = AV_PIX_FMT_RGB565LE;
    } else if (bmpInfo.format == ANDROID_BITMAP_FORMAT_RGBA_8888) {
        dstPixFmt = AV_PIX_FMT_RGBA;
    } else {
        LOGE("Unsupported bitmap format: %d", bmpInfo.format);
        return JNI_FALSE;
    }

    const char *cPath = env->GetStringUTFChars(filePath, nullptr);
    if (!cPath) {
        return JNI_FALSE;
    }

    AVFormatContext *fmtCtx = nullptr;
    if (avformat_open_input(&fmtCtx, cPath, nullptr, nullptr) != 0) {
        LOGE("avformat_open_input failed for: %s", cPath);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    // Stream probe budget (2.0s analyze duration and 2MB probe for WebM clusters & tags)
    fmtCtx->max_analyze_duration = 2000000;
    fmtCtx->probesize = 1024 * 1024 * 2;

    if (avformat_find_stream_info(fmtCtx, nullptr) < 0) {
        LOGE("avformat_find_stream_info failed for: %s", cPath);
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    // --- Tier 0 Fast-Path: Embedded Cover Art / Attached Picture ---
    // If extracting a general video thumbnail (not seeking to an explicit non-zero timestamp),
    // prioritize official embedded poster art if present in container attachments (0ms, 100% creator quality).
    if (timeUs <= 0) {
        for (unsigned int i = 0; i < fmtCtx->nb_streams; i++) {
            AVStream *st = fmtCtx->streams[i];
            if (st && (st->disposition & AV_DISPOSITION_ATTACHED_PIC) && st->attached_pic.size > 0) {
                const AVCodec *attDec = findSoftwareDecoder(st->codecpar->codec_id);
                if (attDec) {
                    AVCodecContext *attCtx = avcodec_alloc_context3(attDec);
                    if (attCtx) {
                        if (avcodec_parameters_to_context(attCtx, st->codecpar) >= 0 &&
                            avcodec_open2(attCtx, attDec, nullptr) >= 0) {

                            AVFrame *attFrame = av_frame_alloc();
                            if (attFrame) {
                                if (avcodec_send_packet(attCtx, &st->attached_pic) == 0 &&
                                    avcodec_receive_frame(attCtx, attFrame) == 0) {

                                    int rot = getStreamRotation(st);
                                    bool ok = scaleFrameToBitmap(env, attFrame, outBitmap, bmpInfo, dstPixFmt, rot);
                                    av_frame_free(&attFrame);
                                    avcodec_free_context(&attCtx);
                                    if (ok) {
                                        LOGD("Tier 0 attached picture successfully extracted for: %s", cPath);
                                        avformat_close_input(&fmtCtx);
                                        env->ReleaseStringUTFChars(filePath, cPath);
                                        return JNI_TRUE;
                                    }
                                } else {
                                    av_frame_free(&attFrame);
                                }
                            }
                        }
                        avcodec_free_context(&attCtx);
                    }
                }
            }
        }
    }

    int videoStreamIdx = av_find_best_stream(fmtCtx, AVMEDIA_TYPE_VIDEO, -1, -1, nullptr, 0);
    if (videoStreamIdx < 0) {
        LOGE("No video stream found in: %s", cPath);
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    AVStream *videoStream = fmtCtx->streams[videoStreamIdx];
    AVCodecParameters *codecPar = videoStream->codecpar;

    int rotation = getStreamRotation(videoStream);

    const AVCodec *decoder = findSoftwareDecoder(codecPar->codec_id);
    if (!decoder) {
        LOGE("No software decoder found for codec_id: %d in: %s", codecPar->codec_id, cPath);
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }
    LOGD("Selected decoder: %s for codec_id: %d", decoder->name, codecPar->codec_id);

    AVCodecContext *codecCtx = avcodec_alloc_context3(decoder);
    if (!codecCtx) {
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    if (avcodec_parameters_to_context(codecCtx, codecPar) < 0) {
        LOGE("avcodec_parameters_to_context failed");
        avcodec_free_context(&codecCtx);
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    codecCtx->thread_count = 1;
    codecCtx->thread_type = FF_THREAD_SLICE | FF_THREAD_FRAME;
    codecCtx->flags2 |= AV_CODEC_FLAG2_FAST;

    if (avcodec_open2(codecCtx, decoder, nullptr) < 0) {
        LOGE("avcodec_open2 failed for decoder: %s", decoder->name);
        avcodec_free_context(&codecCtx);
        avformat_close_input(&fmtCtx);
        env->ReleaseStringUTFChars(filePath, cPath);
        return JNI_FALSE;
    }

    int64_t seekTimeUs = 0;
    int64_t streamDurationUs = 0;
    if (videoStream->duration > 0 && videoStream->time_base.den > 0) {
        streamDurationUs = av_rescale_q(videoStream->duration, videoStream->time_base, AV_TIME_BASE_Q);
    }
    int64_t totalDurationUs = (fmtCtx->duration > 0) ? fmtCtx->duration : streamDurationUs;

    if (targetPercent > 0.0f && totalDurationUs > 0) {
        seekTimeUs = (int64_t)(totalDurationUs * targetPercent);
    } else if (timeUs > 0) {
        seekTimeUs = timeUs;
    }

    if (totalDurationUs > 2000000) {
        if (seekTimeUs > totalDurationUs - 1000000) {
            seekTimeUs = totalDurationUs - 1000000;
        }
    }

    AVPacket *pkt = av_packet_alloc();
    AVFrame *frame = av_frame_alloc();
    bool frameDecoded = false;

    // Pass 1: Seek to target percentage
    if (seekTimeUs > 0) {
        int64_t targetPts = (videoStream->time_base.den > 0)
                ? av_rescale_q(seekTimeUs, AV_TIME_BASE_Q, videoStream->time_base)
                : seekTimeUs;

        int seekRes = -1;
        // 1. Primary: Stream-level backward seek to keyframe at or before targetPts
        if (videoStream->time_base.den > 0) {
            seekRes = av_seek_frame(fmtCtx, videoStreamIdx, targetPts, AVSEEK_FLAG_BACKWARD);
        }

        // 2. Fallback: Container-level backward seek
        if (seekRes < 0) {
            seekRes = av_seek_frame(fmtCtx, -1, seekTimeUs, AVSEEK_FLAG_BACKWARD);
        }

        // 3. Fallback: Container-level range seek for unindexed Matroska/WebM
        if (seekRes < 0) {
            seekRes = avformat_seek_file(fmtCtx, -1, 0, seekTimeUs, INT64_MAX, 0);
        }

        if (seekRes >= 0) {
            avcodec_flush_buffers(codecCtx);
            // Middle-of-video seek: skipBlackFrames = false to render frame right at target location
            // 600 packet budget accommodates long GOP intervals (~24s) while discarding delta frames at 0 CPU cost
            // When exactFrame is false (scrubber / filmstrip), targetPtsForForwardDecode is -1 to grab the keyframe instantly in ~5ms.
            // When exactFrame is true (e.g. precise bookmarks), decode forward to targetPts!
            int64_t targetPtsForForwardDecode = (exactFrame && timeUs > 0) ? targetPts : -1;
            frameDecoded = readAndDecodeOneVideoFrame(env, fmtCtx, videoStreamIdx, codecCtx,
                                                      pkt, frame, outBitmap, bmpInfo, dstPixFmt, rotation, 600, false, targetPtsForForwardDecode);
        }
    }

    // Pass 2: Fallback to beginning of stream (Rewind via format / byte level for unindexed WebM)
    if (!frameDecoded) {
        int seekRes = av_seek_frame(fmtCtx, videoStreamIdx, 0, AVSEEK_FLAG_BACKWARD);
        if (seekRes < 0) {
            seekRes = av_seek_frame(fmtCtx, -1, 0, AVSEEK_FLAG_ANY);
        }
        if (seekRes < 0 && fmtCtx->pb) {
            avio_seek(fmtCtx->pb, 0, SEEK_SET);
        }
        avcodec_flush_buffers(codecCtx);

        // Intro fallback: skipBlackFrames = true to step past black intro fade
        frameDecoded = readAndDecodeOneVideoFrame(env, fmtCtx, videoStreamIdx, codecCtx,
                                                  pkt, frame, outBitmap, bmpInfo, dstPixFmt, rotation, 250, true);
    }

    av_frame_free(&frame);
    av_packet_free(&pkt);
    avcodec_free_context(&codecCtx);
    avformat_close_input(&fmtCtx);
    env->ReleaseStringUTFChars(filePath, cPath);

    return frameDecoded ? JNI_TRUE : JNI_FALSE;
}

