package com.freedom.player.core.ui.settings

import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.R

/**
 * Data model for a selectable icon glyph variant option.
 */
data class StudioIconVariantOption(
    val id: String,
    val label: String,
    val drawableRes: Int,
    val description: String = ""
)

/**
 * Single source of truth for token icon resolution across all 6 Master Icon Suites
 * and all 7 Catalog Packs (Material 3, Phosphor, YouTube Cinema, Morphe/YT,
 * Classic/MX, Material Symbols, Freedom Canvas).
 */
object StudioIconVariants {

    fun getVariants(canonicalId: String, iconSet: String = StudioIconSet.MATERIAL_3): List<StudioIconVariantOption> {
        return StudioIconRegistry.getContextualRecommendations(canonicalId, iconSet)
    }

    fun getDefaultDrawable(canonicalId: String): Int =
        getDefaultDrawableOrNull(canonicalId) ?: R.drawable.ic_m3_settings

    fun getDefaultDrawableOrNull(canonicalId: String): Int? {
        return when (canonicalId) {
            "play_pause" -> R.drawable.ic_m3_play
            "prev" -> R.drawable.ic_m3_prev
            "next" -> R.drawable.ic_m3_next
            "seek_back_10" -> R.drawable.ic_m3_seek_back_10
            "seek_fwd_10" -> R.drawable.ic_m3_seek_fwd_10
            "back" -> R.drawable.ic_m3_back
            "overflow_menu" -> R.drawable.ic_m3_overflow
            "subtitles" -> R.drawable.ic_m3_subtitles_outline
            "quality" -> R.drawable.ic_m3_tune
            "cast" -> R.drawable.ic_m3_cast
            "aspect_ratio" -> R.drawable.ic_m3_aspect_ratio
            "loop" -> R.drawable.ic_m3_loop
            "mute" -> R.drawable.ic_m3_mute
            "pip" -> R.drawable.ic_m3_pip
            "bookmark" -> R.drawable.ic_m3_bookmark
            "playlist" -> R.drawable.ic_phosphor_list_bullets_regular
            "audio_track" -> R.drawable.ic_m3_audio_track
            "background_play" -> R.drawable.ic_m3_background_play
            "floating_pin" -> R.drawable.ic_m3_floating_pin
            "rotate" -> R.drawable.ic_m3_rotate
            "video_rotation_flip" -> R.drawable.ic_screen_rotation_alt
            "lock" -> R.drawable.ic_m3_lock
            "shuffle" -> R.drawable.ic_m3_shuffle
            "screenshot" -> R.drawable.ic_m3_screenshot
            "equalizer" -> R.drawable.ic_m3_equalizer
            "interface_layout" -> R.drawable.ic_m3_interface_layout
            "media_info" -> R.drawable.ic_m3_media_info
            "share" -> R.drawable.ic_m3_share
            "dropdown_chevron" -> R.drawable.ic_m3_dropdown_chevron
            "quick_actions" -> R.drawable.ic_m3_floating_pin
            "chapters", "chapter_pill" -> R.drawable.ic_m3_chapters
            "super_button" -> R.drawable.ic_m3_aspect_ratio
            else -> null
        }
    }

    fun getSharpDrawable(canonicalId: String): Int =
        getSharpDrawableOrNull(canonicalId) ?: R.drawable.ic_m3_settings

    fun getSharpDrawableOrNull(canonicalId: String): Int? {
        return when (canonicalId) {
            "play_pause" -> R.drawable.ic_sharp_play
            "prev" -> R.drawable.ic_sharp_prev
            "next" -> R.drawable.ic_sharp_next
            "seek_back_10" -> R.drawable.ic_sharp_seek_back_10
            "seek_fwd_10" -> R.drawable.ic_sharp_seek_fwd_10
            "back" -> R.drawable.ic_sharp_back
            "overflow_menu" -> R.drawable.ic_sharp_overflow
            "subtitles" -> R.drawable.ic_sharp_subtitles_outline
            "quality" -> R.drawable.ic_m3_tune
            "cast" -> R.drawable.ic_sharp_cast
            "aspect_ratio" -> R.drawable.ic_sharp_aspect_ratio
            "loop" -> R.drawable.ic_sharp_loop
            "mute" -> R.drawable.ic_sharp_mute
            "pip" -> R.drawable.ic_sharp_pip
            "bookmark" -> R.drawable.ic_sharp_bookmark_border
            "audio_track" -> R.drawable.ic_sharp_audio_track
            "background_play" -> R.drawable.ic_sharp_background_play
            "floating_pin" -> R.drawable.ic_m3_floating_pin
            "rotate" -> R.drawable.ic_sharp_rotate
            "video_rotation_flip" -> R.drawable.ic_screen_rotation_alt
            "lock" -> R.drawable.ic_sharp_lock
            "shuffle" -> R.drawable.ic_sharp_shuffle
            "screenshot" -> R.drawable.ic_sharp_screenshot
            "equalizer" -> R.drawable.ic_sharp_equalizer
            "interface_layout" -> R.drawable.ic_m3_interface_layout
            "media_info" -> R.drawable.ic_m3_media_info
            "share" -> R.drawable.ic_sharp_share
            "dropdown_chevron" -> R.drawable.ic_sharp_dropdown_chevron
            "quick_actions" -> R.drawable.ic_m3_floating_pin
            "chapters", "chapter_pill" -> R.drawable.ic_sharp_chapters
            "super_button" -> R.drawable.ic_sharp_aspect_ratio
            else -> null
        }
    }

    /**
     * Morphe / Original YouTube vectors with style-matched fallback to YouTube Cinema Sharp.
     */
    fun getMorpheYtDrawableOrNull(canonicalId: String): Int? {
        return when (canonicalId) {
            "play_pause" -> R.drawable.yt_ic_play
            "prev" -> R.drawable.yt_ic_skip_previous
            "next" -> R.drawable.yt_ic_skip_next
            "seek_back_10" -> R.drawable.morphe_sb_backward
            "seek_fwd_10" -> R.drawable.morphe_sb_forward
            "back" -> R.drawable.morphe_settings_toolbar_arrow_left_bold
            "subtitles" -> R.drawable.yt_ic_closed_caption
            "aspect_ratio" -> R.drawable.yt_ic_fullscreen_enter
            "overflow_menu" -> R.drawable.yt_ic_gear
            "dropdown_chevron" -> R.drawable.yt_ic_chevron_right
            "speed" -> R.drawable.morphe_ic_sc_speed
            "mute" -> R.drawable.morphe_ic_sc_volume_mute
            else -> getSharpDrawableOrNull(canonicalId)
        }
    }

    /**
     * Classic / MX Style vectors with style-matched fallback to Material 3 Rounded.
     */
    fun getClassicMxDrawableOrNull(canonicalId: String): Int? {
        return when (canonicalId) {
            "play_pause" -> R.drawable.ic_play
            "prev" -> R.drawable.ic_skip_prev
            "next" -> R.drawable.ic_skip_next
            "back" -> R.drawable.ic_arrow_left
            "subtitles" -> R.drawable.ic_subtitle_track
            "aspect_ratio" -> R.drawable.ic_aspect_ratio
            "loop" -> R.drawable.ic_loop_off
            "mute" -> R.drawable.ic_mute
            "pip" -> R.drawable.ic_pip
            "audio_track" -> R.drawable.ic_audiotrack
            "background_play" -> R.drawable.ic_headset
            "floating_pin" -> R.drawable.ic_pin
            "rotate", "video_rotation_flip" -> R.drawable.ic_screen_rotation_alt
            "lock" -> R.drawable.ic_lock
            else -> getDefaultDrawableOrNull(canonicalId)
        }
    }

    /**
     * Freedom Canvas & Material Symbols vectors with style-matched fallback to Material 3 Rounded.
     */
    fun getFreedomCanvasDrawableOrNull(canonicalId: String): Int? {
        return when (canonicalId) {
            "cast" -> R.drawable.ic_freedom_cast_tv
            "subtitles" -> R.drawable.ic_freedom_closed_captions
            "aspect_ratio" -> R.drawable.ic_freedom_aspect_ratio
            "loop" -> R.drawable.ic_freedom_loop_arrows
            "bookmark" -> R.drawable.ic_freedom_bookmark_ribbon
            "audio_track" -> R.drawable.ic_freedom_audio_wave
            "background_play" -> R.drawable.ic_freedom_headphones
            "rotate" -> R.drawable.ic_freedom_screen_rotate
            "lock" -> R.drawable.ic_ms_lock
            "shuffle" -> R.drawable.ic_ms_shuffle
            "screenshot" -> R.drawable.ic_ms_screenshot
            "equalizer" -> R.drawable.ic_freedom_equalizer_sliders
            "interface_layout" -> R.drawable.ic_freedom_interface_grid
            "media_info" -> R.drawable.ic_freedom_info_circle
            "share" -> R.drawable.ic_freedom_share_nodes
            "overflow_menu" -> R.drawable.ic_freedom_settings_gear
            "hw_decoder" -> R.drawable.ic_freedom_hardware_chip
            "speed" -> R.drawable.ic_freedom_speed_gauge
            "super_button" -> R.drawable.ic_freedom_super_reticle
            else -> getDefaultDrawableOrNull(canonicalId)
        }
    }

    /**
     * Resolves the exact Phosphor vector asset across 5 standardized stroke weights
     * (thin, light, regular, bold, fill).
     */
    fun getPhosphorDrawable(nameOrCanonicalId: String, weight: String? = null, isFilled: Boolean = false): Int {
        val cleanWeight = if (isFilled) "fill" else when (weight?.lowercase()) {
            "thin" -> "thin"
            "light" -> "light"
            "bold" -> "bold"
            "fill" -> "fill"
            else -> "regular"
        }
        return getPhosphorDrawableOrNull(nameOrCanonicalId, cleanWeight, isFilled) ?: when (cleanWeight) {
            "thin" -> R.drawable.ic_phosphor_gear_thin
            "light" -> R.drawable.ic_phosphor_gear_light
            "bold" -> R.drawable.ic_phosphor_gear_bold
            "fill" -> R.drawable.ic_phosphor_gear_fill
            else -> R.drawable.ic_phosphor_gear_regular
        }
    }

    fun getPhosphorDrawableOrNull(nameOrCanonicalId: String, weight: String? = null, isFilled: Boolean = false): Int? {
        val cleanWeight = if (isFilled) "fill" else when (weight?.lowercase()) {
            "thin" -> "thin"
            "light" -> "light"
            "bold" -> "bold"
            "fill" -> "fill"
            else -> "regular"
        }
        return when (nameOrCanonicalId.lowercase()) {
            "play", "play_pause" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_play_thin
                "light" -> R.drawable.ic_phosphor_play_light
                "bold" -> R.drawable.ic_phosphor_play_bold
                "fill" -> R.drawable.ic_phosphor_play_fill
                else -> R.drawable.ic_phosphor_play_regular
            }
            "pause" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_pause_thin
                "light" -> R.drawable.ic_phosphor_pause_light
                "bold" -> R.drawable.ic_phosphor_pause_bold
                "fill" -> R.drawable.ic_phosphor_pause_fill
                else -> R.drawable.ic_phosphor_pause_regular
            }
            "skip_back", "prev" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_skip_back_thin
                "light" -> R.drawable.ic_phosphor_skip_back_light
                "bold" -> R.drawable.ic_phosphor_skip_back_bold
                "fill" -> R.drawable.ic_phosphor_skip_back_fill
                else -> R.drawable.ic_phosphor_skip_back_regular
            }
            "skip_forward", "next" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_skip_forward_thin
                "light" -> R.drawable.ic_phosphor_skip_forward_light
                "bold" -> R.drawable.ic_phosphor_skip_forward_bold
                "fill" -> R.drawable.ic_phosphor_skip_forward_fill
                else -> R.drawable.ic_phosphor_skip_forward_regular
            }
            "fast_forward" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_fast_forward_thin
                "light" -> R.drawable.ic_phosphor_fast_forward_light
                "bold" -> R.drawable.ic_phosphor_fast_forward_bold
                "fill" -> R.drawable.ic_phosphor_fast_forward_fill
                else -> R.drawable.ic_phosphor_fast_forward_regular
            }
            "rewind" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_rewind_thin
                "light" -> R.drawable.ic_phosphor_rewind_light
                "bold" -> R.drawable.ic_phosphor_rewind_bold
                "fill" -> R.drawable.ic_phosphor_rewind_fill
                else -> R.drawable.ic_phosphor_rewind_regular
            }
            "arrow_counter_clockwise", "seek_back_10" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrow_counter_clockwise_thin
                "light" -> R.drawable.ic_phosphor_arrow_counter_clockwise_light
                "bold" -> R.drawable.ic_phosphor_arrow_counter_clockwise_bold
                "fill" -> R.drawable.ic_phosphor_arrow_counter_clockwise_fill
                else -> R.drawable.ic_phosphor_arrow_counter_clockwise_regular
            }
            "arrow_clockwise", "seek_fwd_10" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrow_clockwise_thin
                "light" -> R.drawable.ic_phosphor_arrow_clockwise_light
                "bold" -> R.drawable.ic_phosphor_arrow_clockwise_bold
                "fill" -> R.drawable.ic_phosphor_arrow_clockwise_fill
                else -> R.drawable.ic_phosphor_arrow_clockwise_regular
            }
            "arrow_left", "back" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrow_left_thin
                "light" -> R.drawable.ic_phosphor_arrow_left_light
                "bold" -> R.drawable.ic_phosphor_arrow_left_bold
                "fill" -> R.drawable.ic_phosphor_arrow_left_fill
                else -> R.drawable.ic_phosphor_arrow_left_regular
            }
            "caret_left" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_caret_left_thin
                "light" -> R.drawable.ic_phosphor_caret_left_light
                "bold" -> R.drawable.ic_phosphor_caret_left_bold
                "fill" -> R.drawable.ic_phosphor_caret_left_fill
                else -> R.drawable.ic_phosphor_caret_left_regular
            }
            "dots_three_vertical", "overflow_menu" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_dots_three_vertical_thin
                "light" -> R.drawable.ic_phosphor_dots_three_vertical_light
                "bold" -> R.drawable.ic_phosphor_dots_three_vertical_bold
                "fill" -> R.drawable.ic_phosphor_dots_three_vertical_fill
                else -> R.drawable.ic_phosphor_dots_three_vertical_regular
            }
            "closed_captioning", "subtitles" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_closed_captioning_thin
                "light" -> R.drawable.ic_phosphor_closed_captioning_light
                "bold" -> R.drawable.ic_phosphor_closed_captioning_bold
                "fill" -> R.drawable.ic_phosphor_closed_captioning_fill
                else -> R.drawable.ic_phosphor_closed_captioning_regular
            }
            "screencast", "cast" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_screencast_thin
                "light" -> R.drawable.ic_phosphor_screencast_light
                "bold" -> R.drawable.ic_phosphor_screencast_bold
                "fill" -> R.drawable.ic_phosphor_screencast_fill
                else -> R.drawable.ic_phosphor_screencast_regular
            }
            "corners_out", "aspect_ratio" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_corners_out_thin
                "light" -> R.drawable.ic_phosphor_corners_out_light
                "bold" -> R.drawable.ic_phosphor_corners_out_bold
                "fill" -> R.drawable.ic_phosphor_corners_out_fill
                else -> R.drawable.ic_phosphor_corners_out_regular
            }
            "repeat", "loop" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_repeat_thin
                "light" -> R.drawable.ic_phosphor_repeat_light
                "bold" -> R.drawable.ic_phosphor_repeat_bold
                "fill" -> R.drawable.ic_phosphor_repeat_fill
                else -> R.drawable.ic_phosphor_repeat_regular
            }
            "repeat_once", "loop_one" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_repeat_once_thin
                "light" -> R.drawable.ic_phosphor_repeat_once_light
                "bold" -> R.drawable.ic_phosphor_repeat_once_bold
                "fill" -> R.drawable.ic_phosphor_repeat_once_fill
                else -> R.drawable.ic_phosphor_repeat_once_regular
            }
            "speaker_simple_slash", "speaker_slash", "mute" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_speaker_simple_slash_thin
                "light" -> R.drawable.ic_phosphor_speaker_simple_slash_light
                "bold" -> R.drawable.ic_phosphor_speaker_simple_slash_bold
                "fill" -> R.drawable.ic_phosphor_speaker_simple_slash_fill
                else -> R.drawable.ic_phosphor_speaker_simple_slash_regular
            }
            "speaker_simple_high", "volume_up" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_speaker_simple_high_thin
                "light" -> R.drawable.ic_phosphor_speaker_simple_high_light
                "bold" -> R.drawable.ic_phosphor_speaker_simple_high_bold
                "fill" -> R.drawable.ic_phosphor_speaker_simple_high_fill
                else -> R.drawable.ic_phosphor_speaker_simple_high_regular
            }
            "speaker_high" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_speaker_high_thin
                "light" -> R.drawable.ic_phosphor_speaker_high_light
                "bold" -> R.drawable.ic_phosphor_speaker_high_bold
                "fill" -> R.drawable.ic_phosphor_speaker_high_fill
                else -> R.drawable.ic_phosphor_speaker_high_regular
            }
            "picture_in_picture", "pip" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_picture_in_picture_thin
                "light" -> R.drawable.ic_phosphor_picture_in_picture_light
                "bold" -> R.drawable.ic_phosphor_picture_in_picture_bold
                "fill" -> R.drawable.ic_phosphor_picture_in_picture_fill
                else -> R.drawable.ic_phosphor_picture_in_picture_regular
            }
            "bookmark_simple" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_bookmark_simple_thin
                "light" -> R.drawable.ic_phosphor_bookmark_simple_light
                "bold" -> R.drawable.ic_phosphor_bookmark_simple_bold
                "fill" -> R.drawable.ic_phosphor_bookmark_simple_fill
                else -> R.drawable.ic_phosphor_bookmark_simple_regular
            }
            "bookmark" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_bookmark_thin
                "light" -> R.drawable.ic_phosphor_bookmark_light
                "bold" -> R.drawable.ic_phosphor_bookmark_bold
                "fill" -> R.drawable.ic_phosphor_bookmark_fill
                else -> R.drawable.ic_phosphor_bookmark_regular
            }
            "music_notes", "audio_track" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_music_notes_thin
                "light" -> R.drawable.ic_phosphor_music_notes_light
                "bold" -> R.drawable.ic_phosphor_music_notes_bold
                "fill" -> R.drawable.ic_phosphor_music_notes_fill
                else -> R.drawable.ic_phosphor_music_notes_regular
            }
            "headphones", "background_play" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_headphones_thin
                "light" -> R.drawable.ic_phosphor_headphones_light
                "bold" -> R.drawable.ic_phosphor_headphones_bold
                "fill" -> R.drawable.ic_phosphor_headphones_fill
                else -> R.drawable.ic_phosphor_headphones_regular
            }
            "push_pin", "floating_pin" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_push_pin_thin
                "light" -> R.drawable.ic_phosphor_push_pin_light
                "bold" -> R.drawable.ic_phosphor_push_pin_bold
                "fill" -> R.drawable.ic_phosphor_push_pin_fill
                else -> R.drawable.ic_phosphor_push_pin_regular
            }
            "arrows_clockwise", "rotate", "video_rotation_flip" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrows_clockwise_thin
                "light" -> R.drawable.ic_phosphor_arrows_clockwise_light
                "bold" -> R.drawable.ic_phosphor_arrows_clockwise_bold
                "fill" -> R.drawable.ic_phosphor_arrows_clockwise_fill
                else -> R.drawable.ic_phosphor_arrows_clockwise_regular
            }
            "flip_horizontal" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_flip_horizontal_thin
                "light" -> R.drawable.ic_phosphor_flip_horizontal_light
                "bold" -> R.drawable.ic_phosphor_flip_horizontal_bold
                "fill" -> R.drawable.ic_phosphor_flip_horizontal_fill
                else -> R.drawable.ic_phosphor_flip_horizontal_regular
            }
            "lock_simple", "lock" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_lock_simple_thin
                "light" -> R.drawable.ic_phosphor_lock_simple_light
                "bold" -> R.drawable.ic_phosphor_lock_simple_bold
                "fill" -> R.drawable.ic_phosphor_lock_simple_fill
                else -> R.drawable.ic_phosphor_lock_simple_regular
            }
            "lock_simple_open", "lock_open" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_lock_simple_open_thin
                "light" -> R.drawable.ic_phosphor_lock_simple_open_light
                "bold" -> R.drawable.ic_phosphor_lock_simple_open_bold
                "fill" -> R.drawable.ic_phosphor_lock_simple_open_fill
                else -> R.drawable.ic_phosphor_lock_simple_open_regular
            }
            "shuffle" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_shuffle_thin
                "light" -> R.drawable.ic_phosphor_shuffle_light
                "bold" -> R.drawable.ic_phosphor_shuffle_bold
                "fill" -> R.drawable.ic_phosphor_shuffle_fill
                else -> R.drawable.ic_phosphor_shuffle_regular
            }
            "camera", "screenshot" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_camera_thin
                "light" -> R.drawable.ic_phosphor_camera_light
                "bold" -> R.drawable.ic_phosphor_camera_bold
                "fill" -> R.drawable.ic_phosphor_camera_fill
                else -> R.drawable.ic_phosphor_camera_regular
            }
            "equalizer", "sliders" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_sliders_thin
                "light" -> R.drawable.ic_phosphor_sliders_light
                "bold" -> R.drawable.ic_phosphor_sliders_bold
                "fill" -> R.drawable.ic_phosphor_sliders_fill
                else -> R.drawable.ic_phosphor_sliders_regular
            }
            "interface_layout", "frame_corners" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_frame_corners_thin
                "light" -> R.drawable.ic_phosphor_frame_corners_light
                "bold" -> R.drawable.ic_phosphor_frame_corners_bold
                "fill" -> R.drawable.ic_phosphor_frame_corners_fill
                else -> R.drawable.ic_phosphor_frame_corners_regular
            }
            "media_info", "info" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_info_thin
                "light" -> R.drawable.ic_phosphor_info_light
                "bold" -> R.drawable.ic_phosphor_info_bold
                "fill" -> R.drawable.ic_phosphor_info_fill
                else -> R.drawable.ic_phosphor_info_regular
            }
            "share", "share_network" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_share_network_thin
                "light" -> R.drawable.ic_phosphor_share_network_light
                "bold" -> R.drawable.ic_phosphor_share_network_bold
                "fill" -> R.drawable.ic_phosphor_share_network_fill
                else -> R.drawable.ic_phosphor_share_network_regular
            }
            "dropdown_chevron", "caret_down" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_caret_down_thin
                "light" -> R.drawable.ic_phosphor_caret_down_light
                "bold" -> R.drawable.ic_phosphor_caret_down_bold
                "fill" -> R.drawable.ic_phosphor_caret_down_fill
                else -> R.drawable.ic_phosphor_caret_down_regular
            }
            "quick_actions", "sparkle" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_sparkle_thin
                "light" -> R.drawable.ic_phosphor_sparkle_light
                "bold" -> R.drawable.ic_phosphor_sparkle_bold
                "fill" -> R.drawable.ic_phosphor_sparkle_fill
                else -> R.drawable.ic_phosphor_sparkle_regular
            }
            "chapters", "chapter_pill", "list_bullets" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_list_bullets_thin
                "light" -> R.drawable.ic_phosphor_list_bullets_light
                "bold" -> R.drawable.ic_phosphor_list_bullets_bold
                "fill" -> R.drawable.ic_phosphor_list_bullets_fill
                else -> R.drawable.ic_phosphor_list_bullets_regular
            }
            "list_dashes" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_list_dashes_thin
                "light" -> R.drawable.ic_phosphor_list_dashes_light
                "bold" -> R.drawable.ic_phosphor_list_dashes_bold
                "fill" -> R.drawable.ic_phosphor_list_dashes_fill
                else -> R.drawable.ic_phosphor_list_dashes_regular
            }
            "speed", "speedometer" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_speedometer_thin
                "light" -> R.drawable.ic_phosphor_speedometer_light
                "bold" -> R.drawable.ic_phosphor_speedometer_bold
                "fill" -> R.drawable.ic_phosphor_speedometer_fill
                else -> R.drawable.ic_phosphor_speedometer_regular
            }
            "hw_decoder", "faders" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_faders_thin
                "light" -> R.drawable.ic_phosphor_faders_light
                "bold" -> R.drawable.ic_phosphor_faders_bold
                "fill" -> R.drawable.ic_phosphor_faders_fill
                else -> R.drawable.ic_phosphor_faders_regular
            }
            "crop" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_crop_thin
                "light" -> R.drawable.ic_phosphor_crop_light
                "bold" -> R.drawable.ic_phosphor_crop_bold
                "fill" -> R.drawable.ic_phosphor_crop_fill
                else -> R.drawable.ic_phosphor_crop_regular
            }
            "aperture" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_aperture_thin
                "light" -> R.drawable.ic_phosphor_aperture_light
                "bold" -> R.drawable.ic_phosphor_aperture_bold
                "fill" -> R.drawable.ic_phosphor_aperture_fill
                else -> R.drawable.ic_phosphor_aperture_regular
            }
            "lightning" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_lightning_thin
                "light" -> R.drawable.ic_phosphor_lightning_light
                "bold" -> R.drawable.ic_phosphor_lightning_bold
                "fill" -> R.drawable.ic_phosphor_lightning_fill
                else -> R.drawable.ic_phosphor_lightning_regular
            }
            "gauge" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_gauge_thin
                "light" -> R.drawable.ic_phosphor_gauge_light
                "bold" -> R.drawable.ic_phosphor_gauge_bold
                "fill" -> R.drawable.ic_phosphor_gauge_fill
                else -> R.drawable.ic_phosphor_gauge_regular
            }
            "waveform" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_waveform_thin
                "light" -> R.drawable.ic_phosphor_waveform_light
                "bold" -> R.drawable.ic_phosphor_waveform_bold
                "fill" -> R.drawable.ic_phosphor_waveform_fill
                else -> R.drawable.ic_phosphor_waveform_regular
            }
            "target" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_target_thin
                "light" -> R.drawable.ic_phosphor_target_light
                "bold" -> R.drawable.ic_phosphor_target_bold
                "fill" -> R.drawable.ic_phosphor_target_fill
                else -> R.drawable.ic_phosphor_target_regular
            }
            "crosshair", "super_button" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_crosshair_thin
                "light" -> R.drawable.ic_phosphor_crosshair_light
                "bold" -> R.drawable.ic_phosphor_crosshair_bold
                "fill" -> R.drawable.ic_phosphor_crosshair_fill
                else -> R.drawable.ic_phosphor_crosshair_regular
            }
            "arrows_cardinal", "cardinal" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrows_cardinal_thin
                "light" -> R.drawable.ic_phosphor_arrows_cardinal_light
                "bold" -> R.drawable.ic_phosphor_arrows_cardinal_bold
                "fill" -> R.drawable.ic_phosphor_arrows_cardinal_fill
                else -> R.drawable.ic_phosphor_arrows_cardinal_regular
            }
            "arrows_out_cardinal", "arrows-out-cardinal" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrows_out_cardinal_thin
                "light" -> R.drawable.ic_phosphor_arrows_out_cardinal_light
                "bold" -> R.drawable.ic_phosphor_arrows_out_cardinal_bold
                "fill" -> R.drawable.ic_phosphor_arrows_out_cardinal_fill
                else -> R.drawable.ic_phosphor_arrows_out_cardinal_regular
            }
            "gear" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_gear_thin
                "light" -> R.drawable.ic_phosphor_gear_light
                "bold" -> R.drawable.ic_phosphor_gear_bold
                "fill" -> R.drawable.ic_phosphor_gear_fill
                else -> R.drawable.ic_phosphor_gear_regular
            }
            else -> null
        }
    }

    /**
     * Resolves the exact Phosphor vector asset for the Super Button based on variant and stroke weight.
     */
    fun resolveSuperButtonDrawable(variant: String?, weight: String?): Int {
        val cleanWeight = when (weight?.lowercase()) {
            "thin" -> "thin"
            "light" -> "light"
            "bold" -> "bold"
            "fill" -> "fill"
            else -> "regular"
        }
        return when (variant?.lowercase()) {
            "target" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_target_thin
                "light" -> R.drawable.ic_phosphor_target_light
                "bold" -> R.drawable.ic_phosphor_target_bold
                "fill" -> R.drawable.ic_phosphor_target_fill
                else -> R.drawable.ic_phosphor_target_regular
            }
            "arrows_cardinal", "arrows-out-cardinal", "cardinal" -> when (cleanWeight) {
                "thin" -> R.drawable.ic_phosphor_arrows_cardinal_thin
                "light" -> R.drawable.ic_phosphor_arrows_cardinal_light
                "bold" -> R.drawable.ic_phosphor_arrows_cardinal_bold
                "fill" -> R.drawable.ic_phosphor_arrows_cardinal_fill
                else -> R.drawable.ic_phosphor_arrows_cardinal_regular
            }
            else -> when (cleanWeight) { // "crosshair" default
                "thin" -> R.drawable.ic_phosphor_crosshair_thin
                "light" -> R.drawable.ic_phosphor_crosshair_light
                "bold" -> R.drawable.ic_phosphor_crosshair_bold
                "fill" -> R.drawable.ic_phosphor_crosshair_fill
                else -> R.drawable.ic_phosphor_crosshair_regular
            }
        }
    }

    fun resolveEffectiveIconFamily(token: StudioToken, masterIconSet: String = StudioIconSet.MATERIAL_3): String {
        val normalizedMaster = StudioIconSet.normalize(masterIconSet)
        val v = token.iconVariant
        if (v.isNullOrBlank() || v == "default") return normalizedMaster

        return when {
            v == "phosphor" || v.startsWith("ph_") -> StudioIconSet.PHOSPHOR
            v == "youtube" || v == "sharp" || v.startsWith("sharp_") -> StudioIconSet.YOUTUBE_CINEMA
            v == "morphe_yt" || v.startsWith("yt_") || v.startsWith("morphe_") -> StudioIconSet.MORPHE_YT
            v == "classic" || v == "mx" || v.startsWith("classic_") -> StudioIconSet.CLASSIC_MX
            v == "freedom_canvas" || v.startsWith("ms_") || v.startsWith("freedom_") -> StudioIconSet.FREEDOM_CANVAS
            v == "m3" || v == "rounded" || v.startsWith("m3_") -> StudioIconSet.MATERIAL_3
            else -> {
                val entry = StudioIconRegistry.findEntry(v)
                when (entry?.pack) {
                    StudioIconRegistry.PACK_PHOSPHOR -> StudioIconSet.PHOSPHOR
                    StudioIconRegistry.PACK_CINEMA -> StudioIconSet.YOUTUBE_CINEMA
                    StudioIconRegistry.PACK_MORPHE_YT -> StudioIconSet.MORPHE_YT
                    StudioIconRegistry.PACK_CLASSIC_MX -> StudioIconSet.CLASSIC_MX
                    StudioIconRegistry.PACK_MS, StudioIconRegistry.PACK_FREEDOM -> StudioIconSet.FREEDOM_CANVAS
                    StudioIconRegistry.PACK_M3 -> StudioIconSet.MATERIAL_3
                    else -> normalizedMaster
                }
            }
        }
    }

    private fun resolveLegacyAliasDrawable(canonicalId: String, variantId: String): Int? {
        return when (variantId.lowercase()) {
            "chevron" -> R.drawable.ic_m3_chevron_left
            "close" -> R.drawable.ic_m3_close
            "script" -> R.drawable.ic_subtitle_track
            "youtube_bold" -> R.drawable.morphe_settings_toolbar_arrow_left_bold
            "rewind" -> R.drawable.morphe_sb_backward
            "forward" -> R.drawable.morphe_sb_forward
            "shield" -> R.drawable.ic_ms_lock
            "touch" -> R.drawable.ic_m3_touch_app
            "gear" -> R.drawable.ic_m3_settings
            "tune" -> R.drawable.ic_m3_tune
            "headphones" -> R.drawable.ic_ms_headphones
            "speaker" -> R.drawable.ic_m3_volume_up
            "headset_off" -> R.drawable.ic_m3_headset_off
            "loop_all" -> R.drawable.ic_loop_all
            "loop_one" -> R.drawable.ic_m3_loop_one
            "sliders" -> R.drawable.ic_ms_equalizer
            "filled" -> R.drawable.ic_m3_subtitles
            "screen" -> R.drawable.ic_m3_movie
            "capture" -> R.drawable.ic_ms_screenshot
            "reticle", "canvas" -> R.drawable.ic_freedom_super_reticle
            "classic" -> getClassicMxDrawableOrNull(canonicalId)
            else -> null
        }
    }

    private fun resolveMasterDefaultOrNull(canonicalId: String, masterFamily: String, weight: String?): Int? {
        return when (StudioIconSet.normalize(masterFamily)) {
            StudioIconSet.PHOSPHOR -> getPhosphorDrawableOrNull(canonicalId, weight)
            StudioIconSet.YOUTUBE_CINEMA -> getSharpDrawableOrNull(canonicalId)
            StudioIconSet.MORPHE_YT -> getMorpheYtDrawableOrNull(canonicalId)
            StudioIconSet.CLASSIC_MX -> getClassicMxDrawableOrNull(canonicalId)
            StudioIconSet.FREEDOM_CANVAS -> getFreedomCanvasDrawableOrNull(canonicalId)
            else -> getDefaultDrawableOrNull(canonicalId)
        }
    }

    fun resolveDrawable(token: StudioToken, defaultRes: Int): Int =
        resolveDrawable(token, StudioIconSet.MATERIAL_3, defaultRes)

    fun resolveDrawable(token: StudioToken, iconSet: String = StudioIconSet.MATERIAL_3, defaultRes: Int? = null): Int {
        if (token.canonicalId == "super_button" &&
            token.iconVariant?.lowercase() in setOf("crosshair", "target", "arrows_cardinal", "arrows-out-cardinal", "cardinal")
        ) {
            return resolveSuperButtonDrawable(token.iconVariant, token.iconWeight)
        }
        val variantId = token.iconVariant
        val effectiveFamily = resolveEffectiveIconFamily(token, iconSet)

        val masterDefault = resolveMasterDefaultOrNull(token.canonicalId, effectiveFamily, token.iconWeight)
        val fallback = masterDefault ?: defaultRes ?: when (effectiveFamily) {
            StudioIconSet.PHOSPHOR -> getPhosphorDrawable(token.canonicalId, token.iconWeight)
            else -> R.drawable.ic_m3_settings
        }

        if (variantId.isNullOrBlank() || variantId == "default") {
            return fallback
        }

        val registryEntry = StudioIconRegistry.findEntry(variantId)
        if (registryEntry != null) {
            return if (registryEntry.phosphorName != null) {
                getPhosphorDrawable(registryEntry.phosphorName, token.iconWeight)
            } else {
                registryEntry.baseDrawableRes
            }
        }

        resolveLegacyAliasDrawable(token.canonicalId, variantId)?.let { return it }

        if (variantId == "phosphor" || variantId.startsWith("ph_")) {
            return getPhosphorDrawable(token.canonicalId, token.iconWeight)
        }
        if (variantId == "youtube" || variantId == "sharp" || variantId.startsWith("sharp_")) {
            return getSharpDrawable(token.canonicalId)
        }
        if (variantId == "morphe_yt" || variantId.startsWith("yt_") || variantId.startsWith("morphe_")) {
            return getMorpheYtDrawableOrNull(token.canonicalId) ?: fallback
        }
        if (variantId.startsWith("classic_")) {
            return getClassicMxDrawableOrNull(token.canonicalId) ?: fallback
        }
        if (variantId == "freedom_canvas" || variantId.startsWith("freedom_") || variantId.startsWith("ms_")) {
            return getFreedomCanvasDrawableOrNull(token.canonicalId) ?: fallback
        }
        if (variantId == "m3" || variantId == "rounded" || variantId.startsWith("m3_")) {
            return getDefaultDrawable(token.canonicalId)
        }
        val variants = getVariants(token.canonicalId, effectiveFamily)
        return variants.firstOrNull { it.id == variantId }?.drawableRes ?: fallback
    }

    /**
     * Single source of truth for resolving a token's authentic drawable across all operational states
     * (Idle, Active, Step, Locked/Unlocked, Muted/Unmuted, Loop Off/All/One).
     *
     * Auto-pairs matching state icons when available across all packs, and gracefully keeps
     * standalone custom glyphs intact when no dedicated state pair exists.
     */
    fun resolveStateDrawable(
        token: StudioToken,
        iconSet: String = StudioIconSet.MATERIAL_3,
        isActive: Boolean = false,
        isPlaying: Boolean = false,
        isLocked: Boolean = false,
        isMuted: Boolean = false,
        loopState: String = "off",
        isCastConnected: Boolean = false,
        isSubtitleActive: Boolean = false,
        isBookmarkSaved: Boolean = false
    ): Int {
        val effectiveFamily = resolveEffectiveIconFamily(token, iconSet)
        val weight = token.iconWeight ?: "regular"
        val v = token.iconVariant

        if (!v.isNullOrBlank() && v != "default") {
            val pairedRes = resolveCustomPairedStateDrawable(
                canonicalId = token.canonicalId,
                variantId = v,
                weight = weight,
                isActive = isActive,
                isPlaying = isPlaying || token.isSimulatingActive,
                isLocked = isLocked || token.isSimulatingActive,
                isMuted = isMuted || token.isSimulatingActive,
                loopState = loopState,
                isCastConnected = isCastConnected || token.isSimulatingActive,
                isSubtitleActive = isSubtitleActive || token.isSimulatingActive,
                isBookmarkSaved = isBookmarkSaved || token.isSimulatingActive
            )
            if (pairedRes != null) return pairedRes

            val isFamilyToken = v in setOf(
                "phosphor", "youtube", "sharp", "m3", "rounded", "classic",
                "morphe_yt", "freedom_canvas"
            )
            if (!isFamilyToken) {
                val entry = StudioIconRegistry.findEntry(v)
                if (entry?.phosphorName != null) {
                    val activeFlag = when (token.canonicalId) {
                        "play_pause" -> isPlaying || token.isSimulatingActive
                        "lock" -> isLocked || token.isSimulatingActive
                        "mute" -> isMuted || token.isSimulatingActive
                        "loop" -> loopState.lowercase() == "one"
                        "subtitles" -> isSubtitleActive || token.isSimulatingActive
                        "bookmark" -> isBookmarkSaved || token.isSimulatingActive
                        "cast" -> isCastConnected || token.isSimulatingActive
                        else -> isActive || token.isSimulatingActive
                    }
                    return getPhosphorDrawable(entry.phosphorName, weight, isFilled = activeFlag)
                }
                return resolveDrawable(token, iconSet)
            }
        }

        // Resolve family-based state transitions across all 6 Master Suites
        val isPhosphor = effectiveFamily == StudioIconSet.PHOSPHOR
        val isSharp = effectiveFamily == StudioIconSet.YOUTUBE_CINEMA
        val isMorpheYt = effectiveFamily == StudioIconSet.MORPHE_YT
        val isClassicMx = effectiveFamily == StudioIconSet.CLASSIC_MX
        val isFreedom = effectiveFamily == StudioIconSet.FREEDOM_CANVAS

        return when (token.canonicalId) {
            "play_pause" -> {
                val (playRes, pauseRes) = resolvePlayPauseDrawables(token, iconSet)
                if (isPlaying || token.isSimulatingActive) pauseRes else playRes
            }
            "lock" -> {
                val effectiveLocked = isLocked || token.isSimulatingActive
                when {
                    isPhosphor -> if (effectiveLocked) getPhosphorDrawable("lock_simple", weight) else getPhosphorDrawable("lock_simple_open", weight)
                    isSharp || isMorpheYt -> if (effectiveLocked) R.drawable.ic_sharp_lock else R.drawable.ic_sharp_lock_open
                    isClassicMx -> if (effectiveLocked) R.drawable.ic_lock else R.drawable.ic_lock_open
                    isFreedom -> if (effectiveLocked) R.drawable.ic_ms_lock else R.drawable.ic_m3_lock_open
                    else -> if (effectiveLocked) R.drawable.ic_m3_lock else R.drawable.ic_m3_lock_open
                }
            }
            "mute" -> {
                val effectiveMuted = isMuted || token.isSimulatingActive
                when {
                    isPhosphor -> if (effectiveMuted) getPhosphorDrawable("speaker_simple_slash", weight) else getPhosphorDrawable("speaker_simple_high", weight)
                    isMorpheYt -> if (effectiveMuted) R.drawable.morphe_ic_sc_volume_mute else R.drawable.morphe_ic_sc_volume_high
                    isSharp -> if (effectiveMuted) R.drawable.ic_sharp_mute else R.drawable.ic_sharp_volume_up
                    isClassicMx -> if (effectiveMuted) R.drawable.ic_mute else R.drawable.ic_volume
                    else -> if (effectiveMuted) R.drawable.ic_m3_mute else R.drawable.ic_m3_volume_up
                }
            }
            "loop" -> {
                when (loopState.lowercase()) {
                    "one" -> when {
                        isPhosphor -> getPhosphorDrawable("repeat_once", weight)
                        isSharp || isMorpheYt -> R.drawable.ic_sharp_loop_one
                        isClassicMx -> R.drawable.ic_loop_one
                        else -> R.drawable.ic_m3_loop_one
                    }
                    "all" -> when {
                        isPhosphor -> getPhosphorDrawable("repeat", weight)
                        isSharp || isMorpheYt -> R.drawable.ic_sharp_loop
                        isClassicMx -> R.drawable.ic_loop_all
                        isFreedom -> R.drawable.ic_freedom_loop_arrows
                        else -> R.drawable.ic_m3_loop
                    }
                    else -> when {
                        isPhosphor -> getPhosphorDrawable("repeat", weight)
                        isSharp || isMorpheYt -> R.drawable.ic_sharp_loop
                        isClassicMx -> R.drawable.ic_loop_off
                        isFreedom -> R.drawable.ic_freedom_loop_arrows
                        else -> R.drawable.ic_m3_loop
                    }
                }
            }
            "subtitles" -> {
                val effectiveSubActive = isSubtitleActive || token.isSimulatingActive
                when {
                    isPhosphor -> getPhosphorDrawable("closed_captioning", weight, isFilled = effectiveSubActive)
                    isMorpheYt -> if (effectiveSubActive) R.drawable.yt_ic_closed_caption else R.drawable.yt_ic_closed_caption
                    isSharp -> if (effectiveSubActive) R.drawable.ic_sharp_subtitles else R.drawable.ic_sharp_subtitles_outline
                    isClassicMx -> R.drawable.ic_subtitle_track
                    isFreedom -> R.drawable.ic_freedom_closed_captions
                    else -> if (effectiveSubActive) R.drawable.ic_m3_subtitles else R.drawable.ic_m3_subtitles_outline
                }
            }
            "bookmark" -> {
                val effectiveSaved = isBookmarkSaved || token.isSimulatingActive
                when {
                    isPhosphor -> getPhosphorDrawable("bookmark_simple", weight, isFilled = effectiveSaved)
                    isSharp || isMorpheYt -> if (effectiveSaved) R.drawable.ic_sharp_bookmark else R.drawable.ic_sharp_bookmark_border
                    isFreedom -> R.drawable.ic_freedom_bookmark_ribbon
                    else -> if (effectiveSaved) R.drawable.ic_m3_bookmark_filled else R.drawable.ic_m3_bookmark
                }
            }
            "cast" -> {
                val effectiveCast = isCastConnected || token.isSimulatingActive
                when {
                    isPhosphor -> getPhosphorDrawable("screencast", weight, isFilled = effectiveCast)
                    isSharp || isMorpheYt -> if (effectiveCast) R.drawable.ic_sharp_cast_connected else R.drawable.ic_sharp_cast
                    isFreedom -> R.drawable.ic_freedom_cast_tv
                    else -> if (effectiveCast) R.drawable.ic_m3_cast_connected else R.drawable.ic_m3_cast
                }
            }
            else -> resolveDrawable(token, iconSet)
        }
    }

    /**
     * Auto-pairs known state-switchable custom icons across packs.
     * Returns null when the chosen custom icon has no dedicated counterpart (preserving it as-is).
     */
    private fun resolveCustomPairedStateDrawable(
        canonicalId: String,
        variantId: String,
        weight: String,
        isActive: Boolean,
        isPlaying: Boolean,
        isLocked: Boolean,
        isMuted: Boolean,
        loopState: String,
        isCastConnected: Boolean,
        isSubtitleActive: Boolean,
        isBookmarkSaved: Boolean
    ): Int? {
        return when (canonicalId) {
            "play_pause" -> when (variantId) {
                "yt_play", "yt_pause" -> if (isPlaying) R.drawable.yt_ic_pause else R.drawable.yt_ic_play
                "classic_play", "classic_pause", "classic" -> if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                "sharp_play", "sharp_pause", "sharp", "youtube" -> if (isPlaying) R.drawable.ic_sharp_pause else R.drawable.ic_sharp_play
                "m3_play", "m3_pause", "m3", "rounded" -> if (isPlaying) R.drawable.ic_m3_pause else R.drawable.ic_m3_play
                "ph_play", "ph_pause", "phosphor" -> if (isPlaying) getPhosphorDrawable("pause", weight) else getPhosphorDrawable("play", weight)
                else -> null
            }
            "lock" -> when (variantId) {
                "classic_lock", "classic_lock_open", "classic" -> if (isLocked) R.drawable.ic_lock else R.drawable.ic_lock_open
                "sharp_lock", "sharp_lock_open" -> if (isLocked) R.drawable.ic_sharp_lock else R.drawable.ic_sharp_lock_open
                "m3_lock", "m3_lock_open" -> if (isLocked) R.drawable.ic_m3_lock else R.drawable.ic_m3_lock_open
                "ph_lock_simple", "ph_lock_simple_open" -> if (isLocked) getPhosphorDrawable("lock_simple", weight) else getPhosphorDrawable("lock_simple_open", weight)
                else -> null
            }
            "mute" -> when (variantId) {
                "classic_mute", "classic_volume", "classic" -> if (isMuted) R.drawable.ic_mute else R.drawable.ic_volume
                "morphe_volume_mute", "morphe_volume_high" -> if (isMuted) R.drawable.morphe_ic_sc_volume_mute else R.drawable.morphe_ic_sc_volume_high
                "sharp_mute", "sharp_volume_up" -> if (isMuted) R.drawable.ic_sharp_mute else R.drawable.ic_sharp_volume_up
                "m3_mute", "m3_volume_up" -> if (isMuted) R.drawable.ic_m3_mute else R.drawable.ic_m3_volume_up
                "ph_speaker_simple_slash", "ph_speaker_simple_high" -> if (isMuted) getPhosphorDrawable("speaker_simple_slash", weight) else getPhosphorDrawable("speaker_simple_high", weight)
                "ph_speaker_slash", "ph_speaker_high" -> if (isMuted) getPhosphorDrawable("speaker_slash", weight) else getPhosphorDrawable("speaker_high", weight)
                else -> null
            }
            "loop" -> when (variantId) {
                "classic_loop_off", "classic_loop_all", "classic_loop_one", "loop_all", "classic" -> when (loopState.lowercase()) {
                    "one" -> R.drawable.ic_loop_one
                    "all" -> R.drawable.ic_loop_all
                    else -> R.drawable.ic_loop_off
                }
                "sharp_loop", "sharp_loop_one" -> if (loopState.lowercase() == "one") R.drawable.ic_sharp_loop_one else R.drawable.ic_sharp_loop
                "m3_loop", "m3_loop_one" -> if (loopState.lowercase() == "one") R.drawable.ic_m3_loop_one else R.drawable.ic_m3_loop
                "ph_repeat", "ph_repeat_once" -> if (loopState.lowercase() == "one") getPhosphorDrawable("repeat_once", weight) else getPhosphorDrawable("repeat", weight)
                else -> null
            }
            "subtitles" -> when (variantId) {
                "m3_subtitles", "m3_subtitles_filled", "filled" -> if (isSubtitleActive) R.drawable.ic_m3_subtitles else R.drawable.ic_m3_subtitles_outline
                "sharp_subtitles", "sharp_subtitles_filled" -> if (isSubtitleActive) R.drawable.ic_sharp_subtitles else R.drawable.ic_sharp_subtitles_outline
                "ph_closed_captioning" -> getPhosphorDrawable("closed_captioning", weight, isFilled = isSubtitleActive)
                else -> null
            }
            "bookmark" -> when (variantId) {
                "m3_bookmark", "m3_bookmark_filled" -> if (isBookmarkSaved) R.drawable.ic_m3_bookmark_filled else R.drawable.ic_m3_bookmark
                "sharp_bookmark", "sharp_bookmark_filled" -> if (isBookmarkSaved) R.drawable.ic_sharp_bookmark else R.drawable.ic_sharp_bookmark_border
                "ph_bookmark", "ph_bookmark_simple" -> getPhosphorDrawable("bookmark_simple", weight, isFilled = isBookmarkSaved)
                else -> null
            }
            "cast" -> when (variantId) {
                "m3_cast", "m3_cast_connected" -> if (isCastConnected) R.drawable.ic_m3_cast_connected else R.drawable.ic_m3_cast
                "sharp_cast", "sharp_cast_connected" -> if (isCastConnected) R.drawable.ic_sharp_cast_connected else R.drawable.ic_sharp_cast
                "ph_screencast" -> getPhosphorDrawable("screencast", weight, isFilled = isCastConnected)
                else -> null
            }
            else -> null
        }
    }

    fun resolvePlayPauseDrawables(token: StudioToken, iconSet: String = StudioIconSet.MATERIAL_3): Pair<Int, Int> {
        val effectiveFamily = resolveEffectiveIconFamily(token, iconSet)
        val w = token.iconWeight ?: "regular"
        val phosPlay = getPhosphorDrawable("play", w)
        val phosPause = getPhosphorDrawable("pause", w)

        val v = token.iconVariant
        if (!v.isNullOrBlank() && v != "default") {
            when {
                v == "yt_play" || v == "yt_pause" || v == "morphe_yt" -> return Pair(R.drawable.yt_ic_play, R.drawable.yt_ic_pause)
                v == "classic" || v == "classic_play" || v == "classic_pause" -> return Pair(R.drawable.ic_play, R.drawable.ic_pause)
                v == "phosphor" || v == "ph_play" || v == "ph_pause" -> return Pair(phosPlay, phosPause)
                v == "youtube" || v == "sharp" || v == "sharp_play" || v == "sharp_pause" -> return Pair(R.drawable.ic_sharp_play, R.drawable.ic_sharp_pause)
                v == "m3" || v == "rounded" || v == "m3_play" || v == "m3_pause" -> return Pair(R.drawable.ic_m3_play, R.drawable.ic_m3_pause)
                else -> {
                    val entry = StudioIconRegistry.findEntry(v)
                    if (entry != null) {
                        val customRes = if (entry.phosphorName != null) {
                            getPhosphorDrawable(entry.phosphorName, w)
                        } else {
                            entry.baseDrawableRes
                        }
                        return Pair(customRes, customRes)
                    }
                }
            }
        }

        return when (StudioIconSet.normalize(effectiveFamily)) {
            StudioIconSet.PHOSPHOR -> Pair(phosPlay, phosPause)
            StudioIconSet.YOUTUBE_CINEMA -> Pair(R.drawable.ic_sharp_play, R.drawable.ic_sharp_pause)
            StudioIconSet.MORPHE_YT -> Pair(R.drawable.yt_ic_play, R.drawable.yt_ic_pause)
            StudioIconSet.CLASSIC_MX -> Pair(R.drawable.ic_play, R.drawable.ic_pause)
            else -> Pair(R.drawable.ic_m3_play, R.drawable.ic_m3_pause)
        }
    }

    /**
     * Optical weight balancer: normalizes visual mass differences between enclosed rectangular
     * shapes (e.g. Subtitles, PiP) and open skeletal wireframes (e.g. Cast, Share, Back).
     */
    fun getOpticalMassScale(canonicalId: String): Float = StudioIconRegistry.getNormalizedScale(canonicalId)

    fun getOpticalMassScale(token: StudioToken): Float {
        val baseNorm = StudioIconRegistry.getNormalizedScale(token.iconVariant ?: token.canonicalId)
        val manualMultiplier = (token.iconScalePercent ?: 100f) / 100f
        return baseNorm * manualMultiplier
    }
}
