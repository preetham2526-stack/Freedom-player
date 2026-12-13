export const StudioZoneId = {
  TOP_HEADER: 'top_header',
  TOOL_SHELF: 'tool_shelf',
  CENTER_STAGE: 'center_stage',
  ABOVE_PROGRESS: 'above_progress',
  PROGRESS_BAR: 'progress_bar',
  BOTTOM_TRANSPORT: 'bottom_transport',
  LEFT_THUMB: 'left_thumb',
  RIGHT_THUMB: 'right_thumb',
} as const;

export const StudioSliderFunction = {
  VOLUME: 'volume',
  BRIGHTNESS: 'brightness',
  SPEED: 'speed',
  SEEK: 'seek',
  AUDIO_SYNC: 'audio_sync',
  SUB_SYNC: 'sub_sync',
  VIDEO_ZOOM: 'video_zoom',
} as const;

export const SLIDER_FUNCTION_OPTIONS = [
  { id: StudioSliderFunction.VOLUME, label: 'Volume' },
  { id: StudioSliderFunction.BRIGHTNESS, label: 'Brightness' },
  { id: StudioSliderFunction.SPEED, label: 'Playback Speed' },
  { id: StudioSliderFunction.SEEK, label: 'Seek / Progress' },
  { id: StudioSliderFunction.AUDIO_SYNC, label: 'Audio Sync' },
  { id: StudioSliderFunction.SUB_SYNC, label: 'Subtitle Sync' },
  { id: StudioSliderFunction.VIDEO_ZOOM, label: 'Video Zoom' },
] as const;

export const StudioSliderIconPlacement = {
  NONE: 'none',
  START: 'start',
  END: 'end',
} as const;

export const StudioStepperFunction = {
  SEEK: 'seek',
  SUB_SYNC: 'sub_sync',
  AUDIO_SYNC: 'audio_sync',
  SPEED: 'speed',
  VOLUME: 'volume',
  BRIGHTNESS: 'brightness',
  FRAME_STEP: 'frame_step',
  CHAPTER: 'chapter',
} as const;

export const STEPPER_FUNCTION_OPTIONS = [
  { id: StudioStepperFunction.SEEK, label: 'Seek Nudge', defaultStep: 10 },
  { id: StudioStepperFunction.SUB_SYNC, label: 'Subtitle Sync', defaultStep: 0.1 },
  { id: StudioStepperFunction.AUDIO_SYNC, label: 'Audio Sync', defaultStep: 0.1 },
  { id: StudioStepperFunction.SPEED, label: 'Speed Stepper', defaultStep: 0.1 },
  { id: StudioStepperFunction.VOLUME, label: 'Volume Stepper', defaultStep: 1 },
  { id: StudioStepperFunction.BRIGHTNESS, label: 'Brightness Stepper', defaultStep: 5 },
  { id: StudioStepperFunction.FRAME_STEP, label: 'Frame Step (-1f/+1f)', defaultStep: 1 },
  { id: StudioStepperFunction.CHAPTER, label: 'Chapter Stepper', defaultStep: 1 },
] as const;

export const StudioTokenType = {
  ACTION: 'action',
  FURNITURE: 'furniture',
  SEPARATOR: 'separator',
  SPACER: 'spacer',
  STOPPER: 'stopper',
  RIGID_STOPPER: 'rigid_stopper',
} as const;

export const StudioBarrierMode = {
  PERCENT: 'percent',
  DP_LEFT: 'dp_left',
  DP_RIGHT: 'dp_right',
  DP_TOP: 'dp_top',
  DP_BOTTOM: 'dp_bottom',
} as const;

export const StudioIconSet = {
  MATERIAL_3: 'material3',
  PHOSPHOR: 'phosphor',
  YOUTUBE_CINEMA: 'youtube_cinema',
  MORPHE_YT: 'morphe_yt',
  CLASSIC_MX: 'classic_mx',
  FREEDOM_CANVAS: 'freedom_canvas',
} as const;

export const ICON_SET_OPTIONS = [
  { id: StudioIconSet.MATERIAL_3, label: 'Material 3 (Rounded)' },
  { id: StudioIconSet.PHOSPHOR, label: 'Phosphor Precision (Multi-Weight)' },
  { id: StudioIconSet.YOUTUBE_CINEMA, label: 'YouTube Cinema (Sharp)' },
  { id: StudioIconSet.MORPHE_YT, label: 'Morphe / Original YouTube' },
  { id: StudioIconSet.CLASSIC_MX, label: 'Classic / MX Style' },
  { id: StudioIconSet.FREEDOM_CANVAS, label: 'Freedom Canvas & Symbols' },
] as const;

export const StudioTokenSize = {
  S: 'S',
  M: 'M',
  L: 'L',
  XL: 'XL',
} as const;

export const StudioSpacerMode = {
  FIXED: 'fixed',
  ELASTIC: 'elastic',
} as const;

export const StudioBoundsMode = {
  SAFE_INSETS: 'safe_insets',
  EDGE_TO_EDGE: 'edge_to_edge',
} as const;

export const StudioSpacerExpand = {
  EXPAND_RIGHT: 'expand_right',
  EXPAND_CENTER: 'expand_center',
  EXPAND_LEFT: 'expand_left',
  EXPAND_DOWN: 'expand_down',
  EXPAND_UP: 'expand_up',
} as const;

export const StudioAlignment = {
  LEFT: 'left',
  CENTER: 'center',
  RIGHT: 'right',
} as const;

export const StudioTextOverflow = {
  ELLIPSIS: 'ellipsis',
  FADE: 'fade',
  MARQUEE: 'marquee',
  CLIP: 'clip',
} as const;

export const StudioPillTheme = {
  SMOKED_OBSIDIAN: 'smoked_obsidian',
  FROSTED_WHITE: 'frosted_white',
  HIGH_CONTRAST: 'high_contrast',
  PITCH_BLACK_OLED: 'pitch_black_oled',
  MIDNIGHT_SLATE: 'midnight_slate',
  HAIRLINE_WIREFRAME: 'hairline_wireframe',
  CUSTOM: 'custom',
  LEGIT_APPLE_DEFAULT: 'legit_apple_default',
  LEGIT_APPLE_DARK: 'legit_apple_dark',
  LEGIT_APPLE_LIGHT: 'legit_apple_light',
  LEGIT_APPLE_THICK: 'legit_apple_thick',
  LEGIT_APPLE_THIN: 'legit_apple_thin',
  LEGIT_APPLE_LIQUID: 'legit_apple_liquid',
  LEGIT_ANDROID_SCRIM: 'legit_android_scrim',
  LEGIT_ANDROID_OUTLINE: 'legit_android_outline',
  LEGIT_ANDROID_SOFT_SCRIM: 'legit_android_soft_scrim',
  LEGIT_ANDROID_FROST_DARK: 'legit_android_frost_dark',
  LEGIT_ANDROID_FROST_LIGHT: 'legit_android_frost_light',
  LEGIT_ANDROID_ONEUI: 'legit_android_oneui',
  LEGIT_ANDROID_M3_TONAL: 'legit_android_m3_tonal',
  LEGIT_ANDROID_M3_EFAB: 'legit_android_m3_efab',
  LEGIT_ANDROID_M3_TOOLBAR: 'legit_android_m3_toolbar',
} as const;

export const PILL_THEME_OPTIONS = [
  { id: StudioPillTheme.SMOKED_OBSIDIAN, label: 'Smoked Obsidian' },
  { id: StudioPillTheme.FROSTED_WHITE, label: 'Frosted White' },
  { id: StudioPillTheme.HIGH_CONTRAST, label: 'High Contrast OLED' },
  { id: StudioPillTheme.PITCH_BLACK_OLED, label: 'Pitch Black OLED' },
  { id: StudioPillTheme.MIDNIGHT_SLATE, label: 'Midnight Slate' },
  { id: StudioPillTheme.HAIRLINE_WIREFRAME, label: 'Hairline Wireframe' },
  { id: StudioPillTheme.CUSTOM, label: 'Custom Color & Opacity' },
  { id: StudioPillTheme.LEGIT_APPLE_DEFAULT, label: 'Apple Glass (Default)' },
  { id: StudioPillTheme.LEGIT_APPLE_DARK, label: 'Apple Glass (Dark)' },
  { id: StudioPillTheme.LEGIT_APPLE_LIGHT, label: 'Apple Glass (Light)' },
  { id: StudioPillTheme.LEGIT_APPLE_THICK, label: 'Apple Glass (Thick)' },
  { id: StudioPillTheme.LEGIT_APPLE_THIN, label: 'Apple Glass (Thin)' },
  { id: StudioPillTheme.LEGIT_APPLE_LIQUID, label: 'Apple Liquid Glass' },
  { id: StudioPillTheme.LEGIT_ANDROID_SCRIM, label: 'Android Scrim' },
  { id: StudioPillTheme.LEGIT_ANDROID_OUTLINE, label: 'Android Outline' },
  { id: StudioPillTheme.LEGIT_ANDROID_SOFT_SCRIM, label: 'Android Soft Scrim' },
  { id: StudioPillTheme.LEGIT_ANDROID_FROST_DARK, label: 'Android Frost Dark' },
  { id: StudioPillTheme.LEGIT_ANDROID_FROST_LIGHT, label: 'Android Frost Light' },
  { id: StudioPillTheme.LEGIT_ANDROID_ONEUI, label: 'Samsung OneUI' },
  { id: StudioPillTheme.LEGIT_ANDROID_M3_TONAL, label: 'Material 3 Tonal' },
  { id: StudioPillTheme.LEGIT_ANDROID_M3_EFAB, label: 'Material 3 EFAB' },
  { id: StudioPillTheme.LEGIT_ANDROID_M3_TOOLBAR, label: 'Material 3 Toolbar' },
] as const;

export const StudioPillContainerMode = {
  INHERIT: 'inherit',
  FRAMELESS: 'frameless',
  CUSTOM: 'custom',
} as const;

export const StudioActiveIndicator = {
  MORPH_FILL: 'morph_fill',
  ACCENT_RING: 'accent_ring',
  DOT_UNDERLINE: 'dot_underline',
  GLOW_PILL: 'glow_pill',
  NONE: 'none',
} as const;

export const StudioPillGlowOverride = {
  INHERIT: 'inherit',
  ON: 'on',
  OFF: 'off',
} as const;

export const StudioInactiveIconVariant = {
  CLEAN: 'clean',
  MUTED: 'muted',
  OUTLINE: 'outline',
} as const;

export const StudioActiveColorMode = {
  THEME_ACCENT: 'theme_accent',
  WHITE: 'white',
  AMBER: 'amber',
  RED: 'red',
  CUSTOM: 'custom',
} as const;

export const KNOWN_STUDIO_TOKEN_IDS = new Set<string>([
  'back', 'video_title', 'chapter_pill', 'chapters', 'super_button',
  'interface_layout', 'media_info', 'share', 'hw_decoder', 'cast',
  'subtitles', 'bookmark', 'audio_track', 'screenshot', 'equalizer',
  'aspect_ratio', 'lock', 'rotate', 'video_rotation_flip', 'pip',
  'background_play', 'dropdown_chevron', 'quick_actions', 'overflow_menu',
  'seek_bar', 'custom_slider', 'custom_stepper', 'time_elapsed', 'time_duration', 'time_combined',
  'play_pause', 'prev', 'next', 'seek_back_10', 'seek_fwd_10',
  'shuffle', 'loop', 'speed', 'mute', 'island_container',
  'separator', 'spacer_fixed', 'fixed_spacer', 'spacer_elastic', 'elastic_spacer', 'stopper',
  'playlist', 'floating_pin',
  'scrim_youtube', 'scrim_top', 'scrim_bottom',
]);

export interface CatalogEntry {
  id: string;
  type: string;
  label: string;
  category: 'Structure' | 'Transport' | 'Actions' | 'Compound';
  defaultSize?: string;
  hasPill?: boolean;
  pillContainerMode?: string;
  spacerMode?: string;
  spacerDp?: number;
}

export const STUDIO_CATALOG: CatalogEntry[] = [
  // Structure
  { id: 'separator', type: StudioTokenType.SEPARATOR, label: 'Separator |', category: 'Structure' },
  { id: 'fixed_spacer', type: StudioTokenType.SPACER, label: 'Fixed Spacer', category: 'Structure', spacerMode: StudioSpacerMode.FIXED, spacerDp: 16 },
  { id: 'elastic_spacer', type: StudioTokenType.SPACER, label: 'Elastic Expander', category: 'Structure', spacerMode: StudioSpacerMode.ELASTIC },
  { id: 'stopper', type: StudioTokenType.STOPPER, label: 'Stopper (Wall)', category: 'Structure' },
  // Transport
  { id: 'play_pause', type: StudioTokenType.ACTION, label: 'Play / Pause', category: 'Transport', defaultSize: StudioTokenSize.XL },
  { id: 'prev', type: StudioTokenType.ACTION, label: 'Previous', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'next', type: StudioTokenType.ACTION, label: 'Next', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'seek_back_10', type: StudioTokenType.ACTION, label: '-10s Seek', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'seek_fwd_10', type: StudioTokenType.ACTION, label: '+10s Seek', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'shuffle', type: StudioTokenType.ACTION, label: 'Shuffle', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'loop', type: StudioTokenType.ACTION, label: 'Loop Mode', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'speed', type: StudioTokenType.ACTION, label: 'Speed Control', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'mute', type: StudioTokenType.ACTION, label: 'Mute / Unmute', category: 'Transport', defaultSize: StudioTokenSize.M },
  { id: 'seek_bar', type: StudioTokenType.FURNITURE, label: 'Progress Bar', category: 'Transport', hasPill: false, pillContainerMode: StudioPillContainerMode.FRAMELESS },
  { id: 'time_elapsed', type: StudioTokenType.FURNITURE, label: 'Elapsed Time', category: 'Transport', hasPill: false },
  { id: 'time_duration', type: StudioTokenType.FURNITURE, label: 'Total Time', category: 'Transport', hasPill: false },
  { id: 'time_combined', type: StudioTokenType.FURNITURE, label: 'Timestamp (00:00 / 00:00)', category: 'Transport', defaultSize: StudioTokenSize.M, hasPill: true },
  // Compound & Special
  { id: 'custom_slider', type: StudioTokenType.FURNITURE, label: 'Custom Slider', category: 'Compound', defaultSize: StudioTokenSize.M },
  { id: 'custom_stepper', type: StudioTokenType.FURNITURE, label: 'Stepper / Nudge Pill', category: 'Compound', defaultSize: StudioTokenSize.M },
  { id: 'dropdown_chevron', type: StudioTokenType.ACTION, label: 'Dropdown Chevron (3-Island)', category: 'Compound', defaultSize: StudioTokenSize.M },
  { id: 'quick_actions', type: StudioTokenType.ACTION, label: 'Quick Actions Bubble', category: 'Compound', defaultSize: StudioTokenSize.M },
  { id: 'island_container', type: StudioTokenType.ACTION, label: 'Island Capsule', category: 'Compound', defaultSize: StudioTokenSize.M, hasPill: true },
  // Actions
  { id: 'back', type: StudioTokenType.ACTION, label: 'Back Arrow', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'video_title', type: StudioTokenType.FURNITURE, label: 'Video Title', category: 'Actions', hasPill: false },
  { id: 'overflow_menu', type: StudioTokenType.ACTION, label: '3-Dots Menu', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'lock', type: StudioTokenType.ACTION, label: 'Screen Lock', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'cast', type: StudioTokenType.ACTION, label: 'Cast to TV', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'hw_decoder', type: StudioTokenType.ACTION, label: 'HW Decoder', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'subtitles', type: StudioTokenType.ACTION, label: 'Subtitles (CC)', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'audio_track', type: StudioTokenType.ACTION, label: 'Audio Track', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'aspect_ratio', type: StudioTokenType.ACTION, label: 'Aspect Ratio', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'rotate', type: StudioTokenType.ACTION, label: 'Rotate Screen', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'bookmark', type: StudioTokenType.ACTION, label: 'Bookmark', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'chapters', type: StudioTokenType.ACTION, label: 'Chapters Panel', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'playlist', type: StudioTokenType.ACTION, label: 'Playlist & Folder', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'chapter_pill', type: StudioTokenType.FURNITURE, label: 'Chapter Pill', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'equalizer', type: StudioTokenType.ACTION, label: 'Equalizer', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'pip', type: StudioTokenType.ACTION, label: 'Picture-in-Picture', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'background_play', type: StudioTokenType.ACTION, label: 'Background Play', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'screenshot', type: StudioTokenType.ACTION, label: 'Screenshot', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'video_rotation_flip', type: StudioTokenType.ACTION, label: 'Video Rotation & Flip', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'interface_layout', type: StudioTokenType.ACTION, label: 'Interface & Layout', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'media_info', type: StudioTokenType.ACTION, label: 'Media Info', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'share', type: StudioTokenType.ACTION, label: 'Share Video', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'floating_pin', type: StudioTokenType.ACTION, label: 'Floating Pin', category: 'Actions', defaultSize: StudioTokenSize.M },
  { id: 'super_button', type: StudioTokenType.ACTION, label: 'Super Button (Aspect/Speed/Flip)', category: 'Actions', defaultSize: StudioTokenSize.M },
];

export const ACTION_ID_OPTIONS = STUDIO_CATALOG
  .filter((c) => c.type === StudioTokenType.ACTION && c.id !== 'island_container')
  .map((c) => ({ id: c.id, label: c.label }));

export interface DevicePreset {
  id: string;
  label: string;
  widthDp: number;
  heightDp: number;
  cutoutLeftDp: number;
  navBarBottomDp: number;
  statusBarTopDp: number;
}

export const DEVICE_PRESETS: DevicePreset[] = [
  { id: 'phone_20_9', label: 'Phone 20:9 (Modern)', widthDp: 800, heightDp: 390, cutoutLeftDp: 36, navBarBottomDp: 20, statusBarTopDp: 24 },
  { id: 'phone_16_9', label: 'Phone 16:9 (Classic)', widthDp: 640, heightDp: 360, cutoutLeftDp: 0, navBarBottomDp: 16, statusBarTopDp: 24 },
  { id: 'fold_open', label: 'Foldable (Unfolded)', widthDp: 840, heightDp: 680, cutoutLeftDp: 0, navBarBottomDp: 24, statusBarTopDp: 28 },
  { id: 'tablet_16_10', label: 'Tablet 16:10', widthDp: 1024, heightDp: 640, cutoutLeftDp: 0, navBarBottomDp: 24, statusBarTopDp: 24 },
];
