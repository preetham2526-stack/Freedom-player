package com.freedom.player.feature.player

import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.data.StudioTokenSize
import com.freedom.player.core.ui.components.PillRecipe
import com.freedom.player.core.ui.components.PillShape
import com.freedom.player.core.ui.components.StudioPillSizing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioPillSizingTest {

    @Test
    fun `action disc outer size is locked regardless of opticalScale or iconScalePercent`() {
        val baseSpec = PillRecipe.legitAppleDefault().copy(
            heightDp = 36f,
            discMarginDp = 7f,
            shape = PillShape.CIRCLE
        )
        val subtitlesToken = StudioToken(id = "subtitles", size = StudioTokenSize.M) // 0.88x optical mass
        val castToken = StudioToken(id = "cast", size = StudioTokenSize.M) // 1.08x optical mass
        val scaledToken = StudioToken(id = "cast", size = StudioTokenSize.M, iconScalePercent = 160f)

        val subtitlesMetrics = StudioPillSizing.resolveActionDiscMetrics(subtitlesToken, baseSpec, hasPill = true)
        val castMetrics = StudioPillSizing.resolveActionDiscMetrics(castToken, baseSpec, hasPill = true)
        val scaledMetrics = StudioPillSizing.resolveActionDiscMetrics(scaledToken, baseSpec, hasPill = true)

        // All M pills share the exact same locked container size
        assertEquals(36f, subtitlesMetrics.discDp, 0.01f)
        assertEquals(36f, castMetrics.discDp, 0.01f)
        assertEquals(36f, scaledMetrics.discDp, 0.01f)

        // Icons normalize inside the locked pill and clamp before overflowing
        assertTrue(subtitlesMetrics.iconDp < castMetrics.iconDp)
        assertTrue(scaledMetrics.iconDp <= 32f) // lockedDiscDp - 4f clamp
    }

    @Test
    fun `pill shape and margin normalize icon inside locked container`() {
        val token = StudioToken(id = "lock", size = StudioTokenSize.M)
        val circleSpec = PillRecipe.legitAppleDefault().copy(heightDp = 40f, discMarginDp = 6f, shape = PillShape.CIRCLE)
        val roundedSpec = circleSpec.copy(shape = PillShape.ROUNDED_RECT)
        val tightMarginSpec = roundedSpec.copy(discMarginDp = 12f)

        val circleMetrics = StudioPillSizing.resolveActionDiscMetrics(token, circleSpec, hasPill = true)
        val roundedMetrics = StudioPillSizing.resolveActionDiscMetrics(token, roundedSpec, hasPill = true)
        val tightMetrics = StudioPillSizing.resolveActionDiscMetrics(token, tightMarginSpec, hasPill = true)

        assertEquals(40f, circleMetrics.discDp, 0.01f)
        assertEquals(40f, roundedMetrics.discDp, 0.01f)
        assertEquals(40f, tightMetrics.discDp, 0.01f)

        // Circle gives slightly more corner clearance than RoundedRect; larger margin shrinks inner icon
        assertTrue(circleMetrics.iconDp < roundedMetrics.iconDp)
        assertTrue(tightMetrics.iconDp < roundedMetrics.iconDp)
    }

    @Test
    fun `option A scales disc proportionally with token size tier`() {
        val baseSpec = PillRecipe.legitAppleDefault().copy(heightDp = 36f)
        val smallMetrics = StudioPillSizing.resolveActionDiscMetrics(
            StudioToken(id = "back", size = StudioTokenSize.S), baseSpec, hasPill = true
        )
        val mediumMetrics = StudioPillSizing.resolveActionDiscMetrics(
            StudioToken(id = "back", size = StudioTokenSize.M), baseSpec, hasPill = true
        )
        val largeMetrics = StudioPillSizing.resolveActionDiscMetrics(
            StudioToken(id = "back", size = StudioTokenSize.L), baseSpec, hasPill = true
        )

        assertTrue(smallMetrics.discDp < mediumMetrics.discDp)
        assertEquals(36f, mediumMetrics.discDp, 0.01f)
        assertTrue(largeMetrics.discDp > mediumMetrics.discDp)
    }

    @Test
    fun `frameless mode bypasses discMarginDp and shape squeeze while locking outer box`() {
        val spec = PillRecipe.legitAppleDefault().copy(heightDp = 36f, discMarginDp = 14f, shape = PillShape.CIRCLE)
        val subtitles = StudioToken(id = "subtitles", size = StudioTokenSize.M)
        val cast = StudioToken(id = "cast", size = StudioTokenSize.M)

        val subMetrics = StudioPillSizing.resolveActionDiscMetrics(subtitles, spec, hasPill = false)
        val castMetrics = StudioPillSizing.resolveActionDiscMetrics(cast, spec, hasPill = false)

        // Outer layout boxes remain locked to the same size
        assertEquals(subMetrics.buttonBoxDp, castMetrics.buttonBoxDp, 0.01f)
        // Icons scale by effectiveIconSizeDp * opticalMass without discMarginDp squeeze
        assertEquals(22f * 0.88f, subMetrics.iconDp, 0.05f)
        assertEquals(22f * 1.08f, castMetrics.iconDp, 0.05f)
    }

    @Test
    fun `master pill toggle controls inherit tokens while respecting custom and frameless overrides`() {
        val inheritToken = StudioToken(id = "back", pillContainerMode = StudioPillContainerMode.INHERIT, hasPill = true)
        val customToken = StudioToken(id = "play_pause", pillContainerMode = StudioPillContainerMode.CUSTOM, hasPill = false)
        val framelessToken = StudioToken(id = "cast", pillContainerMode = StudioPillContainerMode.FRAMELESS, hasPill = true)

        assertTrue(StudioPillSizing.isTokenPillVisible(inheritToken, isMasterGlass = true))
        assertFalse(StudioPillSizing.isTokenPillVisible(inheritToken, isMasterGlass = false))

        assertTrue(StudioPillSizing.isTokenPillVisible(customToken, isMasterGlass = false))
        assertFalse(StudioPillSizing.isTokenPillVisible(framelessToken, isMasterGlass = true))
    }
}
