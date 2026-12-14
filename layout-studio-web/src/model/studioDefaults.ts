import type {
  NamedStudioPreset,
  StudioLayoutConfig,
  StudioPillSpec,
  StudioScrim,
  StudioSection,
  StudioToken,
} from './studioTypes';
import {
  STUDIO_CATALOG,
  StudioActiveColorMode,
  StudioActiveIndicator,
  StudioAlignment,
  StudioBarrierMode,
  StudioBoundsMode,
  StudioIconSet,
  StudioInactiveIconVariant,
  StudioPillContainerMode,
  StudioPillGlowOverride,
  StudioPillTheme,
  StudioSliderFunction,
  StudioSliderIconPlacement,
  StudioSpacerExpand,
  StudioSpacerMode,
  StudioStepperFunction,
  StudioTextOverflow,
  StudioTokenSize,
  StudioTokenType,
} from './studioConstants';
import youtubePillJson from '../presets/youtube_pill.json';
import youtubeCleanJson from '../presets/youtube_clean.json';
import legacyMxJson from '../presets/legacy_mx_player.json';
import modernMxJson from '../presets/modern_mx_player.json';
import enoJson from '../presets/eno.json';
import applePillJson from '../presets/apple_pill.json';
import reputationJson from '../presets/reputation.json';

export function createDefaultPillSpec(overrides: Partial<StudioPillSpec> = {}): StudioPillSpec {
  return {
    recipe: 'custom',
    shape: 'stadium',
    heightDp: 36,
    widthDp: null,
    widthPercent: null,
    paddingHDp: 12,
    paddingVDp: 6,
    cornerRadiusDp: 18,
    contentSpacingDp: 5,
    discMarginDp: 7,
    shadowElevationDp: 4,
    shadowBlurDp: 10,
    shadowAlpha: 0.35,
    shadowOffsetYDp: 2,
    isFrostedGlass: true,
    blurRadiusDp: 18,
    saturationBoost: 1.35,
    acrylicGrainAlpha: 0,
    fillColorHex: '#1C1C1E',
    bgTopAlpha: 0.5,
    bgBottomAlpha: 0.4,
    contentColorHex: null,
    borderColorHex: '#FFFFFF',
    borderWidthDp: 0.75,
    borderTopAlpha: 0.28,
    borderBottomAlpha: 0.1,
    activeGlowEnabled: true,
    activeColorMode: StudioActiveColorMode.THEME_ACCENT,
    activeColorHex: null,
    activeFillAlpha: 0.35,
    activeBorderAlpha: 0.7,
    activeGlowRadiusDp: 6,
    pressScale: 0.95,
    hapticFeedbackType: 'tick',
    ...overrides,
  };
}

export function createDefaultToken(overrides: Partial<StudioToken> & { id: string }): StudioToken {
  return {
    type: StudioTokenType.ACTION,
    label: '',
    size: StudioTokenSize.M,
    sizeDp: null,
    horizontalOffsetDp: 0,
    fontSizeSp: null,
    fontWeightTier: 'normal',
    maxLines: 1,
    maxTextWidthDp: null,
    maxTextWidthPercent: null,
    spacerMode: StudioSpacerMode.FIXED,
    spacerDp: 16,
    spacerWidthMode: 'dp',
    spacerExpandDirection: StudioSpacerExpand.EXPAND_RIGHT,
    minElasticWidthDp: 2,
    alignment: StudioAlignment.LEFT,
    barrierMode: StudioBarrierMode.DP_LEFT,
    barrierValue: 50,
    barrierPercent: null,
    spacerPercent: null,
    stopperOffsetDp: null,
    isLocked: false,
    hasPill: true,
    isAnchorAuto: true,
    customPillFillHex: null,
    dropdownYOffsetDp: 0,
    dropdownYOffsetPercent: null,
    separatorHeightDp: 24,
    separatorWidthDp: 1.5,
    separatorAlpha: 0.35,
    separatorColorMode: 'white',
    activeIndicatorStyle: StudioActiveIndicator.MORPH_FILL,
    activeIndicatorColor: 'accent',
    activeIndicatorColorHex: null,
    pillGlowOverride: StudioPillGlowOverride.INHERIT,
    pillActiveColorMode: null,
    pillActiveColorHex: null,
    tapActionId: null,
    longPressActionId: null,
    isSimulatingActive: false,
    inactiveIconVariant: StudioInactiveIconVariant.CLEAN,
    baseId: '',
    nestedTokenIds: [],
    dropdownLeftTokenIds: [],
    dropdownCenterTokenIds: [],
    dropdownRightTokenIds: [],
    leadTokenId: null,
    fontColorMode: 'white',
    isMonospace: false,
    iconVariant: null,
    iconWeight: null,
    iconScalePercent: null,
    swipeHorizontalActionId: null,
    swipeUpActionId: null,
    swipeDownActionId: null,
    textOverflowStyle: StudioTextOverflow.ELLIPSIS,
    islandCornerRadiusDp: null,
    islandPaddingHDp: null,
    islandPaddingVDp: null,
    islandSpacingDp: null,
    islandBgAlpha: null,
    islandBorderAlpha: null,
    islandBorderWidthDp: null,
    islandThemeMode: 'inherit',
    islandFrostedGlass: false,
    nestedTokens: [],
    pillContainerMode: StudioPillContainerMode.INHERIT,
    customPillSpec: null,
    companionSizeDp: null,
    companionPillMode: StudioPillContainerMode.INHERIT,
    companionPillSpec: null,
    companionIconVariant: null,
    companionIconWeight: null,
    companionIconScalePercent: null,
    dropdownLeftTokens: [],
    dropdownCenterTokens: [],
    dropdownRightTokens: [],
    sliderFunction: StudioSliderFunction.VOLUME,
    sliderOrientation: 'horizontal',
    sliderLengthMode: 'fixed',
    sliderLengthDp: 120,
    sliderThicknessDp: 4,
    sliderColorHex: null,
    sliderTrackColorHex: null,
    sliderIconPlacement: StudioSliderIconPlacement.START,
    sliderIconMode: 'auto',
    sliderShowValue: false,
    sliderShowTooltip: false,
    sliderIconTapBonus: true,
    stepperFunction: StudioStepperFunction.SEEK,
    stepperOrientation: 'horizontal',
    stepperButtonMode: 'both',
    stepperStepSize: null,
    stepperShowCenterLabel: true,
    stepperCenterTapBonus: true,
    stepperHoldToRepeat: true,
    stepperColorHex: null,
    ...overrides,
  };
}

export function createTokenFromCatalog(catalogId: string): StudioToken {
  const entry = STUDIO_CATALOG.find((c) => c.id === catalogId);
  const uid = `${catalogId}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 6)}`;
  if (!entry) {
    return createDefaultToken({ id: uid, baseId: catalogId, label: catalogId });
  }
  const baseOverrides: Partial<StudioToken> = {
    id: uid,
    baseId: entry.id,
    type: entry.type,
    label: entry.label,
    size: entry.defaultSize ?? StudioTokenSize.M,
    hasPill: entry.hasPill ?? true,
    pillContainerMode: entry.pillContainerMode ?? StudioPillContainerMode.INHERIT,
    spacerMode: entry.spacerMode ?? StudioSpacerMode.FIXED,
    spacerDp: entry.spacerDp ?? 16,
  };
  if (entry.id === 'island_container') {
    baseOverrides.nestedTokenIds = ['subtitles', 'audio_track', 'aspect_ratio'];
    baseOverrides.islandCornerRadiusDp = 20;
    baseOverrides.islandPaddingHDp = 8;
    baseOverrides.islandPaddingVDp = 4;
    baseOverrides.islandSpacingDp = 4;
    baseOverrides.islandBgAlpha = 0.4;
    baseOverrides.islandBorderAlpha = 0.5;
    baseOverrides.islandBorderWidthDp = 1;
  } else if (entry.id === 'dropdown_chevron') {
    baseOverrides.dropdownLeftTokenIds = ['rotate', 'lock', 'aspect_ratio'];
    baseOverrides.dropdownCenterTokenIds = ['speed', 'equalizer', 'pip'];
    baseOverrides.dropdownRightTokenIds = ['subtitles', 'chapters', 'media_info'];
  } else if (entry.id === 'quick_actions') {
    baseOverrides.nestedTokenIds = ['subtitles', 'audio_track', 'speed', 'aspect_ratio'];
    baseOverrides.leadTokenId = 'subtitles';
  }
  return createDefaultToken(baseOverrides as Partial<StudioToken> & { id: string });
}

export function createDefaultSection(overrides: Partial<StudioSection> = {}): StudioSection {
  return {
    id: `custom_${Date.now()}`,
    title: 'New Section',
    orientation: 'horizontal',
    yPercent: 0.5,
    xPercent: 0.5,
    zIndex: 0,
    tokens: [],
    yOffsetDp: 0,
    itemSpacingDp: 8,
    boundsMode: StudioBoundsMode.SAFE_INSETS,
    ...overrides,
  };
}

export function createDefaultScrim(overrides: Partial<StudioScrim> = {}): StudioScrim {
  return {
    id: `scrim_${Date.now()}`,
    name: 'New Scrim',
    yPercent: 0,
    xPercent: 0.5,
    widthPercent: 100,
    heightDp: 88,
    heightPercent: 22,
    colorHex: '#000000',
    opacity: 0.75,
    diffusion: 'feathered',
    blurRadiusDp: 0,
    cornerRadiusDp: 0,
    ...overrides,
  };
}

export function createDefaultLayoutConfig(overrides: Partial<StudioLayoutConfig> = {}): StudioLayoutConfig {
  return {
    iconSet: StudioIconSet.MATERIAL_3,
    headerButtonStyle: 'glass',
    pillTheme: StudioPillTheme.SMOKED_OBSIDIAN,
    customPillColorHex: '#000000',
    customPillOpacity: 0.45,
    masterPillSpec: null,
    progressBarStyle: 'youtube',
    progressBarThickness: 'medium',
    progressBarColorHex: 'default',
    progressBarPinStyle: 'auto',
    progressBarPinSize: 'auto',
    progressBarPinExcitedSize: 'auto',
    progressBarPinColorHex: 'auto',
    progressBarCapsuleHousing: 'frosted_dark',
    sections: [],
    scrims: [],
    enableTextShadow: true,
    enableIconShadow: true,
    ambientGlowEnabled: false,
    ambientGlowMode: 'cool_cinema',
    ambientGlowColorHex: '#4FC3F7',
    ambientGlowIntensity: 0.25,
    ambientGlowSpreadDp: 60,
    ambientGlowTarget: 'sides',
    ambientGlowVisibility: 'always',
    controlsTimeoutSeconds: 3,
    controlsAnimation: 'fade',
    showStatusBarInPlayer: true,
    showNavBarInPlayer: true,
    transparentStatusBarInLandscape: false,
    transparentNavBarInLandscape: false,
    defaultAspectMode: 'FIT',
    enableChaptersInSeekbar: true,
    enableSeekbarThumbnailPreview: true,
    enableSeekbarFilmstripGallery: false,
    filmstripStyle: 'cards',
    scrubbingEngine: 'mpv',
    mpvSeekPrecision: 'fast',
    tapToSeek: true,
    enableFineScrubbing: true,
    swipeOverlayStyle: 'vertical_default',
    swipeOverlayContainerMode: 'default',
    enableSeekSwipe: true,
    enableVolumeSwipe: true,
    customVolumeColorHex: '',
    enableBrightnessSwipe: true,
    customBrightnessColorHex: '',
    enableSpeedSwipe: false,
    doubleTapSeekSeconds: 5,
    doubleTapSeekAnimation: true,
    doubleTapCenterPlayPause: true,
    pressHoldSpeed: 2.0,
    pressHold2x: true,
    hapticFeedback: false,
    hapticSeek: false,
    hapticSeekbar: false,
    hapticVolumeBrightness: false,
    hapticLock: false,
    autoPlayNext: true,
    subtitlesEnabledByDefault: true,
    defaultSubtitleLanguage: 'auto',
    subtitleFontSize: 40,
    subtitleTextColor: '#FFFFFF',
    subtitleBackgroundOpacity: 32,
    subtitleBoxStyle: 'pill',
    subtitlePillRadiusPercent: 20,
    subtitleBold: false,
    subtitleBorderEnabled: true,
    subtitleBorderSize: 3,
    subtitleShadowEnabled: true,
    subtitleAlignment: 'center',
    subtitleScale: 1.0,
    subtitleFitToVideo: true,
    subtitleAssOverride: 'force',
    subtitleEncoding: 'auto',
    subtitlePosition: 100,
    subtitleMarginY: 30,
    liftSubtitlesAboveControls: true,
    subtitleLiftMode: 'auto',
    subtitleManualLiftAmount: 60,
    quickActionsStyle: 'bubbles',
    chaptersPanelLayout: 'squeeze',
    portraitSwipeDownAction: 'collapse_state_1',
    inPillActiveIndicatorMigrated: false,
    topHeader: [],
    toolShelf: [],
    centerStage: [],
    aboveProgress: [],
    progressBar: [],
    bottomTransport: [],
    leftThumb: [],
    rightThumb: [],
    ...overrides,
  };
}

export interface BundledFactoryPreset {
  id: string;
  name: string;
  description: string;
  preset: NamedStudioPreset;
}

export const BUNDLED_FACTORY_PRESETS: BundledFactoryPreset[] = [
  {
    id: 'youtube_pill',
    name: 'Youtube PILL',
    description: 'Modern capsule pills, frameless swipe HUDs, and balanced YouTube-style controls.',
    preset: youtubePillJson as unknown as NamedStudioPreset,
  },
  {
    id: 'youtube_clean',
    name: 'Youtube Clean',
    description: 'Sleek open YouTube layout with signature crimson seekbar and minimal clutter.',
    preset: youtubeCleanJson as unknown as NamedStudioPreset,
  },
  {
    id: 'legacy_mx_player',
    name: 'Legacy MX Player',
    description: 'Classic MX-inspired layout with thick blue seekbar, full system bars, and familiar tools.',
    preset: legacyMxJson as unknown as NamedStudioPreset,
  },
  {
    id: 'modern_mx_player',
    name: 'Modern MX Player',
    description: 'Refreshed frameless MX layout with mpv-android seekbar, full system bars, and sleek controls.',
    preset: modernMxJson as unknown as NamedStudioPreset,
  },
  {
    id: 'eno',
    name: 'Eno',
    description: 'Minimal frosted smoked-obsidian layout with warm seekbar and Morphe vertical HUD.',
    preset: enoJson as unknown as NamedStudioPreset,
  },
  {
    id: 'apple_pill',
    name: 'Apple Pill',
    description: 'Thin frosted Apple-style capsule pills, capsule-groove seekbar, and iOS pill HUD.',
    preset: applePillJson as unknown as NamedStudioPreset,
  },
  {
    id: 'reputation',
    name: 'Reputation',
    description: 'Acrylic smoked capsule pills, capsule-groove seekbar, and iOS pill HUD.',
    preset: reputationJson as unknown as NamedStudioPreset,
  },
  {
    id: 'blank_canvas',
    name: 'Blank Canvas',
    description: 'Completely empty canvas — zero icons or scrims, ready to build or trace from scratch.',
    preset: {
      name: 'Blank Canvas',
      createdAtMs: Date.now(),
      config: createDefaultLayoutConfig({
        sections: [],
        scrims: [],
      }),
    },
  },
];
