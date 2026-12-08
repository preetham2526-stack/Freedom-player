package com.freedom.player.feature.player

import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioIconSet
import com.freedom.player.core.data.StudioLayoutConfig
import com.freedom.player.core.data.StudioPresetHelper
import com.freedom.player.core.data.StudioSection
import com.freedom.player.core.data.StudioTemplates
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioZoneId
import com.freedom.player.core.ui.R
import com.freedom.player.core.ui.settings.StudioIconRegistry
import com.freedom.player.core.ui.settings.StudioIconVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies that [StudioIconVariants.resolveDrawable] respects the Master Icon Style ([StudioIconSet])
 * even when callers pass a non-null `defaultRes` (as all runtime dispatchers do), while still
 * falling back to `defaultRes` for unmapped token IDs and respecting explicit per-token overrides.
 */
class StudioIconVariantsMasterPullTest {

    @Test
    fun `default or null iconVariant follows Master Icon Style even when defaultRes is provided`() {
        val tokens = listOf(
            "back" to Triple(R.drawable.ic_m3_back, R.drawable.ic_sharp_back, R.drawable.ic_phosphor_arrow_left_regular),
            "prev" to Triple(R.drawable.ic_m3_prev, R.drawable.ic_sharp_prev, R.drawable.ic_phosphor_skip_back_regular),
            "next" to Triple(R.drawable.ic_m3_next, R.drawable.ic_sharp_next, R.drawable.ic_phosphor_skip_forward_regular),
            "seek_back_10" to Triple(R.drawable.ic_m3_seek_back_10, R.drawable.ic_sharp_seek_back_10, R.drawable.ic_phosphor_arrow_counter_clockwise_regular),
            "seek_fwd_10" to Triple(R.drawable.ic_m3_seek_fwd_10, R.drawable.ic_sharp_seek_fwd_10, R.drawable.ic_phosphor_arrow_clockwise_regular),
            "overflow_menu" to Triple(R.drawable.ic_m3_overflow, R.drawable.ic_sharp_overflow, R.drawable.ic_phosphor_dots_three_vertical_regular),
            "subtitles" to Triple(R.drawable.ic_m3_subtitles_outline, R.drawable.ic_sharp_subtitles_outline, R.drawable.ic_phosphor_closed_captioning_regular),
            "cast" to Triple(R.drawable.ic_m3_cast, R.drawable.ic_sharp_cast, R.drawable.ic_phosphor_screencast_regular),
            "aspect_ratio" to Triple(R.drawable.ic_m3_aspect_ratio, R.drawable.ic_sharp_aspect_ratio, R.drawable.ic_phosphor_corners_out_regular),
            "loop" to Triple(R.drawable.ic_m3_loop, R.drawable.ic_sharp_loop, R.drawable.ic_phosphor_repeat_regular),
            "mute" to Triple(R.drawable.ic_m3_mute, R.drawable.ic_sharp_mute, R.drawable.ic_phosphor_speaker_simple_slash_regular),
            "pip" to Triple(R.drawable.ic_m3_pip, R.drawable.ic_sharp_pip, R.drawable.ic_phosphor_picture_in_picture_regular),
            "bookmark" to Triple(R.drawable.ic_m3_bookmark, R.drawable.ic_sharp_bookmark_border, R.drawable.ic_phosphor_bookmark_regular),
            "audio_track" to Triple(R.drawable.ic_m3_audio_track, R.drawable.ic_sharp_audio_track, R.drawable.ic_phosphor_music_notes_regular),
            "background_play" to Triple(R.drawable.ic_m3_background_play, R.drawable.ic_sharp_background_play, R.drawable.ic_phosphor_headphones_regular),
            "rotate" to Triple(R.drawable.ic_m3_rotate, R.drawable.ic_sharp_rotate, R.drawable.ic_phosphor_arrows_clockwise_regular),
            "lock" to Triple(R.drawable.ic_m3_lock, R.drawable.ic_sharp_lock, R.drawable.ic_phosphor_lock_simple_regular),
            "shuffle" to Triple(R.drawable.ic_m3_shuffle, R.drawable.ic_sharp_shuffle, R.drawable.ic_phosphor_shuffle_regular),
            "screenshot" to Triple(R.drawable.ic_m3_screenshot, R.drawable.ic_sharp_screenshot, R.drawable.ic_phosphor_camera_regular),
            "equalizer" to Triple(R.drawable.ic_m3_equalizer, R.drawable.ic_sharp_equalizer, R.drawable.ic_phosphor_sliders_regular),
            "share" to Triple(R.drawable.ic_m3_share, R.drawable.ic_sharp_share, R.drawable.ic_phosphor_share_network_regular),
            "dropdown_chevron" to Triple(R.drawable.ic_m3_dropdown_chevron, R.drawable.ic_sharp_dropdown_chevron, R.drawable.ic_phosphor_caret_down_regular),
            "chapter_pill" to Triple(R.drawable.ic_m3_chapters, R.drawable.ic_sharp_chapters, R.drawable.ic_phosphor_list_bullets_regular),
            "chapters" to Triple(R.drawable.ic_m3_chapters, R.drawable.ic_sharp_chapters, R.drawable.ic_phosphor_list_bullets_regular)
        )

        for ((id, expected) in tokens) {
            val (m3Res, sharpRes, phosRes) = expected
            for (variant in listOf(null, "default")) {
                val token = StudioToken(id = id, iconVariant = variant)
                assertEquals("$id (variant=$variant) M3", m3Res, StudioIconVariants.resolveDrawable(token, StudioIconSet.FREEDOM, m3Res))
                assertEquals("$id (variant=$variant) Sharp", sharpRes, StudioIconVariants.resolveDrawable(token, StudioIconSet.MORPHE, m3Res))
                assertEquals("$id (variant=$variant) Phosphor", phosRes, StudioIconVariants.resolveDrawable(token, StudioIconSet.PHOSPHOR, m3Res))
            }
        }
    }

    @Test
    fun `phosphor master respects per-token iconWeight when following master`() {
        val token = StudioToken(id = "back", iconVariant = null, iconWeight = "bold")
        assertEquals(
            R.drawable.ic_phosphor_arrow_left_bold,
            StudioIconVariants.resolveDrawable(token, StudioIconSet.PHOSPHOR, R.drawable.ic_m3_back)
        )
    }

    @Test
    fun `explicit per-token iconVariant still overrides Master Icon Style`() {
        val token = StudioToken(id = "back", iconVariant = "m3_back")
        assertEquals(
            R.drawable.ic_m3_back,
            StudioIconVariants.resolveDrawable(token, StudioIconSet.PHOSPHOR, R.drawable.ic_m3_back)
        )
    }

    @Test
    fun `unmapped token id falls back to caller defaultRes instead of gear icon`() {
        val token = StudioToken(id = "unmapped_future_token", iconVariant = null)
        assertEquals(
            R.drawable.ic_m3_star,
            StudioIconVariants.resolveDrawable(token, StudioIconSet.PHOSPHOR, R.drawable.ic_m3_star)
        )
        assertEquals(
            R.drawable.ic_m3_star,
            StudioIconVariants.resolveDrawable(token, StudioIconSet.MORPHE, R.drawable.ic_m3_star)
        )
    }

    @Test
    fun `super_button follows Master Icon Style when Auto or default, and honors exclusive glyphs`() {
        for (variant in listOf(null, "default")) {
            val autoToken = StudioToken(id = "super_button", iconVariant = variant)
            assertEquals(R.drawable.ic_m3_aspect_ratio, StudioIconVariants.resolveDrawable(autoToken, StudioIconSet.FREEDOM))
            assertEquals(R.drawable.ic_sharp_aspect_ratio, StudioIconVariants.resolveDrawable(autoToken, StudioIconSet.MORPHE))
            assertEquals(R.drawable.ic_phosphor_crosshair_regular, StudioIconVariants.resolveDrawable(autoToken, StudioIconSet.PHOSPHOR))
        }

        val targetToken = StudioToken(id = "super_button", iconVariant = "target", iconWeight = "bold")
        assertEquals(R.drawable.ic_phosphor_target_bold, StudioIconVariants.resolveDrawable(targetToken, StudioIconSet.FREEDOM))
        assertEquals(R.drawable.ic_phosphor_target_bold, StudioIconVariants.resolveDrawable(targetToken, StudioIconSet.MORPHE))

        val customRegistryToken = StudioToken(id = "super_button", iconVariant = "ph_sparkle", iconWeight = "fill")
        assertEquals(R.drawable.ic_phosphor_sparkle_fill, StudioIconVariants.resolveDrawable(customRegistryToken, StudioIconSet.FREEDOM))
    }

    @Test
    fun `resolveStateDrawable preserves custom glyph overrides while morphing canonical ones`() {
        // Custom glyph override on bookmark (e.g. m3_star) is preserved when saved
        val starBookmark = StudioToken(id = "bookmark", iconVariant = "m3_star")
        assertEquals(R.drawable.ic_m3_star, StudioIconVariants.resolveStateDrawable(starBookmark, StudioIconSet.PHOSPHOR, isBookmarkSaved = true))

        // Custom Phosphor glyph override on subtitles (e.g. ph_list_dashes) morphs to fill when active
        val linesSubtitles = StudioToken(id = "subtitles", iconVariant = "ph_list_dashes")
        assertEquals(R.drawable.ic_phosphor_list_dashes_regular, StudioIconVariants.resolveStateDrawable(linesSubtitles, StudioIconSet.FREEDOM, isSubtitleActive = false))
        assertEquals(R.drawable.ic_phosphor_list_dashes_fill, StudioIconVariants.resolveStateDrawable(linesSubtitles, StudioIconSet.FREEDOM, isSubtitleActive = true))

        // Canonical Follow Master on lock still morphs between open/closed in Phosphor without gear fallback
        val defaultLock = StudioToken(id = "lock", iconVariant = null)
        assertEquals(R.drawable.ic_phosphor_lock_simple_open_regular, StudioIconVariants.resolveStateDrawable(defaultLock, StudioIconSet.PHOSPHOR, isLocked = false))
        assertEquals(R.drawable.ic_phosphor_lock_simple_regular, StudioIconVariants.resolveStateDrawable(defaultLock, StudioIconSet.PHOSPHOR, isLocked = true))
    }

    @Test
    fun `all 6 Master Icon Sets resolve native glyphs and style-matched fallbacks`() {
        // Morphe / Original YT: native vectors + Cinema Sharp fallback
        assertEquals(R.drawable.yt_ic_play, StudioIconVariants.resolveDrawable(StudioToken("play_pause"), StudioIconSet.MORPHE_YT))
        assertEquals(R.drawable.yt_ic_closed_caption, StudioIconVariants.resolveDrawable(StudioToken("subtitles"), StudioIconSet.MORPHE_YT))
        assertEquals(R.drawable.morphe_sb_backward, StudioIconVariants.resolveDrawable(StudioToken("seek_back_10"), StudioIconSet.MORPHE_YT))
        assertEquals(R.drawable.ic_sharp_lock, StudioIconVariants.resolveDrawable(StudioToken("lock"), StudioIconSet.MORPHE_YT))

        // Classic / MX Style: native vectors + M3 fallback
        assertEquals(R.drawable.ic_play, StudioIconVariants.resolveDrawable(StudioToken("play_pause"), StudioIconSet.CLASSIC_MX))
        assertEquals(R.drawable.ic_lock, StudioIconVariants.resolveDrawable(StudioToken("lock"), StudioIconSet.CLASSIC_MX))
        assertEquals(R.drawable.ic_subtitle_track, StudioIconVariants.resolveDrawable(StudioToken("subtitles"), StudioIconSet.CLASSIC_MX))
        assertEquals(R.drawable.ic_m3_cast, StudioIconVariants.resolveDrawable(StudioToken("cast"), StudioIconSet.CLASSIC_MX))

        // Freedom Canvas & Symbols: bespoke Freedom vectors + Material Symbols + M3 fallback
        assertEquals(R.drawable.ic_freedom_cast_tv, StudioIconVariants.resolveDrawable(StudioToken("cast"), StudioIconSet.FREEDOM_CANVAS))
        assertEquals(R.drawable.ic_freedom_audio_wave, StudioIconVariants.resolveDrawable(StudioToken("audio_track"), StudioIconSet.FREEDOM_CANVAS))
        assertEquals(R.drawable.ic_ms_lock, StudioIconVariants.resolveDrawable(StudioToken("lock"), StudioIconSet.FREEDOM_CANVAS))
        assertEquals(R.drawable.ic_freedom_super_reticle, StudioIconVariants.resolveDrawable(StudioToken("super_button"), StudioIconSet.FREEDOM_CANVAS))
        assertEquals(R.drawable.ic_m3_back, StudioIconVariants.resolveDrawable(StudioToken("back"), StudioIconSet.FREEDOM_CANVAS))
    }

    @Test
    fun `stateful auto-pairing works across Morphe YT, Classic MX, M3, and Cinema Sharp`() {
        val ytPlay = StudioToken(id = "play_pause", iconVariant = "yt_play")
        assertEquals(R.drawable.yt_ic_play, StudioIconVariants.resolveStateDrawable(ytPlay, StudioIconSet.MATERIAL_3, isPlaying = false))
        assertEquals(R.drawable.yt_ic_pause, StudioIconVariants.resolveStateDrawable(ytPlay, StudioIconSet.MATERIAL_3, isPlaying = true))

        val classicPlay = StudioToken(id = "play_pause", iconVariant = "classic_play")
        assertEquals(R.drawable.ic_play, StudioIconVariants.resolveStateDrawable(classicPlay, StudioIconSet.PHOSPHOR, isPlaying = false))
        assertEquals(R.drawable.ic_pause, StudioIconVariants.resolveStateDrawable(classicPlay, StudioIconSet.PHOSPHOR, isPlaying = true))

        val classicLock = StudioToken(id = "lock", iconVariant = "classic_lock")
        assertEquals(R.drawable.ic_lock_open, StudioIconVariants.resolveStateDrawable(classicLock, StudioIconSet.MATERIAL_3, isLocked = false))
        assertEquals(R.drawable.ic_lock, StudioIconVariants.resolveStateDrawable(classicLock, StudioIconSet.MATERIAL_3, isLocked = true))

        val classicLoop = StudioToken(id = "loop", iconVariant = "classic_loop_off")
        assertEquals(R.drawable.ic_loop_off, StudioIconVariants.resolveStateDrawable(classicLoop, StudioIconSet.MATERIAL_3, loopState = "off"))
        assertEquals(R.drawable.ic_loop_all, StudioIconVariants.resolveStateDrawable(classicLoop, StudioIconSet.MATERIAL_3, loopState = "all"))
        assertEquals(R.drawable.ic_loop_one, StudioIconVariants.resolveStateDrawable(classicLoop, StudioIconSet.MATERIAL_3, loopState = "one"))
    }

    @Test
    fun `blank preset defaults to Material 3 and legacy keys migrate cleanly`() {
        val blank = StudioTemplates.cloneBlank()
        assertEquals(StudioIconSet.MATERIAL_3, blank.iconSet)
        assertEquals("Material 3", StudioIconSet.displayName(blank.iconSet))

        assertEquals(StudioIconSet.MATERIAL_3, StudioIconSet.normalize(StudioIconSet.FREEDOM))
        assertEquals(StudioIconSet.YOUTUBE_CINEMA, StudioIconSet.normalize(StudioIconSet.MORPHE))

        val legacyBack = StudioToken(id = "back", iconVariant = "chevron")
        assertEquals(R.drawable.ic_m3_chevron_left, StudioIconVariants.resolveDrawable(legacyBack, StudioIconSet.MATERIAL_3))

        val legacySub = StudioToken(id = "subtitles", iconVariant = "script")
        assertEquals(R.drawable.ic_subtitle_track, StudioIconVariants.resolveDrawable(legacySub, StudioIconSet.MATERIAL_3))
    }

    @Test
    fun `registry exposes all 7 packs with unique IDs and valid drawables`() {
        val ids = StudioIconRegistry.allIcons.map { it.id }
        assertEquals("Duplicate icon IDs found in StudioIconRegistry", ids.size, ids.toSet().size)
        StudioIconRegistry.allIcons.forEach { entry ->
            assertNotEquals("Zero drawable on ${entry.id}", 0, entry.baseDrawableRes)
        }
        val allPacks = StudioIconRegistry.packs.map { it.first }.filter { it != StudioIconRegistry.PACK_ALL }
        allPacks.forEach { pack ->
            val items = StudioIconRegistry.filterIcons(packFilter = pack, categoryFilter = StudioIconRegistry.CAT_ALL, query = "")
            assertTrue("Pack $pack should have icons", items.isNotEmpty())
        }
    }

    @Test
    fun `dropdown and quick bubble inner tools store independent custom tokens and survive JSON round-trip`() {
        val customSub = StudioToken(
            id = "subtitles",
            baseId = "subtitles",
            iconVariant = "yt_closed_caption",
            tapActionId = "cycle"
        )
        val customLock = StudioToken(
            id = "lock",
            baseId = "lock",
            iconVariant = "classic_lock"
        )
        val chevron = StudioToken(id = "dropdown_chevron", baseId = "dropdown_chevron")
            .withDropdownIslands(
                left = listOf(customLock),
                center = listOf(StudioToken("speed", baseId = "speed")),
                right = listOf(customSub)
            )
        val quick = StudioToken(
            id = "quick_actions",
            baseId = "quick_actions",
            companionIconVariant = "yt_chevron_right"
        ).withQuickBubbleTokens(listOf(customLock, customSub))

        val config = StudioLayoutConfig(
            iconSet = StudioIconSet.PHOSPHOR,
            sections = listOf(
                StudioSection(
                    id = StudioZoneId.TOP_HEADER,
                    title = "Top Header",
                    tokens = listOf(chevron, quick)
                )
            )
        )

        val rawJson = StudioPresetHelper.exportToJson(NamedStudioPreset(name = "Icon Test", config = config))
        val decoded = StudioPresetHelper.importFromJson(rawJson)!!.config

        val decodedChevron = decoded.sections.first().tokens[0]
        val (l, _, r) = decodedChevron.resolveDropdownIslandTokenModels()
        assertEquals("classic_lock", l.first().iconVariant)
        assertEquals("yt_closed_caption", r.first().iconVariant)
        assertEquals("cycle", r.first().tapActionId)

        val decodedQuick = decoded.sections.first().tokens[1]
        assertEquals("yt_chevron_right", decodedQuick.resolveCompanionArrowToken().iconVariant)
        assertEquals("classic_lock", decodedQuick.resolveQuickBubbleTokens()[0].iconVariant)
        assertTrue(decoded.hasAnyCustomIconOverrides())

        val reset = decoded.resetAllCustomIconsToMaster()
        assertFalse(reset.hasAnyCustomIconOverrides())
        assertEquals(null, reset.sections.first().tokens[0].resolveDropdownIslandTokenModels().first.first().iconVariant)
        assertEquals(null, reset.sections.first().tokens[1].resolveCompanionArrowToken().iconVariant)
    }
}

