package com.freedom.player.core.ui.settings

import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.R

/**
 * Data model for an indexed icon in the Universal Icon Platter.
 */
data class StudioIconEntry(
    val id: String,
    val label: String,
    val pack: String,
    val category: String,
    val baseDrawableRes: Int,
    val phosphorName: String? = null,
    val opticalMass: Float = 1.0f,
    val searchKeywords: String = ""
)

/**
 * Single Source of Truth for the Universal Icon Library in Layout Studio.
 * Indexes authentic vectors from Material 3 Rounded, Phosphor Multi-Weight,
 * YouTube Cinema Sharp, Morphe / Original YouTube, Classic / MX Style,
 * Material Symbols, and Freedom Canvas packs.
 */
object StudioIconRegistry {

    const val PACK_ALL = "all"
    const val PACK_M3 = "m3"
    const val PACK_PHOSPHOR = "phosphor"
    const val PACK_CINEMA = "cinema"
    const val PACK_MORPHE_YT = "morphe_yt"
    const val PACK_CLASSIC_MX = "classic_mx"
    const val PACK_MS = "material_symbols"
    const val PACK_FREEDOM = "freedom_canvas"

    const val CAT_ALL = "all"
    const val CAT_PLAYBACK = "playback"
    const val CAT_AUDIO = "audio"
    const val CAT_DISPLAY = "display"
    const val CAT_NAVIGATION = "navigation"
    const val CAT_CONTROLS = "controls"
    const val CAT_BADGES = "badges"

    val categories = listOf(
        CAT_ALL to "All Icons",
        CAT_PLAYBACK to "Playback",
        CAT_AUDIO to "Audio & Sound",
        CAT_DISPLAY to "Display & Video",
        CAT_NAVIGATION to "Navigation",
        CAT_CONTROLS to "System & Controls",
        CAT_BADGES to "Badges & Actions"
    )

    val packs = listOf(
        PACK_ALL to "All Packs",
        PACK_M3 to "Material 3",
        PACK_PHOSPHOR to "Phosphor (Weights)",
        PACK_CINEMA to "YouTube Cinema",
        PACK_MORPHE_YT to "Morphe / YT",
        PACK_CLASSIC_MX to "Classic / MX",
        PACK_MS to "Material Symbols",
        PACK_FREEDOM to "Freedom Canvas"
    )

    fun packDisplayName(pack: String): String =
        packs.firstOrNull { it.first == pack }?.second ?: pack.replaceFirstChar { it.uppercase() }

    fun resolveEntryLabel(variantId: String?): String? {
        if (variantId.isNullOrBlank() || variantId == "default") return null
        return findEntry(variantId)?.let { entry ->
            "${packDisplayName(entry.pack)} · ${entry.label}"
        }
    }

    // =========================================================================
    // MASTER CATALOG ENTRIES
    // =========================================================================
    val allIcons: List<StudioIconEntry> = listOf(
        // ---------- PLAYBACK & TRANSPORT ----------
        StudioIconEntry("ph_play", "Play", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_play_regular, phosphorName = "play", opticalMass = 1.0f, searchKeywords = "play start media video triangle"),
        StudioIconEntry("ph_pause", "Pause", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_pause_regular, phosphorName = "pause", opticalMass = 1.0f, searchKeywords = "pause stop halt two bars"),
        StudioIconEntry("ph_skip_forward", "Next", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_skip_forward_regular, phosphorName = "skip_forward", opticalMass = 1.0f, searchKeywords = "next skip forward track"),
        StudioIconEntry("ph_skip_back", "Previous", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_skip_back_regular, phosphorName = "skip_back", opticalMass = 1.0f, searchKeywords = "prev previous back track"),
        StudioIconEntry("ph_fast_forward", "Fast Fwd", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_fast_forward_regular, phosphorName = "fast_forward", opticalMass = 1.0f, searchKeywords = "fast forward speed seek fwd"),
        StudioIconEntry("ph_rewind", "Rewind", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_rewind_regular, phosphorName = "rewind", opticalMass = 1.0f, searchKeywords = "rewind seek back reverse"),
        StudioIconEntry("ph_repeat", "Repeat", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_repeat_regular, phosphorName = "repeat", opticalMass = 1.0f, searchKeywords = "repeat loop cycle playlist"),
        StudioIconEntry("ph_repeat_once", "Repeat 1", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_repeat_once_regular, phosphorName = "repeat_once", opticalMass = 1.0f, searchKeywords = "repeat once loop one single"),
        StudioIconEntry("ph_shuffle", "Shuffle", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_shuffle_regular, phosphorName = "shuffle", opticalMass = 1.0f, searchKeywords = "shuffle random mix"),
        StudioIconEntry("ph_list_bullets", "Playlist", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_list_bullets_regular, phosphorName = "list_bullets", opticalMass = 0.95f, searchKeywords = "list playlist chapters bullets index menu"),
        StudioIconEntry("ph_list_dashes", "Chapters", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_list_dashes_regular, phosphorName = "list_dashes", opticalMass = 0.95f, searchKeywords = "chapters list dashes index outline"),
        StudioIconEntry("ph_arrow_clockwise", "Clockwise", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_arrow_clockwise_regular, phosphorName = "arrow_clockwise", opticalMass = 1.0f, searchKeywords = "rotate seek reload cycle clockwise"),
        StudioIconEntry("ph_arrow_counter_clockwise", "Counter-CW", PACK_PHOSPHOR, CAT_PLAYBACK, R.drawable.ic_phosphor_arrow_counter_clockwise_regular, phosphorName = "arrow_counter_clockwise", opticalMass = 1.0f, searchKeywords = "rotate seek back reload counter clockwise"),

        StudioIconEntry("m3_play", "M3 Play", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_play, opticalMass = 1.0f, searchKeywords = "play start rounded material"),
        StudioIconEntry("m3_pause", "M3 Pause", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_pause, opticalMass = 1.0f, searchKeywords = "pause stop bars material"),
        StudioIconEntry("m3_next", "M3 Next", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_next, opticalMass = 1.0f, searchKeywords = "next track skip material"),
        StudioIconEntry("m3_prev", "M3 Prev", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_prev, opticalMass = 1.0f, searchKeywords = "prev previous skip material"),
        StudioIconEntry("m3_seek_fwd_10", "M3 +10s", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_seek_fwd_10, opticalMass = 1.0f, searchKeywords = "seek forward 10 ten jump"),
        StudioIconEntry("m3_seek_back_10", "M3 -10s", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_seek_back_10, opticalMass = 1.0f, searchKeywords = "seek rewind 10 ten jump"),
        StudioIconEntry("m3_loop", "M3 Loop", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_loop, opticalMass = 1.0f, searchKeywords = "loop repeat cycle"),
        StudioIconEntry("m3_loop_one", "M3 Loop 1", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_loop_one, opticalMass = 1.0f, searchKeywords = "loop one single repeat"),
        StudioIconEntry("m3_shuffle", "M3 Shuffle", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_shuffle, opticalMass = 1.0f, searchKeywords = "shuffle random mix"),
        StudioIconEntry("m3_chapters", "M3 Chapters", PACK_M3, CAT_PLAYBACK, R.drawable.ic_m3_chapters, opticalMass = 0.95f, searchKeywords = "chapters list outline"),

        StudioIconEntry("sharp_play", "Cinema Play", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_play, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema play triangle"),
        StudioIconEntry("sharp_pause", "Cinema Pause", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_pause, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema pause bars"),
        StudioIconEntry("sharp_next", "Cinema Next", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_next, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema next track"),
        StudioIconEntry("sharp_prev", "Cinema Prev", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_prev, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema prev track"),
        StudioIconEntry("sharp_seek_fwd_10", "Cinema +10s", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_seek_fwd_10, opticalMass = 1.0f, searchKeywords = "sharp youtube seek 10 forward"),
        StudioIconEntry("sharp_seek_back_10", "Cinema -10s", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_seek_back_10, opticalMass = 1.0f, searchKeywords = "sharp youtube seek 10 rewind"),
        StudioIconEntry("sharp_loop", "Cinema Loop", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_loop, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema loop"),
        StudioIconEntry("sharp_loop_one", "Cinema Loop 1", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_loop_one, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema loop one single"),
        StudioIconEntry("sharp_shuffle", "Cinema Shuffle", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_shuffle, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema shuffle"),
        StudioIconEntry("sharp_chapters", "Cinema Chapters", PACK_CINEMA, CAT_PLAYBACK, R.drawable.ic_sharp_chapters, opticalMass = 0.95f, searchKeywords = "sharp youtube cinema chapters"),

        StudioIconEntry("yt_play", "YT Play", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.yt_ic_play, opticalMass = 1.0f, searchKeywords = "youtube morphe play original triangle"),
        StudioIconEntry("yt_pause", "YT Pause", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.yt_ic_pause, opticalMass = 1.0f, searchKeywords = "youtube morphe pause original bars"),
        StudioIconEntry("yt_next", "YT Next", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.yt_ic_skip_next, opticalMass = 1.0f, searchKeywords = "youtube morphe next skip forward"),
        StudioIconEntry("yt_prev", "YT Prev", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.yt_ic_skip_previous, opticalMass = 1.0f, searchKeywords = "youtube morphe prev previous skip back"),
        StudioIconEntry("morphe_sb_forward", "Morphe Fwd", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.morphe_sb_forward, opticalMass = 1.0f, searchKeywords = "morphe fast forward seek double arrow"),
        StudioIconEntry("morphe_sb_backward", "Morphe Back", PACK_MORPHE_YT, CAT_PLAYBACK, R.drawable.morphe_sb_backward, opticalMass = 1.0f, searchKeywords = "morphe rewind seek backward double arrow"),

        StudioIconEntry("classic_play", "Classic Play", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_play, opticalMass = 1.0f, searchKeywords = "classic mx player play solid triangle"),
        StudioIconEntry("classic_pause", "Classic Pause", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_pause, opticalMass = 1.0f, searchKeywords = "classic mx player pause solid bars"),
        StudioIconEntry("classic_next", "Classic Next", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_skip_next, opticalMass = 1.0f, searchKeywords = "classic mx player skip next"),
        StudioIconEntry("classic_prev", "Classic Prev", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_skip_prev, opticalMass = 1.0f, searchKeywords = "classic mx player skip previous"),
        StudioIconEntry("classic_loop_off", "Classic Loop", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_loop_off, opticalMass = 1.0f, searchKeywords = "classic mx loop repeat off"),
        StudioIconEntry("classic_loop_all", "Classic Loop All", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_loop_all, opticalMass = 1.0f, searchKeywords = "classic mx loop repeat all playlist"),
        StudioIconEntry("classic_loop_one", "Classic Loop 1", PACK_CLASSIC_MX, CAT_PLAYBACK, R.drawable.ic_loop_one, opticalMass = 1.0f, searchKeywords = "classic mx loop repeat one single"),

        StudioIconEntry("ms_shuffle", "Symbol Shuffle", PACK_MS, CAT_PLAYBACK, R.drawable.ic_ms_shuffle, opticalMass = 1.0f, searchKeywords = "material symbols shuffle outline"),
        StudioIconEntry("freedom_loop", "Freedom Loop", PACK_FREEDOM, CAT_PLAYBACK, R.drawable.ic_freedom_loop_arrows, opticalMass = 1.0f, searchKeywords = "freedom canvas loop arrows repeat"),

        // ---------- AUDIO & SOUND ----------
        StudioIconEntry("ph_speaker_simple_high", "Speaker", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_speaker_simple_high_regular, phosphorName = "speaker_simple_high", opticalMass = 1.08f, searchKeywords = "speaker sound audio volume high"),
        StudioIconEntry("ph_speaker_high", "Speaker Waves", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_speaker_high_regular, phosphorName = "speaker_high", opticalMass = 1.08f, searchKeywords = "speaker volume waves loud"),
        StudioIconEntry("ph_speaker_slash", "Speaker Mute", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_speaker_slash_regular, phosphorName = "speaker_slash", opticalMass = 1.08f, searchKeywords = "mute silent speaker slash off"),
        StudioIconEntry("ph_speaker_simple_slash", "Simple Mute", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_speaker_simple_slash_regular, phosphorName = "speaker_simple_slash", opticalMass = 1.08f, searchKeywords = "mute silent simple off"),
        StudioIconEntry("ph_headphones", "Headphones", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_headphones_regular, phosphorName = "headphones", opticalMass = 1.05f, searchKeywords = "headphones headset audio listen sound"),
        StudioIconEntry("ph_waveform", "Waveform", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_waveform_regular, phosphorName = "waveform", opticalMass = 1.08f, searchKeywords = "waveform sound wave equalizer audio voice frequency"),
        StudioIconEntry("ph_music_notes", "Music Notes", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_music_notes_regular, phosphorName = "music_notes", opticalMass = 1.05f, searchKeywords = "music notes track song audio sound"),
        StudioIconEntry("ph_faders", "Faders", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_faders_regular, phosphorName = "faders", opticalMass = 1.08f, searchKeywords = "faders equalizer sliders tuning audio adjust mixer"),
        StudioIconEntry("ph_sliders", "Sliders", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_sliders_regular, phosphorName = "sliders", opticalMass = 1.08f, searchKeywords = "sliders controls tune adjust audio"),
        StudioIconEntry("ph_share_network", "Share Network", PACK_PHOSPHOR, CAT_AUDIO, R.drawable.ic_phosphor_share_network_regular, phosphorName = "share_network", opticalMass = 1.08f, searchKeywords = "share network send export nodes social"),

        StudioIconEntry("m3_volume_up", "M3 Volume", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_volume_up, opticalMass = 1.05f, searchKeywords = "volume sound speaker audio loud"),
        StudioIconEntry("m3_mute", "M3 Mute", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_mute, opticalMass = 1.05f, searchKeywords = "mute volume sound off silent"),
        StudioIconEntry("m3_audio_track", "M3 Music Note", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_audio_track, opticalMass = 1.05f, searchKeywords = "audio track music note song"),
        StudioIconEntry("m3_equalizer", "M3 Equalizer", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_equalizer, opticalMass = 1.05f, searchKeywords = "equalizer bars audio sound"),
        StudioIconEntry("m3_background_play", "M3 Bg Play", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_background_play, opticalMass = 1.0f, searchKeywords = "background play audio pip headphones"),
        StudioIconEntry("m3_headset_off", "M3 Headset Off", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_headset_off, opticalMass = 1.05f, searchKeywords = "headset off headphones mute"),
        StudioIconEntry("m3_tune", "M3 Tune", PACK_M3, CAT_AUDIO, R.drawable.ic_m3_tune, opticalMass = 1.08f, searchKeywords = "tune sliders equalizer audio adjust"),

        StudioIconEntry("sharp_volume_up", "Cinema Volume", PACK_CINEMA, CAT_AUDIO, R.drawable.ic_sharp_volume_up, opticalMass = 1.05f, searchKeywords = "sharp youtube cinema volume sound"),
        StudioIconEntry("sharp_mute", "Cinema Mute", PACK_CINEMA, CAT_AUDIO, R.drawable.ic_sharp_mute, opticalMass = 1.05f, searchKeywords = "sharp youtube cinema mute silent off"),
        StudioIconEntry("sharp_audio_track", "Cinema Note", PACK_CINEMA, CAT_AUDIO, R.drawable.ic_sharp_audio_track, opticalMass = 1.05f, searchKeywords = "sharp youtube cinema audio track note"),
        StudioIconEntry("sharp_equalizer", "Cinema Equalizer", PACK_CINEMA, CAT_AUDIO, R.drawable.ic_sharp_equalizer, opticalMass = 1.05f, searchKeywords = "sharp youtube cinema equalizer bars"),
        StudioIconEntry("sharp_background_play", "Cinema Bg Play", PACK_CINEMA, CAT_AUDIO, R.drawable.ic_sharp_background_play, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema background play headphones"),

        StudioIconEntry("morphe_volume_high", "Morphe Volume", PACK_MORPHE_YT, CAT_AUDIO, R.drawable.morphe_ic_sc_volume_high, opticalMass = 1.05f, searchKeywords = "morphe youtube volume speaker high"),
        StudioIconEntry("morphe_volume_mute", "Morphe Mute", PACK_MORPHE_YT, CAT_AUDIO, R.drawable.morphe_ic_sc_volume_mute, opticalMass = 1.05f, searchKeywords = "morphe youtube mute silent speaker"),

        StudioIconEntry("classic_volume", "Classic Volume", PACK_CLASSIC_MX, CAT_AUDIO, R.drawable.ic_volume, opticalMass = 1.05f, searchKeywords = "classic mx volume speaker sound"),
        StudioIconEntry("classic_mute", "Classic Mute", PACK_CLASSIC_MX, CAT_AUDIO, R.drawable.ic_mute, opticalMass = 1.05f, searchKeywords = "classic mx mute silent speaker"),
        StudioIconEntry("classic_audiotrack", "Classic Audio", PACK_CLASSIC_MX, CAT_AUDIO, R.drawable.ic_audiotrack, opticalMass = 1.05f, searchKeywords = "classic mx audio track music note"),
        StudioIconEntry("classic_headset", "Classic Headset", PACK_CLASSIC_MX, CAT_AUDIO, R.drawable.ic_headset, opticalMass = 1.05f, searchKeywords = "classic mx headphones headset background play"),

        StudioIconEntry("ms_headphones", "Symbol Headset", PACK_MS, CAT_AUDIO, R.drawable.ic_ms_headphones, opticalMass = 1.05f, searchKeywords = "material symbols headphones background audio"),
        StudioIconEntry("ms_equalizer", "Symbol EQ", PACK_MS, CAT_AUDIO, R.drawable.ic_ms_equalizer, opticalMass = 1.05f, searchKeywords = "material symbols equalizer bars"),

        StudioIconEntry("freedom_audio_wave", "Freedom Wave", PACK_FREEDOM, CAT_AUDIO, R.drawable.ic_freedom_audio_wave, opticalMass = 1.08f, searchKeywords = "freedom canvas audio wave sound"),
        StudioIconEntry("freedom_equalizer", "Freedom Sliders", PACK_FREEDOM, CAT_AUDIO, R.drawable.ic_freedom_equalizer_sliders, opticalMass = 1.05f, searchKeywords = "freedom canvas equalizer sliders"),
        StudioIconEntry("freedom_headphones", "Freedom Headset", PACK_FREEDOM, CAT_AUDIO, R.drawable.ic_freedom_headphones, opticalMass = 1.05f, searchKeywords = "freedom canvas headphones background audio"),

        // ---------- DISPLAY & VIDEO ----------
        StudioIconEntry("ph_screencast", "Screencast", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_screencast_regular, phosphorName = "screencast", opticalMass = 1.08f, searchKeywords = "cast screencast tv screen display stream"),
        StudioIconEntry("ph_closed_captioning", "CC Box", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_closed_captioning_regular, phosphorName = "closed_captioning", opticalMass = 0.88f, searchKeywords = "subtitles closed captioning cc text dialog"),
        StudioIconEntry("ph_pip", "PiP", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_picture_in_picture_regular, phosphorName = "picture_in_picture", opticalMass = 0.88f, searchKeywords = "pip picture in picture floating screen window"),
        StudioIconEntry("ph_crop", "Crop", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_crop_regular, phosphorName = "crop", opticalMass = 1.05f, searchKeywords = "crop aspect ratio frame zoom fill stretch"),
        StudioIconEntry("ph_frame_corners", "Frame Corners", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_frame_corners_regular, phosphorName = "frame_corners", opticalMass = 1.05f, searchKeywords = "frame corners aspect ratio fullscreen expand layout"),
        StudioIconEntry("ph_corners_out", "Expand Corners", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_corners_out_regular, phosphorName = "corners_out", opticalMass = 1.08f, searchKeywords = "expand fullscreen enlarge corners"),
        StudioIconEntry("ph_flip_horizontal", "Flip Video", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_flip_horizontal_regular, phosphorName = "flip_horizontal", opticalMass = 1.0f, searchKeywords = "flip mirror horizontal video rotate"),
        StudioIconEntry("ph_aperture", "Aperture", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_aperture_regular, phosphorName = "aperture", opticalMass = 1.0f, searchKeywords = "aperture camera screenshot photo lens optical"),
        StudioIconEntry("ph_camera", "Camera", PACK_PHOSPHOR, CAT_DISPLAY, R.drawable.ic_phosphor_camera_regular, phosphorName = "camera", opticalMass = 0.90f, searchKeywords = "camera screenshot capture frame photo"),

        StudioIconEntry("m3_cast", "M3 Cast", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_cast, opticalMass = 1.08f, searchKeywords = "cast stream tv screen"),
        StudioIconEntry("m3_cast_connected", "M3 Cast On", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_cast_connected, opticalMass = 1.08f, searchKeywords = "cast connected active tv screen"),
        StudioIconEntry("m3_subtitles", "M3 Subtitles", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_subtitles_outline, opticalMass = 0.88f, searchKeywords = "subtitles cc closed captioning"),
        StudioIconEntry("m3_subtitles_filled", "M3 Solid CC", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_subtitles, opticalMass = 0.88f, searchKeywords = "subtitles cc solid filled closed captioning"),
        StudioIconEntry("m3_subtitles_off", "M3 CC Off", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_subtitles_off, opticalMass = 0.88f, searchKeywords = "subtitles off cc disabled"),
        StudioIconEntry("m3_pip", "M3 PiP", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_pip, opticalMass = 0.88f, searchKeywords = "pip picture in picture floating"),
        StudioIconEntry("m3_aspect_ratio", "M3 Aspect Ratio", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_aspect_ratio, opticalMass = 0.90f, searchKeywords = "aspect ratio crop fit stretch frame"),
        StudioIconEntry("m3_fullscreen", "M3 Fullscreen", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_fullscreen_expand, opticalMass = 1.05f, searchKeywords = "fullscreen expand maximize"),
        StudioIconEntry("m3_rotate", "M3 Rotate", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_rotate, opticalMass = 1.0f, searchKeywords = "rotate orientation screen flip portrait landscape"),
        StudioIconEntry("m3_screenshot", "M3 Screenshot", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_screenshot, opticalMass = 0.90f, searchKeywords = "screenshot capture photo camera"),
        StudioIconEntry("m3_brightness", "M3 Brightness", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_brightness, opticalMass = 1.0f, searchKeywords = "brightness sun light screen display"),
        StudioIconEntry("m3_movie", "M3 Cinema Screen", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_movie, opticalMass = 0.90f, searchKeywords = "movie cinema film screen theater"),
        StudioIconEntry("m3_interface_layout", "M3 Layout", PACK_M3, CAT_DISPLAY, R.drawable.ic_m3_interface_layout, opticalMass = 0.92f, searchKeywords = "interface layout studio dashboard grid"),

        StudioIconEntry("sharp_cast", "Cinema Cast", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_cast, opticalMass = 1.08f, searchKeywords = "sharp youtube cinema cast stream"),
        StudioIconEntry("sharp_cast_connected", "Cinema Cast On", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_cast_connected, opticalMass = 1.08f, searchKeywords = "sharp youtube cinema cast connected"),
        StudioIconEntry("sharp_subtitles", "Cinema Subtitles", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_subtitles_outline, opticalMass = 0.88f, searchKeywords = "sharp youtube cinema subtitles cc"),
        StudioIconEntry("sharp_subtitles_filled", "Cinema Solid CC", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_subtitles, opticalMass = 0.88f, searchKeywords = "sharp youtube cinema subtitles solid filled cc"),
        StudioIconEntry("sharp_subtitles_off", "Cinema CC Off", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_subtitles_off, opticalMass = 0.88f, searchKeywords = "sharp youtube cinema subtitles off"),
        StudioIconEntry("sharp_pip", "Cinema PiP", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_pip, opticalMass = 0.88f, searchKeywords = "sharp youtube cinema pip picture in picture"),
        StudioIconEntry("sharp_aspect_ratio", "Cinema Aspect", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_aspect_ratio, opticalMass = 0.90f, searchKeywords = "sharp youtube cinema aspect ratio crop"),
        StudioIconEntry("sharp_rotate", "Cinema Rotate", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_rotate, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema rotate orientation"),
        StudioIconEntry("sharp_screenshot", "Cinema Capture", PACK_CINEMA, CAT_DISPLAY, R.drawable.ic_sharp_screenshot, opticalMass = 0.90f, searchKeywords = "sharp youtube cinema screenshot capture"),

        StudioIconEntry("yt_closed_caption", "YT Captions", PACK_MORPHE_YT, CAT_DISPLAY, R.drawable.yt_ic_closed_caption, opticalMass = 0.88f, searchKeywords = "youtube morphe cc subtitles closed caption"),
        StudioIconEntry("yt_fullscreen_enter", "YT Fullscreen", PACK_MORPHE_YT, CAT_DISPLAY, R.drawable.yt_ic_fullscreen_enter, opticalMass = 1.05f, searchKeywords = "youtube morphe fullscreen expand aspect"),
        StudioIconEntry("yt_fullscreen_exit", "YT Exit Full", PACK_MORPHE_YT, CAT_DISPLAY, R.drawable.yt_ic_fullscreen_exit, opticalMass = 1.05f, searchKeywords = "youtube morphe fullscreen exit collapse"),
        StudioIconEntry("morphe_brightness", "Morphe Bright", PACK_MORPHE_YT, CAT_DISPLAY, R.drawable.morphe_ic_sc_brightness_high, opticalMass = 1.0f, searchKeywords = "morphe brightness sun light"),

        StudioIconEntry("classic_aspect_ratio", "Classic Aspect", PACK_CLASSIC_MX, CAT_DISPLAY, R.drawable.ic_aspect_ratio, opticalMass = 0.92f, searchKeywords = "classic mx aspect ratio resize fit crop"),
        StudioIconEntry("classic_pip", "Classic PiP", PACK_CLASSIC_MX, CAT_DISPLAY, R.drawable.ic_pip, opticalMass = 0.90f, searchKeywords = "classic mx pip floating window"),
        StudioIconEntry("classic_subtitle_track", "Classic Script", PACK_CLASSIC_MX, CAT_DISPLAY, R.drawable.ic_subtitle_track, opticalMass = 0.92f, searchKeywords = "classic mx subtitle text script lines"),
        StudioIconEntry("classic_brightness", "Classic Bright", PACK_CLASSIC_MX, CAT_DISPLAY, R.drawable.ic_brightness, opticalMass = 1.0f, searchKeywords = "classic mx brightness sun light"),
        StudioIconEntry("classic_screen_rotate", "Classic Rotate", PACK_CLASSIC_MX, CAT_DISPLAY, R.drawable.ic_screen_rotation_alt, opticalMass = 1.0f, searchKeywords = "classic mx screen rotation flip orientation"),

        StudioIconEntry("ms_rotate_screen", "Symbol Rotate", PACK_MS, CAT_DISPLAY, R.drawable.ic_ms_rotate_screen, opticalMass = 1.0f, searchKeywords = "material symbols rotate screen orientation"),
        StudioIconEntry("ms_screenshot", "Symbol Capture", PACK_MS, CAT_DISPLAY, R.drawable.ic_ms_screenshot, opticalMass = 0.92f, searchKeywords = "material symbols screenshot capture photo"),
        StudioIconEntry("ms_layout", "Symbol Layout", PACK_MS, CAT_DISPLAY, R.drawable.ic_ms_layout, opticalMass = 0.92f, searchKeywords = "material symbols interface layout grid"),

        StudioIconEntry("freedom_cast_tv", "Freedom Cast", PACK_FREEDOM, CAT_DISPLAY, R.drawable.ic_freedom_cast_tv, opticalMass = 1.05f, searchKeywords = "freedom canvas cast tv screen"),
        StudioIconEntry("freedom_closed_captions", "Freedom CC", PACK_FREEDOM, CAT_DISPLAY, R.drawable.ic_freedom_closed_captions, opticalMass = 0.90f, searchKeywords = "freedom canvas closed captions cc subtitles"),
        StudioIconEntry("freedom_aspect_ratio", "Freedom Aspect", PACK_FREEDOM, CAT_DISPLAY, R.drawable.ic_freedom_aspect_ratio, opticalMass = 0.95f, searchKeywords = "freedom canvas aspect ratio brackets"),
        StudioIconEntry("freedom_screen_rotate", "Freedom Rotate", PACK_FREEDOM, CAT_DISPLAY, R.drawable.ic_freedom_screen_rotate, opticalMass = 1.0f, searchKeywords = "freedom canvas screen rotate orientation"),
        StudioIconEntry("freedom_interface_grid", "Freedom Grid", PACK_FREEDOM, CAT_DISPLAY, R.drawable.ic_freedom_interface_grid, opticalMass = 0.95f, searchKeywords = "freedom canvas interface grid layout"),

        // ---------- NAVIGATION & ARROWS ----------
        StudioIconEntry("ph_caret_left", "Caret Left", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_caret_left_regular, phosphorName = "caret_left", opticalMass = 1.08f, searchKeywords = "caret left chevron back return arrow"),
        StudioIconEntry("ph_caret_down", "Caret Down", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_caret_down_regular, phosphorName = "caret_down", opticalMass = 1.08f, searchKeywords = "caret down chevron dropdown bottom arrow"),
        StudioIconEntry("ph_arrow_left", "Arrow Left", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_arrow_left_regular, phosphorName = "arrow_left", opticalMass = 1.08f, searchKeywords = "arrow left back exit return navigation"),
        StudioIconEntry("ph_crosshair", "Crosshair", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_crosshair_regular, phosphorName = "crosshair", opticalMass = 1.08f, searchKeywords = "crosshair target reticle center aim super button"),
        StudioIconEntry("ph_target", "Target Reticle", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_target_regular, phosphorName = "target", opticalMass = 1.0f, searchKeywords = "target bullseye reticle goal aim"),
        StudioIconEntry("ph_arrows_cardinal", "Cardinal", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_arrows_cardinal_regular, phosphorName = "arrows_cardinal", opticalMass = 1.08f, searchKeywords = "cardinal arrows compass four directions nav pan move"),
        StudioIconEntry("ph_arrows_out_cardinal", "Cardinal Out", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_arrows_out_cardinal_regular, phosphorName = "arrows_out_cardinal", opticalMass = 1.08f, searchKeywords = "cardinal arrows out move drag pan super"),
        StudioIconEntry("ph_arrows_clockwise", "Cycle CW", PACK_PHOSPHOR, CAT_NAVIGATION, R.drawable.ic_phosphor_arrows_clockwise_regular, phosphorName = "arrows_clockwise", opticalMass = 1.0f, searchKeywords = "arrows clockwise cycle reload sync rotate"),

        StudioIconEntry("m3_back", "M3 Back Arrow", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_back, opticalMass = 1.08f, searchKeywords = "back arrow left return exit"),
        StudioIconEntry("m3_chevron_left", "M3 Chevron", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_chevron_left, opticalMass = 1.08f, searchKeywords = "chevron left back navigation"),
        StudioIconEntry("m3_dropdown_chevron", "M3 Dropdown", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_dropdown_chevron, opticalMass = 1.08f, searchKeywords = "dropdown chevron down expand collapse"),
        StudioIconEntry("m3_close", "M3 Close", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_close, opticalMass = 1.0f, searchKeywords = "close cancel dismiss exit x"),
        StudioIconEntry("m3_menu", "M3 Menu", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_menu, opticalMass = 0.95f, searchKeywords = "menu hamburger drawer three lines"),
        StudioIconEntry("m3_search", "M3 Search", PACK_M3, CAT_NAVIGATION, R.drawable.ic_m3_search, opticalMass = 1.0f, searchKeywords = "search find magnifying glass"),

        StudioIconEntry("sharp_back", "Cinema Back", PACK_CINEMA, CAT_NAVIGATION, R.drawable.ic_sharp_back, opticalMass = 1.08f, searchKeywords = "sharp youtube cinema back arrow left return"),
        StudioIconEntry("sharp_dropdown_chevron", "Cinema Chevron", PACK_CINEMA, CAT_NAVIGATION, R.drawable.ic_sharp_dropdown_chevron, opticalMass = 1.08f, searchKeywords = "sharp youtube cinema chevron dropdown"),

        StudioIconEntry("morphe_arrow_left", "Morphe Back", PACK_MORPHE_YT, CAT_NAVIGATION, R.drawable.morphe_settings_toolbar_arrow_left, opticalMass = 1.08f, searchKeywords = "morphe youtube arrow left back"),
        StudioIconEntry("morphe_arrow_left_bold", "Morphe Bold Arrow", PACK_MORPHE_YT, CAT_NAVIGATION, R.drawable.morphe_settings_toolbar_arrow_left_bold, opticalMass = 1.08f, searchKeywords = "bold morphe youtube arrow left back"),
        StudioIconEntry("yt_chevron_right", "YT Chevron", PACK_MORPHE_YT, CAT_NAVIGATION, R.drawable.yt_ic_chevron_right, opticalMass = 1.08f, searchKeywords = "youtube morphe chevron right arrow"),

        StudioIconEntry("classic_arrow_left", "Classic Back", PACK_CLASSIC_MX, CAT_NAVIGATION, R.drawable.ic_arrow_left, opticalMass = 1.08f, searchKeywords = "classic mx arrow left back"),
        StudioIconEntry("classic_close", "Classic Close", PACK_CLASSIC_MX, CAT_NAVIGATION, R.drawable.ic_close, opticalMass = 1.0f, searchKeywords = "classic mx close x dismiss"),

        StudioIconEntry("freedom_super_reticle", "Freedom Reticle", PACK_FREEDOM, CAT_NAVIGATION, R.drawable.ic_freedom_super_reticle, opticalMass = 1.05f, searchKeywords = "freedom canvas super button reticle diamond"),
        StudioIconEntry("freedom_sort_bars", "Freedom Bars", PACK_FREEDOM, CAT_NAVIGATION, R.drawable.ic_freedom_sort_bars, opticalMass = 1.0f, searchKeywords = "freedom canvas sort bars lines menu"),

        // ---------- SYSTEM & CONTROLS ----------
        StudioIconEntry("ph_lock_simple", "Padlock", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_lock_simple_regular, phosphorName = "lock_simple", opticalMass = 0.92f, searchKeywords = "lock secure security padlock privacy"),
        StudioIconEntry("ph_lock_simple_open", "Open Lock", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_lock_simple_open_regular, phosphorName = "lock_simple_open", opticalMass = 0.92f, searchKeywords = "unlock open lock accessible"),
        StudioIconEntry("ph_gear", "Gear", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_gear_regular, phosphorName = "gear", opticalMass = 0.95f, searchKeywords = "gear settings options config system setup"),
        StudioIconEntry("ph_speedometer", "Speedometer", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_speedometer_regular, phosphorName = "speedometer", opticalMass = 1.0f, searchKeywords = "speed speedometer gauge velocity rate fast"),
        StudioIconEntry("ph_gauge", "Round Gauge", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_gauge_regular, phosphorName = "gauge", opticalMass = 1.0f, searchKeywords = "gauge dial meter speedometer hw"),
        StudioIconEntry("ph_dots_three_vertical", "3 Dots", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_dots_three_vertical_regular, phosphorName = "dots_three_vertical", opticalMass = 1.0f, searchKeywords = "overflow menu three dots more options"),
        StudioIconEntry("ph_info", "Info", PACK_PHOSPHOR, CAT_CONTROLS, R.drawable.ic_phosphor_info_regular, phosphorName = "info", opticalMass = 1.0f, searchKeywords = "info information media stats details about"),

        StudioIconEntry("m3_lock", "M3 Lock", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_lock, opticalMass = 0.92f, searchKeywords = "lock security rounded padlock"),
        StudioIconEntry("m3_lock_open", "M3 Unlocked", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_lock_open, opticalMass = 0.92f, searchKeywords = "unlock open lock rounded"),
        StudioIconEntry("m3_overflow", "M3 Overflow", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_overflow, opticalMass = 1.0f, searchKeywords = "overflow three dots menu more"),
        StudioIconEntry("m3_settings", "M3 Settings", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_settings, opticalMass = 0.95f, searchKeywords = "settings gear preferences options"),
        StudioIconEntry("m3_touch_app", "M3 Touch Lock", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_touch_app, opticalMass = 1.05f, searchKeywords = "touch gestures lock hand tap click"),
        StudioIconEntry("m3_media_info", "M3 Media Info", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_media_info, opticalMass = 0.90f, searchKeywords = "info stats nerds media details"),
        StudioIconEntry("m3_info", "M3 Info Circle", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_info, opticalMass = 1.0f, searchKeywords = "info circle about details"),
        StudioIconEntry("m3_sync", "M3 Sync", PACK_M3, CAT_CONTROLS, R.drawable.ic_m3_sync, opticalMass = 1.0f, searchKeywords = "sync refresh reload cycle"),

        StudioIconEntry("sharp_lock", "Cinema Lock", PACK_CINEMA, CAT_CONTROLS, R.drawable.ic_sharp_lock, opticalMass = 0.92f, searchKeywords = "sharp youtube cinema lock padlock"),
        StudioIconEntry("sharp_lock_open", "Cinema Unlocked", PACK_CINEMA, CAT_CONTROLS, R.drawable.ic_sharp_lock_open, opticalMass = 0.92f, searchKeywords = "sharp youtube cinema unlock open lock"),
        StudioIconEntry("sharp_overflow", "Cinema Dots", PACK_CINEMA, CAT_CONTROLS, R.drawable.ic_sharp_overflow, opticalMass = 1.0f, searchKeywords = "sharp youtube cinema overflow three dots menu"),

        StudioIconEntry("yt_gear", "YT Gear", PACK_MORPHE_YT, CAT_CONTROLS, R.drawable.yt_ic_gear, opticalMass = 0.95f, searchKeywords = "youtube morphe settings gear menu"),
        StudioIconEntry("morphe_speed", "Morphe Speed", PACK_MORPHE_YT, CAT_CONTROLS, R.drawable.morphe_ic_sc_speed, opticalMass = 1.0f, searchKeywords = "morphe youtube speed gauge meter"),
        StudioIconEntry("morphe_speed_sharp", "Morphe Speed Sharp", PACK_MORPHE_YT, CAT_CONTROLS, R.drawable.morphe_ic_sc_speed_sharp, opticalMass = 1.0f, searchKeywords = "morphe youtube speed sharp gauge"),

        StudioIconEntry("classic_lock", "Classic Lock", PACK_CLASSIC_MX, CAT_CONTROLS, R.drawable.ic_lock, opticalMass = 0.92f, searchKeywords = "classic mx padlock lock"),
        StudioIconEntry("classic_lock_open", "Classic Unlock", PACK_CLASSIC_MX, CAT_CONTROLS, R.drawable.ic_lock_open, opticalMass = 0.92f, searchKeywords = "classic mx unlock open padlock"),

        StudioIconEntry("ms_lock", "Symbol Lock", PACK_MS, CAT_CONTROLS, R.drawable.ic_ms_lock, opticalMass = 0.92f, searchKeywords = "material symbols lock padlock"),
        StudioIconEntry("ms_info", "Symbol Info", PACK_MS, CAT_CONTROLS, R.drawable.ic_ms_info, opticalMass = 1.0f, searchKeywords = "material symbols info media details"),

        StudioIconEntry("freedom_speed_gauge", "Freedom Speed", PACK_FREEDOM, CAT_CONTROLS, R.drawable.ic_freedom_speed_gauge, opticalMass = 1.0f, searchKeywords = "freedom canvas speed gauge needle"),
        StudioIconEntry("freedom_settings_gear", "Freedom Gear", PACK_FREEDOM, CAT_CONTROLS, R.drawable.ic_freedom_settings_gear, opticalMass = 0.95f, searchKeywords = "freedom canvas settings gear"),
        StudioIconEntry("freedom_hardware_chip", "Freedom Chip", PACK_FREEDOM, CAT_CONTROLS, R.drawable.ic_freedom_hardware_chip, opticalMass = 0.95f, searchKeywords = "freedom canvas hardware decoder chip cpu"),
        StudioIconEntry("freedom_info_circle", "Freedom Info", PACK_FREEDOM, CAT_CONTROLS, R.drawable.ic_freedom_info_circle, opticalMass = 1.0f, searchKeywords = "freedom canvas info circle details"),

        // ---------- BADGES & ACTIONS ----------
        StudioIconEntry("ph_bookmark", "Bookmark", PACK_PHOSPHOR, CAT_BADGES, R.drawable.ic_phosphor_bookmark_regular, phosphorName = "bookmark", opticalMass = 0.92f, searchKeywords = "bookmark ribbon save favorite marker chapter"),
        StudioIconEntry("ph_bookmark_simple", "Simple Ribbon", PACK_PHOSPHOR, CAT_BADGES, R.drawable.ic_phosphor_bookmark_simple_regular, phosphorName = "bookmark_simple", opticalMass = 0.92f, searchKeywords = "bookmark simple clean ribbon save"),
        StudioIconEntry("ph_push_pin", "Push Pin", PACK_PHOSPHOR, CAT_BADGES, R.drawable.ic_phosphor_push_pin_regular, phosphorName = "push_pin", opticalMass = 1.05f, searchKeywords = "pin push thumbtack save fix floating"),
        StudioIconEntry("ph_lightning", "Lightning", PACK_PHOSPHOR, CAT_BADGES, R.drawable.ic_phosphor_lightning_regular, phosphorName = "lightning", opticalMass = 1.05f, searchKeywords = "lightning bolt flash speed power energy quick"),
        StudioIconEntry("ph_sparkle", "Sparkle", PACK_PHOSPHOR, CAT_BADGES, R.drawable.ic_phosphor_sparkle_regular, phosphorName = "sparkle", opticalMass = 1.05f, searchKeywords = "sparkle star magic clean quick actions super"),

        StudioIconEntry("m3_bookmark", "M3 Bookmark", PACK_M3, CAT_BADGES, R.drawable.ic_m3_bookmark, opticalMass = 0.92f, searchKeywords = "bookmark save ribbon favorite"),
        StudioIconEntry("m3_bookmark_filled", "M3 Solid Bookmark", PACK_M3, CAT_BADGES, R.drawable.ic_m3_bookmark_filled, opticalMass = 0.92f, searchKeywords = "bookmark filled solid ribbon favorite"),
        StudioIconEntry("m3_star", "M3 Star", PACK_M3, CAT_BADGES, R.drawable.ic_m3_star, opticalMass = 1.0f, searchKeywords = "star favorite bookmark like badge"),
        StudioIconEntry("m3_floating_pin", "M3 Pin", PACK_M3, CAT_BADGES, R.drawable.ic_m3_floating_pin, opticalMass = 1.05f, searchKeywords = "pin floating thumbtack save"),
        StudioIconEntry("m3_share", "M3 Share", PACK_M3, CAT_BADGES, R.drawable.ic_m3_share, opticalMass = 1.08f, searchKeywords = "share export send"),
        StudioIconEntry("m3_palette", "M3 Palette", PACK_M3, CAT_BADGES, R.drawable.ic_m3_palette, opticalMass = 1.0f, searchKeywords = "palette theme color art paint"),
        StudioIconEntry("m3_folder", "M3 Folder", PACK_M3, CAT_BADGES, R.drawable.ic_m3_folder, opticalMass = 0.88f, searchKeywords = "folder directory files library"),
        StudioIconEntry("m3_check", "M3 Check", PACK_M3, CAT_BADGES, R.drawable.ic_m3_check, opticalMass = 1.0f, searchKeywords = "check done confirm tick"),
        StudioIconEntry("m3_add", "M3 Plus", PACK_M3, CAT_BADGES, R.drawable.ic_m3_add, opticalMass = 1.0f, searchKeywords = "add plus create new"),
        StudioIconEntry("m3_edit", "M3 Edit", PACK_M3, CAT_BADGES, R.drawable.ic_m3_edit, opticalMass = 0.95f, searchKeywords = "edit pencil modify rename"),
        StudioIconEntry("m3_delete", "M3 Delete", PACK_M3, CAT_BADGES, R.drawable.ic_m3_delete, opticalMass = 0.95f, searchKeywords = "delete trash remove"),
        StudioIconEntry("m3_cloud", "M3 Cloud", PACK_M3, CAT_BADGES, R.drawable.ic_m3_cloud, opticalMass = 0.95f, searchKeywords = "cloud network remote web"),
        StudioIconEntry("m3_lan", "M3 LAN", PACK_M3, CAT_BADGES, R.drawable.ic_m3_lan, opticalMass = 0.95f, searchKeywords = "lan smb network server share"),
        StudioIconEntry("m3_history", "M3 History", PACK_M3, CAT_BADGES, R.drawable.ic_m3_history, opticalMass = 1.0f, searchKeywords = "history clock recent time"),
        StudioIconEntry("m3_download", "M3 Download", PACK_M3, CAT_BADGES, R.drawable.ic_m3_download, opticalMass = 0.95f, searchKeywords = "download save offline"),

        StudioIconEntry("sharp_bookmark", "Cinema Ribbon", PACK_CINEMA, CAT_BADGES, R.drawable.ic_sharp_bookmark_border, opticalMass = 0.92f, searchKeywords = "sharp youtube cinema bookmark save ribbon"),
        StudioIconEntry("sharp_bookmark_filled", "Cinema Solid", PACK_CINEMA, CAT_BADGES, R.drawable.ic_sharp_bookmark, opticalMass = 0.92f, searchKeywords = "sharp youtube cinema bookmark solid filled"),
        StudioIconEntry("sharp_share", "Cinema Share", PACK_CINEMA, CAT_BADGES, R.drawable.ic_sharp_share, opticalMass = 1.08f, searchKeywords = "sharp youtube cinema share export"),

        StudioIconEntry("classic_pin", "Classic Pin", PACK_CLASSIC_MX, CAT_BADGES, R.drawable.ic_pin, opticalMass = 1.05f, searchKeywords = "classic mx pin floating"),
        StudioIconEntry("ms_share", "Symbol Share", PACK_MS, CAT_BADGES, R.drawable.ic_ms_share, opticalMass = 1.08f, searchKeywords = "material symbols share export"),

        StudioIconEntry("freedom_bookmark_ribbon", "Freedom Ribbon", PACK_FREEDOM, CAT_BADGES, R.drawable.ic_freedom_bookmark_ribbon, opticalMass = 0.92f, searchKeywords = "freedom canvas bookmark ribbon save"),
        StudioIconEntry("freedom_share_nodes", "Freedom Share", PACK_FREEDOM, CAT_BADGES, R.drawable.ic_freedom_share_nodes, opticalMass = 1.08f, searchKeywords = "freedom canvas share network nodes"),
        StudioIconEntry("freedom_sleep_moon", "Freedom Moon", PACK_FREEDOM, CAT_BADGES, R.drawable.ic_freedom_sleep_moon, opticalMass = 0.95f, searchKeywords = "freedom canvas sleep moon night")
    )

    private val iconMap: Map<String, StudioIconEntry> = allIcons.associateBy { it.id }

    fun findEntry(id: String): StudioIconEntry? = iconMap[id]

    /**
     * Resolves the optical mass normalization scaling factor.
     * Dense rectangular silhouettes scale down to ~0.88x; thin wireframes boost to 1.08x.
     */
    fun getNormalizedScale(idOrCanonical: String): Float {
        val entry = iconMap[idOrCanonical]
        if (entry != null) return entry.opticalMass
        return when (idOrCanonical) {
            "subtitles", "pip", "screenshot", "aspect_ratio", "media_info", "lock",
            "m3_subtitles", "sharp_subtitles", "yt_closed_caption", "classic_aspect_ratio", "classic_pip" -> 0.88f
            "cast", "share", "back", "equalizer", "audio_track", "waveform", "faders",
            "ph_waveform", "freedom_share_nodes", "ms_share" -> 1.08f
            else -> 1.0f
        }
    }

    /**
     * Filters the library based on active pack filter, category chip, and instant search query.
     * Returns pairs of (StudioIconEntry, resolvedDrawableResource) respecting the given stroke weight.
     */
    fun filterIcons(
        packFilter: String,
        categoryFilter: String,
        query: String,
        weight: String = "regular"
    ): List<Pair<StudioIconEntry, Int>> {
        val cleanQuery = query.trim().lowercase()

        return allIcons.filter { entry ->
            val matchesPack = packFilter == PACK_ALL || entry.pack == packFilter
            val matchesCategory = categoryFilter == CAT_ALL || entry.category == categoryFilter
            val matchesSearch = cleanQuery.isEmpty() ||
                entry.label.lowercase().contains(cleanQuery) ||
                entry.id.lowercase().contains(cleanQuery) ||
                entry.searchKeywords.lowercase().contains(cleanQuery) ||
                packDisplayName(entry.pack).lowercase().contains(cleanQuery)

            matchesPack && matchesCategory && matchesSearch
        }.map { entry ->
            val res = if (entry.phosphorName != null) {
                StudioIconVariants.getPhosphorDrawable(entry.phosphorName, weight)
            } else {
                entry.baseDrawableRes
            }
            Pair(entry, res)
        }
    }

    /**
     * Smart contextual suggestions matching the specific action token across all packs.
     */
    fun getContextualRecommendations(
        canonicalId: String,
        iconSet: String = StudioIconSet.MATERIAL_3
    ): List<StudioIconVariantOption> {
        val defRes = StudioIconVariants.resolveDrawable(StudioToken(canonicalId), iconSet)

        return when (canonicalId) {
            "back" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_back", "M3 Round", R.drawable.ic_m3_back, "Material 3 rounded arrow"),
                StudioIconVariantOption("sharp_back", "Cinema", R.drawable.ic_sharp_back, "Sharp YouTube arrow"),
                StudioIconVariantOption("morphe_arrow_left_bold", "Morphe Bold", R.drawable.morphe_settings_toolbar_arrow_left_bold, "Bold Morphe arrow"),
                StudioIconVariantOption("classic_arrow_left", "Classic MX", R.drawable.ic_arrow_left, "Classic MX arrow"),
                StudioIconVariantOption("ph_caret_left", "Chevron", R.drawable.ic_phosphor_caret_left_regular, "Minimalist chevron"),
                StudioIconVariantOption("m3_close", "Close (✕)", R.drawable.ic_m3_close, "Exit video player style")
            )
            "play_pause" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_play", "M3 Round", R.drawable.ic_m3_play, "Material 3 rounded play"),
                StudioIconVariantOption("sharp_play", "Cinema", R.drawable.ic_sharp_play, "Sharp Euclidean triangle"),
                StudioIconVariantOption("yt_play", "Morphe YT", R.drawable.yt_ic_play, "Original YouTube play"),
                StudioIconVariantOption("classic_play", "Classic MX", R.drawable.ic_play, "Classic solid play"),
                StudioIconVariantOption("ph_play", "Phosphor", R.drawable.ic_phosphor_play_regular, "Phosphor precision play")
            )
            "prev" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_prev", "M3 Prev", R.drawable.ic_m3_prev, "Material 3 rounded previous"),
                StudioIconVariantOption("sharp_prev", "Cinema", R.drawable.ic_sharp_prev, "Sharp YouTube previous"),
                StudioIconVariantOption("yt_prev", "Morphe YT", R.drawable.yt_ic_skip_previous, "Original YouTube previous"),
                StudioIconVariantOption("classic_prev", "Classic MX", R.drawable.ic_skip_prev, "Classic MX previous"),
                StudioIconVariantOption("ph_skip_back", "Phosphor", R.drawable.ic_phosphor_skip_back_regular, "Phosphor skip back")
            )
            "next" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_next", "M3 Next", R.drawable.ic_m3_next, "Material 3 rounded next"),
                StudioIconVariantOption("sharp_next", "Cinema", R.drawable.ic_sharp_next, "Sharp YouTube next"),
                StudioIconVariantOption("yt_next", "Morphe YT", R.drawable.yt_ic_skip_next, "Original YouTube next"),
                StudioIconVariantOption("classic_next", "Classic MX", R.drawable.ic_skip_next, "Classic MX next"),
                StudioIconVariantOption("ph_skip_forward", "Phosphor", R.drawable.ic_phosphor_skip_forward_regular, "Phosphor skip forward")
            )
            "seek_back_10" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_seek_back_10", "M3 -10s", R.drawable.ic_m3_seek_back_10, "Material 3 10s rewind"),
                StudioIconVariantOption("sharp_seek_back_10", "Cinema -10s", R.drawable.ic_sharp_seek_back_10, "Sharp 10s rewind"),
                StudioIconVariantOption("morphe_sb_backward", "Morphe", R.drawable.morphe_sb_backward, "Morphe double rewind arrow"),
                StudioIconVariantOption("ph_rewind", "Phos Rew", R.drawable.ic_phosphor_rewind_regular, "Phosphor rewind"),
                StudioIconVariantOption("ph_arrow_counter_clockwise", "Counter-CW", R.drawable.ic_phosphor_arrow_counter_clockwise_regular, "Circular rewind")
            )
            "seek_fwd_10" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_seek_fwd_10", "M3 +10s", R.drawable.ic_m3_seek_fwd_10, "Material 3 10s forward"),
                StudioIconVariantOption("sharp_seek_fwd_10", "Cinema +10s", R.drawable.ic_sharp_seek_fwd_10, "Sharp 10s forward"),
                StudioIconVariantOption("morphe_sb_forward", "Morphe", R.drawable.morphe_sb_forward, "Morphe double forward arrow"),
                StudioIconVariantOption("ph_fast_forward", "Phos Fwd", R.drawable.ic_phosphor_fast_forward_regular, "Phosphor fast forward"),
                StudioIconVariantOption("ph_arrow_clockwise", "Clockwise", R.drawable.ic_phosphor_arrow_clockwise_regular, "Circular forward")
            )
            "mute" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_mute", "M3 Mute", R.drawable.ic_m3_mute, "Rounded slashed speaker"),
                StudioIconVariantOption("sharp_mute", "Cinema", R.drawable.ic_sharp_mute, "Sharp slashed cone"),
                StudioIconVariantOption("morphe_volume_mute", "Morphe", R.drawable.morphe_ic_sc_volume_mute, "Morphe slashed speaker"),
                StudioIconVariantOption("classic_mute", "Classic MX", R.drawable.ic_mute, "Classic MX mute"),
                StudioIconVariantOption("ph_speaker_slash", "Phosphor", R.drawable.ic_phosphor_speaker_slash_regular, "Slashed speaker cone")
            )
            "audio_track" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_audio_track", "M3 Note", R.drawable.ic_m3_audio_track, "Material 3 musical note"),
                StudioIconVariantOption("classic_audiotrack", "Classic MX", R.drawable.ic_audiotrack, "Classic MX audio note"),
                StudioIconVariantOption("freedom_audio_wave", "Freedom Wave", R.drawable.ic_freedom_audio_wave, "Freedom sound wave"),
                StudioIconVariantOption("ph_waveform", "Waveform", R.drawable.ic_phosphor_waveform_regular, "Phosphor sound wave"),
                StudioIconVariantOption("ph_music_notes", "Phos Notes", R.drawable.ic_phosphor_music_notes_regular, "Phosphor musical notes")
            )
            "lock" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_lock", "M3 Lock", R.drawable.ic_m3_lock, "Rounded padlock"),
                StudioIconVariantOption("sharp_lock", "Cinema", R.drawable.ic_sharp_lock, "Sharp 90-degree lock"),
                StudioIconVariantOption("classic_lock", "Classic MX", R.drawable.ic_lock, "Classic MX padlock"),
                StudioIconVariantOption("ms_lock", "Symbol", R.drawable.ic_ms_lock, "Material Symbols lock"),
                StudioIconVariantOption("ph_lock_simple", "Phosphor", R.drawable.ic_phosphor_lock_simple_regular, "Phosphor padlock"),
                StudioIconVariantOption("m3_touch_app", "Touch Lock", R.drawable.ic_m3_touch_app, "Touch gesture lock")
            )
            "cast" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_cast", "M3 Cast", R.drawable.ic_m3_cast, "Material 3 rounded cast"),
                StudioIconVariantOption("sharp_cast", "Cinema", R.drawable.ic_sharp_cast, "Sharp YouTube cast waves"),
                StudioIconVariantOption("freedom_cast_tv", "Freedom", R.drawable.ic_freedom_cast_tv, "Freedom Canvas Cast TV"),
                StudioIconVariantOption("ph_screencast", "Phosphor", R.drawable.ic_phosphor_screencast_regular, "Phosphor screen stream")
            )
            "subtitles" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_subtitles", "M3 CC", R.drawable.ic_m3_subtitles_outline, "Material 3 rounded CC"),
                StudioIconVariantOption("sharp_subtitles", "Cinema CC", R.drawable.ic_sharp_subtitles_outline, "Sharp rectangular CC"),
                StudioIconVariantOption("yt_closed_caption", "Morphe YT", R.drawable.yt_ic_closed_caption, "Original YouTube CC"),
                StudioIconVariantOption("classic_subtitle_track", "Classic Script", R.drawable.ic_subtitle_track, "Classic MX dialog lines"),
                StudioIconVariantOption("freedom_closed_captions", "Freedom CC", R.drawable.ic_freedom_closed_captions, "Freedom Canvas CC"),
                StudioIconVariantOption("ph_closed_captioning", "Phosphor", R.drawable.ic_phosphor_closed_captioning_regular, "Phosphor CC box")
            )
            "loop" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_loop", "M3 Loop", R.drawable.ic_m3_loop, "Material 3 loop"),
                StudioIconVariantOption("sharp_loop", "Cinema", R.drawable.ic_sharp_loop, "Sharp cinema loop"),
                StudioIconVariantOption("classic_loop_off", "Classic MX", R.drawable.ic_loop_off, "Classic MX loop"),
                StudioIconVariantOption("freedom_loop", "Freedom", R.drawable.ic_freedom_loop_arrows, "Freedom Canvas loop arrows"),
                StudioIconVariantOption("ph_repeat", "Phosphor", R.drawable.ic_phosphor_repeat_regular, "Phosphor repeat")
            )
            "shuffle" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_shuffle", "M3 Shuffle", R.drawable.ic_m3_shuffle, "Material 3 shuffle"),
                StudioIconVariantOption("sharp_shuffle", "Cinema", R.drawable.ic_sharp_shuffle, "Sharp cinema shuffle"),
                StudioIconVariantOption("ms_shuffle", "Symbol", R.drawable.ic_ms_shuffle, "Material Symbols shuffle"),
                StudioIconVariantOption("ph_shuffle", "Phosphor", R.drawable.ic_phosphor_shuffle_regular, "Phosphor shuffle")
            )
            "equalizer" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_equalizer", "M3 Bars", R.drawable.ic_m3_equalizer, "Material 3 EQ bars"),
                StudioIconVariantOption("sharp_equalizer", "Cinema", R.drawable.ic_sharp_equalizer, "Sharp cinema EQ bars"),
                StudioIconVariantOption("ms_equalizer", "Symbol", R.drawable.ic_ms_equalizer, "Material Symbols EQ"),
                StudioIconVariantOption("freedom_equalizer", "Freedom", R.drawable.ic_freedom_equalizer_sliders, "Freedom Canvas sliders"),
                StudioIconVariantOption("ph_sliders", "Phosphor", R.drawable.ic_phosphor_sliders_regular, "Phosphor sliders")
            )
            "overflow_menu" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_overflow", "M3 Dots", R.drawable.ic_m3_overflow, "Vertical 3 dots"),
                StudioIconVariantOption("sharp_overflow", "Cinema Dots", R.drawable.ic_sharp_overflow, "Sharp 3 dots"),
                StudioIconVariantOption("yt_gear", "Morphe Gear", R.drawable.yt_ic_gear, "Original YouTube gear"),
                StudioIconVariantOption("freedom_settings_gear", "Freedom Gear", R.drawable.ic_freedom_settings_gear, "Freedom Canvas gear"),
                StudioIconVariantOption("ph_dots_three_vertical", "Phos Dots", R.drawable.ic_phosphor_dots_three_vertical_regular, "Phosphor 3 dots"),
                StudioIconVariantOption("ph_gear", "Phos Gear", R.drawable.ic_phosphor_gear_regular, "Phosphor gear")
            )
            "dropdown_chevron" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_dropdown_chevron", "M3 Chevron", R.drawable.ic_m3_dropdown_chevron, "Material 3 chevron"),
                StudioIconVariantOption("sharp_dropdown_chevron", "Cinema", R.drawable.ic_sharp_dropdown_chevron, "Sharp YouTube chevron"),
                StudioIconVariantOption("yt_chevron_right", "Morphe YT", R.drawable.yt_ic_chevron_right, "YouTube chevron"),
                StudioIconVariantOption("ph_caret_down", "Phosphor", R.drawable.ic_phosphor_caret_down_regular, "Phosphor caret")
            )
            "speed" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("morphe_speed", "Morphe", R.drawable.morphe_ic_sc_speed, "Morphe speed gauge"),
                StudioIconVariantOption("morphe_speed_sharp", "Morphe Sharp", R.drawable.morphe_ic_sc_speed_sharp, "Morphe sharp gauge"),
                StudioIconVariantOption("freedom_speed_gauge", "Freedom", R.drawable.ic_freedom_speed_gauge, "Freedom Canvas gauge"),
                StudioIconVariantOption("ph_speedometer", "Phosphor", R.drawable.ic_phosphor_speedometer_regular, "Precision speedometer"),
                StudioIconVariantOption("ph_lightning", "Lightning", R.drawable.ic_phosphor_lightning_regular, "Fast bolt")
            )
            "super_button" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("freedom_super_reticle", "Freedom", R.drawable.ic_freedom_super_reticle, "Freedom diamond reticle"),
                StudioIconVariantOption("crosshair", "Crosshair", R.drawable.ic_phosphor_crosshair_regular, "Phosphor reticle crosshair"),
                StudioIconVariantOption("target", "Target", R.drawable.ic_phosphor_target_regular, "Bullseye target reticle"),
                StudioIconVariantOption("arrows_cardinal", "Cardinal", R.drawable.ic_phosphor_arrows_cardinal_regular, "4-way direction arrows"),
                StudioIconVariantOption("ph_sparkle", "Sparkle", R.drawable.ic_phosphor_sparkle_regular, "Magic quick action")
            )
            "bookmark", "chapters", "chapter_pill" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_bookmark", "M3 Ribbon", R.drawable.ic_m3_bookmark, "Material 3 rounded ribbon"),
                StudioIconVariantOption("sharp_bookmark", "Cinema", R.drawable.ic_sharp_bookmark_border, "Sharp cinema ribbon"),
                StudioIconVariantOption("freedom_bookmark_ribbon", "Freedom", R.drawable.ic_freedom_bookmark_ribbon, "Freedom Canvas ribbon"),
                StudioIconVariantOption("ph_bookmark", "Phosphor", R.drawable.ic_phosphor_bookmark_regular, "Phosphor ribbon"),
                StudioIconVariantOption("m3_star", "Star", R.drawable.ic_m3_star, "Favorite star"),
                StudioIconVariantOption("ph_list_bullets", "List Bullets", R.drawable.ic_phosphor_list_bullets_regular, "Chapters index")
            )
            "aspect_ratio" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_aspect_ratio", "M3 Ratio", R.drawable.ic_m3_aspect_ratio, "Material 3 rounded aspect"),
                StudioIconVariantOption("sharp_aspect_ratio", "Cinema", R.drawable.ic_sharp_aspect_ratio, "Sharp 90-degree aspect"),
                StudioIconVariantOption("yt_fullscreen_enter", "Morphe YT", R.drawable.yt_ic_fullscreen_enter, "YouTube fullscreen brackets"),
                StudioIconVariantOption("classic_aspect_ratio", "Classic MX", R.drawable.ic_aspect_ratio, "Classic MX aspect ratio"),
                StudioIconVariantOption("freedom_aspect_ratio", "Freedom", R.drawable.ic_freedom_aspect_ratio, "Freedom Canvas brackets"),
                StudioIconVariantOption("ph_crop", "Phos Crop", R.drawable.ic_phosphor_crop_regular, "Corner crop brackets")
            )
            "rotate", "video_rotation_flip" -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("m3_rotate", "M3 Rotate", R.drawable.ic_m3_rotate, "Circular rotation arrows"),
                StudioIconVariantOption("sharp_rotate", "Cinema", R.drawable.ic_sharp_rotate, "Sharp orientation arrows"),
                StudioIconVariantOption("classic_screen_rotate", "Classic MX", R.drawable.ic_screen_rotation_alt, "Classic MX screen rotation"),
                StudioIconVariantOption("ms_rotate_screen", "Symbol", R.drawable.ic_ms_rotate_screen, "Material Symbols rotate"),
                StudioIconVariantOption("freedom_screen_rotate", "Freedom", R.drawable.ic_freedom_screen_rotate, "Freedom Canvas rotate"),
                StudioIconVariantOption("ph_arrow_clockwise", "Clockwise", R.drawable.ic_phosphor_arrow_clockwise_regular, "Clockwise rotation arrow")
            )
            else -> listOf(
                StudioIconVariantOption("default", "Auto (Def)", defRes, "Follows Master Suite"),
                StudioIconVariantOption("ph_sparkle", "Sparkle", R.drawable.ic_phosphor_sparkle_regular, "Phosphor sparkle"),
                StudioIconVariantOption("ph_gear", "Gear", R.drawable.ic_phosphor_gear_regular, "Settings gear"),
                StudioIconVariantOption("m3_settings", "M3 Settings", R.drawable.ic_m3_settings, "Material 3 gear"),
                StudioIconVariantOption("freedom_settings_gear", "Freedom Gear", R.drawable.ic_freedom_settings_gear, "Freedom Canvas gear")
            )
        }
    }
}
