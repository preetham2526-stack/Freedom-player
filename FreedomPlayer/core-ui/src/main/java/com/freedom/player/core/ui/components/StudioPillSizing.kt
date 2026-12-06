package com.freedom.player.core.ui.components

import com.freedom.player.core.data.StudioPillContainerMode
import com.freedom.player.core.data.StudioToken
import com.freedom.player.core.ui.settings.StudioIconVariants

/**
 * Single Source of Truth for Pill Container Geometry & Nova-style Icon Normalization.
 *
 * Architecture (Container-First):
 * 1. Outer pill container size (`discDp` / `buttonSizeDp`) is locked by `PillSpec.heightDp`
 *    and the token's size tier (`S/M/L/XL` or custom `sizeDp`), never by `opticalScale`
 *    or `iconScalePercent`.
 * 2. When a pill is visible (`hasPill == true`), the icon normalizes *inside* the locked
 *    container's safe inner bounds, respecting `discMarginDp`, `PillShape` corner clearance,
 *    and `StudioIconVariants.getOpticalMassScale(token)`, clamped so it never overflows.
 * 3. When frameless (`hasPill == false`), no container margin or shape squeeze is applied;
 *    the icon scales purely by `effectiveIconSizeDp * scaleFactor * opticalScale` inside a
 *    locked outer layout box.
 */
object StudioPillSizing {
    const val STANDARD_M_ICON_DP = 22f
    const val DEFAULT_PILL_HEIGHT_DP = 36f

    data class ActionDiscMetrics(
        val buttonBoxDp: Float,
        val discDp: Float,
        val iconDp: Float,
        val resolvedShape: PillShape,
        val resolvedCornerRadiusDp: Float
    )

    /**
     * Resolves whether a token's pill container should be drawn, combining the global
     * master toggle (`isMasterGlass`, i.e., `headerButtonStyle == "glass"`) with
     * per-token `pillContainerMode` (`INHERIT`, `FRAMELESS`, `CUSTOM`).
     */
    fun isTokenPillVisible(token: StudioToken, isMasterGlass: Boolean): Boolean {
        return when (token.pillContainerMode) {
            StudioPillContainerMode.FRAMELESS -> false
            StudioPillContainerMode.CUSTOM -> true
            else -> if (token.canonicalId == "seek_bar") false else (isMasterGlass && token.hasPill)
        }
    }

    /**
     * Resolves locked container & normalized icon metrics for action discs.
     */
    fun resolveActionDiscMetrics(
        token: StudioToken,
        baseSpec: PillSpec,
        hasPill: Boolean,
        isHero: Boolean = false,
        scaleFactor: Float = 1.0f
    ): ActionDiscMetrics {
        val baseIconDp = token.effectiveIconSizeDp(isHero)
        val opticalScale = StudioIconVariants.getOpticalMassScale(token)
        val resolvedShape = when (baseSpec.shape) {
            PillShape.SQUIRCLE -> PillShape.SQUIRCLE
            PillShape.ROUNDED_RECT -> PillShape.ROUNDED_RECT
            else -> PillShape.CIRCLE
        }

        if (!hasPill) {
            val framelessIconDp = (baseIconDp * scaleFactor * opticalScale).coerceAtLeast(10f)
            val framelessBoxDp = ((baseIconDp + if (isHero) 16f else 10f) * scaleFactor).coerceAtLeast(14f)
            return ActionDiscMetrics(
                buttonBoxDp = framelessBoxDp,
                discDp = framelessBoxDp,
                iconDp = framelessIconDp,
                resolvedShape = PillShape.CIRCLE,
                resolvedCornerRadiusDp = framelessBoxDp / 2f
            )
        }

        val tierRatio = (baseIconDp / STANDARD_M_ICON_DP).coerceAtLeast(0.5f)
        val masterHeightDp = (baseSpec.heightDp ?: DEFAULT_PILL_HEIGHT_DP).coerceIn(20f, 64f)
        val lockedDiscDp = (masterHeightDp * tierRatio * scaleFactor).coerceAtLeast(14f)

        val marginDp = baseSpec.discMarginDp.coerceIn(2f, 16f)
        val shapeInscribedFactor = when (resolvedShape) {
            PillShape.CIRCLE -> 0.90f
            PillShape.SQUIRCLE -> 0.96f
            PillShape.ROUNDED_RECT -> 1.0f
            PillShape.STADIUM -> 0.90f
        }

        val rawInnerDp = (lockedDiscDp - (2f * marginDp * scaleFactor)).coerceAtLeast(8f)
        val shapeSafeInnerDp = (rawInnerDp * shapeInscribedFactor).coerceAtLeast(8f)
        val maxClampedIconDp = (lockedDiscDp - (4f * scaleFactor)).coerceAtLeast(8f)
        val normalizedIconDp = (shapeSafeInnerDp * opticalScale).coerceIn(8f, maxClampedIconDp)

        val resolvedCornerRadiusDp = when (resolvedShape) {
            PillShape.SQUIRCLE -> (lockedDiscDp * 0.35f).coerceAtLeast(3f)
            PillShape.ROUNDED_RECT -> (baseSpec.cornerRadiusDp * scaleFactor).coerceIn(0f, lockedDiscDp / 2f)
            else -> lockedDiscDp / 2f
        }

        val touchBoxDp = ((baseIconDp + if (isHero) 20f else 14f) * scaleFactor)
            .coerceAtLeast(lockedDiscDp)

        return ActionDiscMetrics(
            buttonBoxDp = touchBoxDp,
            discDp = lockedDiscDp,
            iconDp = normalizedIconDp,
            resolvedShape = resolvedShape,
            resolvedCornerRadiusDp = resolvedCornerRadiusDp
        )
    }
}
