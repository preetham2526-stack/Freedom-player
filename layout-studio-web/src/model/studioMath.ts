import type {
  StudioLayoutConfig,
  StudioPillSpec,
  StudioScrim,
  StudioToken,
} from './studioTypes';
import {
  KNOWN_STUDIO_TOKEN_IDS,
  StudioBarrierMode,
  StudioPillContainerMode,
  StudioPillTheme,
  StudioSliderIconPlacement,
  StudioSpacerMode,
  StudioTokenSize,
  StudioTokenType,
} from './studioConstants';
import { createDefaultPillSpec } from './studioDefaults';

export function getCanonicalId(token: StudioToken): string {
  if (token.baseId && token.baseId.trim().length > 0) return token.baseId;
  if (KNOWN_STUDIO_TOKEN_IDS.has(token.id)) return token.id;
  let best: string | null = null;
  for (const known of KNOWN_STUDIO_TOKEN_IDS) {
    if (token.id.startsWith(`${known}_`)) {
      if (!best || known.length > best.length) {
        best = known;
      }
    }
  }
  return best ?? token.id.split('_')[0];
}

export function isPillVisible(token: StudioToken): boolean {
  const cid = getCanonicalId(token);
  if (token.pillContainerMode === StudioPillContainerMode.FRAMELESS) return false;
  if (token.pillContainerMode === StudioPillContainerMode.CUSTOM) return true;
  return cid === 'seek_bar' ? false : token.hasPill;
}

export function effectiveIconSizeDp(token: StudioToken, isHero = false): number {
  if (token.sizeDp != null) return token.sizeDp;
  if (isHero) {
    switch (token.size) {
      case StudioTokenSize.S: return 24;
      case StudioTokenSize.L: return 44;
      case StudioTokenSize.XL: return 54;
      default: return 34;
    }
  }
  switch (token.size) {
    case StudioTokenSize.S: return 18;
    case StudioTokenSize.L: return 28;
    case StudioTokenSize.XL: return 36;
    default: return 22;
  }
}

export function effectiveTokenBoxDp(token: StudioToken): number {
  if (token.sizeDp != null) return Math.max(24, token.sizeDp + 14);
  switch (token.size) {
    case StudioTokenSize.S: return 32;
    case StudioTokenSize.L: return 48;
    case StudioTokenSize.XL: return 64;
    default: return 40;
  }
}

export function resolveStopperOffsetDp(
  token: StudioToken,
  totalWidthDp: number,
  fullWidthDp: number | null = null
): number {
  const clampedW = Math.max(0, totalWidthDp);
  const pct = token.barrierPercent ?? (token.barrierMode === StudioBarrierMode.PERCENT ? token.barrierValue : null);
  if (pct != null) {
    return Math.min(clampedW, Math.max(0, clampedW * (pct / 100)));
  }
  switch (token.barrierMode) {
    case StudioBarrierMode.DP_LEFT:
    case StudioBarrierMode.DP_TOP: {
      if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0) {
        const scale = clampedW / fullWidthDp;
        return Math.min(clampedW, Math.max(0, token.barrierValue * scale));
      }
      return Math.min(clampedW, Math.max(0, token.barrierValue));
    }
    case StudioBarrierMode.DP_RIGHT:
    case StudioBarrierMode.DP_BOTTOM: {
      if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0) {
        const scale = clampedW / fullWidthDp;
        return Math.min(clampedW, Math.max(0, clampedW - token.barrierValue * scale));
      }
      return Math.min(clampedW, Math.max(0, clampedW - token.barrierValue));
    }
    default: {
      const baseVal = token.stopperOffsetDp ?? token.barrierValue;
      if (fullWidthDp != null && fullWidthDp > clampedW && clampedW > 0) {
        const scale = clampedW / fullWidthDp;
        return Math.min(clampedW, Math.max(0, baseVal * scale));
      }
      return Math.min(clampedW, Math.max(0, baseVal));
    }
  }
}

export function resolveSpacerWidthDp(token: StudioToken, totalWidthDp: number): number {
  if (!Number.isFinite(totalWidthDp) || totalWidthDp <= 0) {
    return Math.min(1000, Math.max(2, token.spacerDp));
  }
  const clampedW = Math.max(0, totalWidthDp);
  const pct =
    token.spacerPercent ??
    (token.spacerWidthMode === 'percent' || token.spacerWidthMode === StudioBarrierMode.PERCENT
      ? token.spacerDp
      : null);
  if (pct != null) {
    const calculated = clampedW * (pct / 100);
    const maxCeiling = Math.max(2, clampedW);
    return Math.min(maxCeiling, Math.max(2, calculated));
  }
  return Math.min(1000, Math.max(2, token.spacerDp));
}

export function estimateTokenSpanDp(token: StudioToken, isVertical = false): number {
  const cid = getCanonicalId(token);
  switch (token.type) {
    case StudioTokenType.SEPARATOR:
      return isVertical ? 2 : token.separatorWidthDp;
    case StudioTokenType.SPACER:
      return token.spacerMode === StudioSpacerMode.ELASTIC ? token.minElasticWidthDp : token.spacerDp;
    case StudioTokenType.FURNITURE:
      if (cid === 'seek_bar') return 60;
      if (cid === 'custom_slider') {
        const sliderAxis =
          token.sliderLengthMode === 'flex'
            ? 48
            : isVertical
            ? token.sliderOrientation === 'vertical'
              ? Math.min(1000, Math.max(2, token.sliderLengthDp))
              : Math.min(8, Math.max(2, token.sliderThicknessDp)) + 16
            : token.sliderOrientation === 'vertical'
            ? 36
            : Math.min(1000, Math.max(2, token.sliderLengthDp));
        const iconExtra =
          token.sliderIconPlacement !== StudioSliderIconPlacement.NONE &&
          ((isVertical && token.sliderOrientation === 'vertical') ||
            (!isVertical && token.sliderOrientation === 'horizontal'))
            ? 28
            : 0;
        return sliderAxis + iconExtra;
      }
      if (cid === 'video_title') return 80;
      return 48;
    default:
      return effectiveTokenBoxDp(token);
  }
}

export function calculateCompartmentMinSpanDp(
  tokens: StudioToken[],
  itemSpacingDp = 8,
  isVertical = false
): number {
  const active = tokens.filter(
    (t) => t.type !== StudioTokenType.STOPPER && t.type !== StudioTokenType.RIGID_STOPPER
  );
  if (active.length === 0) return 0;
  let total = 0;
  let gaps = 0;
  active.forEach((token, idx) => {
    total += estimateTokenSpanDp(token, isVertical);
    if (idx < active.length - 1) {
      const next = active[idx + 1];
      if (
        token.type !== StudioTokenType.SPACER &&
        token.type !== StudioTokenType.SEPARATOR &&
        next.type !== StudioTokenType.SPACER &&
        next.type !== StudioTokenType.SEPARATOR
      ) {
        gaps++;
      }
    }
  });
  return total + gaps * itemSpacingDp;
}

/**
 * Cascade-clamps stopper offsets (in dp) against physical minimum compartment spans
 * to guarantee no compartment is ever crushed below its required minimum size.
 */
export function clampStopperOffsetsDp(
  stoppers: StudioToken[],
  sectionTokens: StudioToken[],
  totalSpanDp: number,
  fullSpanDp: number | null = null,
  itemSpacingDp = 8,
  isVertical = false
): number[] {
  if (stoppers.length === 0) return [];
  const clampedTotal = Math.max(0, totalSpanDp);
  const stopperIndices = stoppers.map((s) => sectionTokens.indexOf(s));
  const rawOffsets = stoppers.map((s) => resolveStopperOffsetDp(s, clampedTotal, fullSpanDp));

  const compartmentTokensList: StudioToken[][] = [];
  compartmentTokensList.push(sectionTokens.slice(0, stopperIndices[0]));
  for (let i = 0; i < stoppers.length - 1; i++) {
    compartmentTokensList.push(sectionTokens.slice(stopperIndices[i] + 1, stopperIndices[i + 1]));
  }
  compartmentTokensList.push(sectionTokens.slice(stopperIndices[stoppers.length - 1] + 1));

  const minSpans = compartmentTokensList.map((tokens) =>
    calculateCompartmentMinSpanDp(tokens, itemSpacingDp, isVertical)
  );

  // 1. Forward pass: ensure left/top compartments get minSpans[i]
  const clampedOffsets = [...rawOffsets];
  let runningLeft = 0;
  for (let i = 0; i < clampedOffsets.length; i++) {
    runningLeft += minSpans[i];
    if (clampedOffsets[i] < runningLeft) {
      clampedOffsets[i] = runningLeft;
    }
  }

  // 2. Backward pass: ensure right/bottom compartments get minSpans[i + 1]
  let runningRight = clampedTotal;
  for (let i = clampedOffsets.length - 1; i >= 0; i--) {
    runningRight -= minSpans[i + 1];
    if (clampedOffsets[i] > runningRight) {
      clampedOffsets[i] = Math.max(0, runningRight);
    }
  }

  return clampedOffsets;
}

export function resolveScrimHeightDp(scrim: StudioScrim, screenHeightDp = 390): number {
  const safeH = Math.max(240, screenHeightDp);
  if (scrim.heightPercent != null) {
    return Math.min(safeH * 0.85, Math.max(20, safeH * (scrim.heightPercent / 100)));
  }
  return Math.min(safeH * 0.85, Math.max(20, scrim.heightDp));
}

export function resolveDropdownIslands(token: StudioToken): [string[], string[], string[]] {
  if (
    token.dropdownLeftTokenIds.length > 0 ||
    token.dropdownCenterTokenIds.length > 0 ||
    token.dropdownRightTokenIds.length > 0
  ) {
    return [token.dropdownLeftTokenIds, token.dropdownCenterTokenIds, token.dropdownRightTokenIds];
  }
  if (token.nestedTokenIds.length > 0) {
    const leftSet = new Set(['rotate', 'lock', 'aspect_ratio', 'video_rotation_flip', 'screenshot']);
    const centerSet = new Set(['speed', 'loop', 'shuffle', 'mute', 'equalizer', 'pip', 'background_play']);
    const rightSet = new Set(['cast', 'subtitles', 'hw_decoder', 'bookmark', 'chapters', 'media_info', 'share']);
    return [
      token.nestedTokenIds.filter((id) => leftSet.has(id)),
      token.nestedTokenIds.filter((id) => centerSet.has(id)),
      token.nestedTokenIds.filter((id) => rightSet.has(id)),
    ];
  }
  return [[], [], []];
}

export function resolveMasterPillSpec(config: StudioLayoutConfig): StudioPillSpec {
  if (config.masterPillSpec) return config.masterPillSpec;
  switch (config.pillTheme) {
    case StudioPillTheme.FROSTED_WHITE:
      return createDefaultPillSpec({
        recipe: 'frosted_white',
        fillColorHex: '#FFFFFF',
        bgTopAlpha: 0.14,
        bgBottomAlpha: 0.1,
        borderTopAlpha: 0.25,
        borderBottomAlpha: 0.12,
      });
    case StudioPillTheme.HIGH_CONTRAST:
      return createDefaultPillSpec({
        recipe: 'high_contrast',
        fillColorHex: '#000000',
        bgTopAlpha: 0.75,
        bgBottomAlpha: 0.75,
        isFrostedGlass: false,
      });
    case StudioPillTheme.PITCH_BLACK_OLED:
      return createDefaultPillSpec({
        recipe: 'pitch_black_oled',
        fillColorHex: '#000000',
        bgTopAlpha: 0.96,
        bgBottomAlpha: 0.96,
        isFrostedGlass: false,
      });
    case StudioPillTheme.HAIRLINE_WIREFRAME:
      return createDefaultPillSpec({
        recipe: 'hairline_wireframe',
        fillColorHex: '#000000',
        bgTopAlpha: 0,
        bgBottomAlpha: 0,
        borderWidthDp: 1,
        borderTopAlpha: 0.55,
        borderBottomAlpha: 0.35,
        isFrostedGlass: false,
      });
    case StudioPillTheme.CUSTOM:
      return createDefaultPillSpec({
        recipe: 'custom',
        fillColorHex: config.customPillColorHex || '#000000',
        bgTopAlpha: config.customPillOpacity ?? 0.45,
        bgBottomAlpha: config.customPillOpacity ?? 0.45,
      });
    default:
      return createDefaultPillSpec({
        recipe: config.pillTheme || 'smoked_obsidian',
        fillColorHex: '#000000',
        bgTopAlpha: 0.45,
        bgBottomAlpha: 0.45,
      });
  }
}

/**
 * Parses #RRGGBB or #AARRGGBB Android hex into CSS rgba(r, g, b, a).
 * Optional alphaMultiplier scales the parsed alpha (or applies if 6-digit hex).
 */
export function androidHexToCssRgba(hex: string | null | undefined, alphaMultiplier = 1): string {
  if (!hex || typeof hex !== 'string') return `rgba(0, 0, 0, ${alphaMultiplier})`;
  const clean = hex.trim().replace(/^#/, '');
  if (clean.length === 8) {
    const a = (parseInt(clean.slice(0, 2), 16) / 255) * alphaMultiplier;
    const r = parseInt(clean.slice(2, 4), 16);
    const g = parseInt(clean.slice(4, 6), 16);
    const b = parseInt(clean.slice(6, 8), 16);
    if ([a, r, g, b].some(Number.isNaN)) return `rgba(0,0,0,${alphaMultiplier})`;
    return `rgba(${r}, ${g}, ${b}, ${a.toFixed(3)})`;
  }
  if (clean.length === 6) {
    const r = parseInt(clean.slice(0, 2), 16);
    const g = parseInt(clean.slice(2, 4), 16);
    const b = parseInt(clean.slice(4, 6), 16);
    if ([r, g, b].some(Number.isNaN)) return `rgba(0,0,0,${alphaMultiplier})`;
    return `rgba(${r}, ${g}, ${b}, ${alphaMultiplier.toFixed(3)})`;
  }
  return `rgba(0, 0, 0, ${alphaMultiplier})`;
}

/**
 * Extracts #RRGGBB for HTML <input type="color"> from #AARRGGBB or #RRGGBB.
 */
export function toHtmlColorInput(hex: string | null | undefined, fallback = '#000000'): string {
  if (!hex) return fallback;
  const clean = hex.trim().replace(/^#/, '');
  if (clean.length === 8) return `#${clean.slice(2, 8)}`;
  if (clean.length === 6) return `#${clean}`;
  return fallback;
}
