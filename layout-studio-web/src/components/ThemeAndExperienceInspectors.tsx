import React from 'react';
import type { StudioLayoutConfig, StudioPillSpec } from '../model/studioTypes';
import {
  ICON_SET_OPTIONS,
  PILL_THEME_OPTIONS,
  StudioActiveColorMode,
  StudioPillTheme,
} from '../model/studioConstants';
import { resolveMasterPillSpec } from '../model/studioMath';
import {
  ColorField,
  FieldRow,
  SectionGroup,
  SelectField,
  SliderField,
  ToggleField,
} from './InspectorHelpers';

interface ConfigInspectorProps {
  config: StudioLayoutConfig;
  onChange: (patch: Partial<StudioLayoutConfig>) => void;
}

export const ThemeInspector: React.FC<ConfigInspectorProps> = ({ config, onChange }) => {
  const pillSpec = resolveMasterPillSpec(config);

  const updatePillSpec = (patch: Partial<StudioPillSpec>) => {
    onChange({
      masterPillSpec: { ...pillSpec, ...patch },
    });
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
      <SectionGroup title="Icons & Global Contrast">
        <SelectField
          label="Icon Pack"
          value={config.iconSet}
          options={ICON_SET_OPTIONS}
          onChange={(v) => onChange({ iconSet: v })}
        />
        <SelectField
          label="Header Button Style"
          value={config.headerButtonStyle}
          options={[
            { id: 'glass', label: 'Glass Pill' },
            { id: 'frameless', label: 'Frameless' },
          ]}
          onChange={(v) => onChange({ headerButtonStyle: v })}
        />
        <ToggleField label="Enable Text Shadow" checked={config.enableTextShadow} onChange={(v) => onChange({ enableTextShadow: v })} />
        <ToggleField label="Enable Icon Shadow" checked={config.enableIconShadow} onChange={(v) => onChange({ enableIconShadow: v })} />
      </SectionGroup>

      <SectionGroup title="Master Pill Designer">
        <SelectField
          label="Pill Theme Preset"
          value={config.pillTheme}
          options={PILL_THEME_OPTIONS}
          onChange={(v) => onChange({ pillTheme: v, masterPillSpec: null })}
        />
        {config.pillTheme === StudioPillTheme.CUSTOM && (
          <>
            <ColorField
              label="Custom Pill Color"
              value={config.customPillColorHex}
              fallback="#000000"
              onChange={(v) => onChange({ customPillColorHex: v || '#000000' })}
            />
            <SliderField
              label="Custom Pill Opacity"
              value={config.customPillOpacity * 100}
              min={0}
              max={100}
              step={1}
              suffix="%"
              onChange={(v) => onChange({ customPillOpacity: v / 100 })}
            />
          </>
        )}
        <SelectField
          label="Shape"
          value={pillSpec.shape}
          options={[
            { id: 'stadium', label: 'Stadium (Capsule)' },
            { id: 'circle', label: 'Circle' },
            { id: 'squircle', label: 'Squircle' },
            { id: 'rounded_rect', label: 'Rounded Rect' },
          ]}
          onChange={(v) => updatePillSpec({ shape: v })}
        />
        <SliderField label="Corner Radius" value={pillSpec.cornerRadiusDp} min={0} max={28} step={1} suffix="dp" onChange={(v) => updatePillSpec({ cornerRadiusDp: v })} />
        <ColorField label="Fill Color" value={pillSpec.fillColorHex} fallback="#1C1C1E" onChange={(v) => updatePillSpec({ fillColorHex: v || '#1C1C1E' })} />
        <SliderField label="Fill Alpha" value={pillSpec.bgTopAlpha * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => updatePillSpec({ bgTopAlpha: v / 100, bgBottomAlpha: v / 100 })} />
        <ColorField label="Border Color" value={pillSpec.borderColorHex} fallback="#FFFFFF" onChange={(v) => updatePillSpec({ borderColorHex: v || '#FFFFFF' })} />
        <SliderField label="Border Width" value={pillSpec.borderWidthDp} min={0} max={3} step={0.25} suffix="dp" onChange={(v) => updatePillSpec({ borderWidthDp: v })} />
        <SliderField label="Border Alpha" value={pillSpec.borderTopAlpha * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => updatePillSpec({ borderTopAlpha: v / 100, borderBottomAlpha: v / 100 })} />
        <ToggleField label="Frosted Glass Blur" checked={pillSpec.isFrostedGlass} onChange={(v) => updatePillSpec({ isFrostedGlass: v })} />
        {pillSpec.isFrostedGlass && (
          <SliderField label="Blur Radius" value={pillSpec.blurRadiusDp} min={0} max={30} step={1} suffix="dp" onChange={(v) => updatePillSpec({ blurRadiusDp: v })} />
        )}
        <SliderField label="Acrylic Micro-Grain" value={(pillSpec.acrylicGrainAlpha ?? 0) * 100} min={0} max={15} step={1} suffix="%" onChange={(v) => updatePillSpec({ acrylicGrainAlpha: v / 100 })} />
        <ColorField label="Content / Icon Color (Auto = Contrast)" value={pillSpec.contentColorHex} fallback="#FFFFFF" allowClear onChange={(v) => updatePillSpec({ contentColorHex: v })} />
        <ToggleField label="Active State Glow" checked={pillSpec.activeGlowEnabled ?? true} onChange={(v) => updatePillSpec({ activeGlowEnabled: v })} />
        <SelectField
          label="Active Color Mode"
          value={pillSpec.activeColorMode ?? StudioActiveColorMode.THEME_ACCENT}
          options={[
            { id: StudioActiveColorMode.THEME_ACCENT, label: 'Theme Accent' },
            { id: StudioActiveColorMode.WHITE, label: 'White' },
            { id: StudioActiveColorMode.AMBER, label: 'Amber' },
            { id: StudioActiveColorMode.RED, label: 'Red' },
            { id: StudioActiveColorMode.CUSTOM, label: 'Custom Hex' },
          ]}
          onChange={(v) => updatePillSpec({ activeColorMode: v })}
        />
        {pillSpec.activeColorMode === StudioActiveColorMode.CUSTOM && (
          <ColorField label="Active Custom Color" value={pillSpec.activeColorHex} fallback="#38BDF8" onChange={(v) => updatePillSpec({ activeColorHex: v || '#38BDF8' })} />
        )}
        <SliderField label="Active Fill Alpha" value={pillSpec.activeFillAlpha * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => updatePillSpec({ activeFillAlpha: v / 100 })} />
        <SliderField label="Active Border Alpha" value={pillSpec.activeBorderAlpha * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => updatePillSpec({ activeBorderAlpha: v / 100 })} />
        <SliderField label="Active Glow Radius" value={pillSpec.activeGlowRadiusDp} min={0} max={18} step={1} suffix="dp" onChange={(v) => updatePillSpec({ activeGlowRadiusDp: v })} />
        <SliderField label="Press Scale" value={pillSpec.pressScale} min={0.85} max={1.0} step={0.01} suffix="x" onChange={(v) => updatePillSpec({ pressScale: v })} />
      </SectionGroup>

      <SectionGroup title="Progress Bar & Pin">
        <SelectField
          label="Progress Bar Style"
          value={config.progressBarStyle}
          options={[
            { id: 'youtube', label: 'YouTube' },
            { id: 'youtube_capsule', label: 'YouTube Capsule' },
            { id: 'mx_classic', label: 'MX Classic' },
            { id: 'minimal', label: 'Minimal' },
          ]}
          onChange={(v) => onChange({ progressBarStyle: v })}
        />
        <SelectField
          label="Thickness"
          value={config.progressBarThickness}
          options={[
            { id: 'thin', label: 'Thin' },
            { id: 'medium', label: 'Medium' },
            { id: 'thick', label: 'Thick' },
          ]}
          onChange={(v) => onChange({ progressBarThickness: v })}
        />
        <FieldRow label="Bar Color ('default' or #Hex)">
          <input
            className="studio-input"
            value={config.progressBarColorHex}
            onChange={(e) => onChange({ progressBarColorHex: e.target.value })}
          />
        </FieldRow>
        <SelectField
          label="Pin Style"
          value={config.progressBarPinStyle}
          options={[
            { id: 'auto', label: 'Auto' },
            { id: 'circle', label: 'Circle' },
            { id: 'pill', label: 'Vertical Pill' },
            { id: 'none', label: 'Hidden' },
          ]}
          onChange={(v) => onChange({ progressBarPinStyle: v })}
        />
        <SelectField
          label="Capsule Housing"
          value={config.progressBarCapsuleHousing}
          options={[
            { id: 'frosted_dark', label: 'Frosted Dark' },
            { id: 'oled_black', label: 'OLED Black' },
            { id: 'none', label: 'None' },
          ]}
          onChange={(v) => onChange({ progressBarCapsuleHousing: v })}
        />
      </SectionGroup>

      <SectionGroup title="Ambient Glow (Bias Light)">
        <ToggleField label="Enable Ambient Glow" checked={config.ambientGlowEnabled} onChange={(v) => onChange({ ambientGlowEnabled: v })} />
        {config.ambientGlowEnabled && (
          <>
            <SelectField
              label="Glow Mode"
              value={config.ambientGlowMode}
              options={[
                { id: 'cool_cinema', label: 'Cool Cinema' },
                { id: 'cinema_warm', label: 'Cinema Warm (2700K)' },
                { id: 'cinema_daylight', label: 'Cinema Daylight (6500K)' },
                { id: 'custom', label: 'Custom Color' },
              ]}
              onChange={(v) => onChange({ ambientGlowMode: v })}
            />
            {config.ambientGlowMode === 'custom' && (
              <ColorField label="Custom Glow Color" value={config.ambientGlowColorHex} fallback="#4FC3F7" onChange={(v) => onChange({ ambientGlowColorHex: v || '#4FC3F7' })} />
            )}
            <SliderField label="Intensity" value={config.ambientGlowIntensity * 100} min={5} max={60} step={1} suffix="%" onChange={(v) => onChange({ ambientGlowIntensity: v / 100 })} />
            <SliderField label="Spread" value={config.ambientGlowSpreadDp} min={20} max={140} step={5} suffix="dp" onChange={(v) => onChange({ ambientGlowSpreadDp: v })} />
            <SelectField
              label="Target Edges"
              value={config.ambientGlowTarget}
              options={[
                { id: 'sides', label: 'Sides (Pillarbox)' },
                { id: 'letterbox', label: 'Top & Bottom (Letterbox)' },
                { id: 'perimeter', label: 'All Edges (Perimeter)' },
              ]}
              onChange={(v) => onChange({ ambientGlowTarget: v })}
            />
            <SelectField
              label="Visibility"
              value={config.ambientGlowVisibility}
              options={[
                { id: 'always', label: 'Always' },
                { id: 'controls_only', label: 'Controls Visible Only' },
                { id: 'playback_only', label: 'Playback Only' },
              ]}
              onChange={(v) => onChange({ ambientGlowVisibility: v })}
            />
          </>
        )}
      </SectionGroup>
    </div>
  );
};

export const ExperienceInspector: React.FC<ConfigInspectorProps> = ({ config, onChange }) => (
  <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
    <SectionGroup title="Controls & System Bars">
      <SliderField label="Controls Auto-Hide" value={config.controlsTimeoutSeconds} min={1} max={15} step={1} suffix="s" onChange={(v) => onChange({ controlsTimeoutSeconds: v })} />
      <SelectField
        label="Controls Animation"
        value={config.controlsAnimation}
        options={[
          { id: 'fade', label: 'Fade' },
          { id: 'slide', label: 'Slide' },
          { id: 'none', label: 'Instant' },
        ]}
        onChange={(v) => onChange({ controlsAnimation: v })}
      />
      <SelectField
        label="Default Aspect Mode"
        value={config.defaultAspectMode}
        options={[
          { id: 'FIT', label: 'Fit' },
          { id: 'FILL', label: 'Fill / Crop' },
          { id: 'STRETCH', label: 'Stretch' },
          { id: 'ORIGINAL', label: 'Original' },
        ]}
        onChange={(v) => onChange({ defaultAspectMode: v })}
      />
      <ToggleField label="Show Status Bar in Player" checked={config.showStatusBarInPlayer} onChange={(v) => onChange({ showStatusBarInPlayer: v })} />
      <ToggleField label="Show Nav Bar in Player" checked={config.showNavBarInPlayer} onChange={(v) => onChange({ showNavBarInPlayer: v })} />
      <ToggleField label="Transparent Status Bar (Landscape)" checked={config.transparentStatusBarInLandscape} onChange={(v) => onChange({ transparentStatusBarInLandscape: v })} />
      <ToggleField label="Transparent Nav Bar (Landscape)" checked={config.transparentNavBarInLandscape} onChange={(v) => onChange({ transparentNavBarInLandscape: v })} />
      <ToggleField label="Auto-Play Next Video" checked={config.autoPlayNext} onChange={(v) => onChange({ autoPlayNext: v })} />
    </SectionGroup>

    <SectionGroup title="Seekbar & Scrubbing">
      <ToggleField label="Chapters in Seekbar" checked={config.enableChaptersInSeekbar} onChange={(v) => onChange({ enableChaptersInSeekbar: v })} />
      <ToggleField label="Thumbnail Preview" checked={config.enableSeekbarThumbnailPreview} onChange={(v) => onChange({ enableSeekbarThumbnailPreview: v })} />
      <ToggleField label="Filmstrip Gallery" checked={config.enableSeekbarFilmstripGallery} onChange={(v) => onChange({ enableSeekbarFilmstripGallery: v })} />
      <SelectField
        label="Filmstrip Style"
        value={config.filmstripStyle}
        options={[
          { id: 'cards', label: 'Cards' },
          { id: 'continuous', label: 'Continuous Strip' },
        ]}
        onChange={(v) => onChange({ filmstripStyle: v })}
      />
      <SelectField
        label="MPV Seek Precision"
        value={config.mpvSeekPrecision}
        options={[
          { id: 'fast', label: 'Fast (Keyframe)' },
          { id: 'exact', label: 'Exact (Frame Accurate)' },
        ]}
        onChange={(v) => onChange({ mpvSeekPrecision: v })}
      />
      <ToggleField label="Tap Seekbar to Seek" checked={config.tapToSeek} onChange={(v) => onChange({ tapToSeek: v })} />
      <ToggleField label="Fine Scrubbing" checked={config.enableFineScrubbing} onChange={(v) => onChange({ enableFineScrubbing: v })} />
    </SectionGroup>

    <SectionGroup title="Gestures, Swipes & Haptics">
      <SelectField
        label="Swipe Overlay Style"
        value={config.swipeOverlayStyle}
        options={[
          { id: 'vertical_default', label: 'Vertical Default' },
          { id: 'minimal', label: 'Minimal' },
          { id: 'classic', label: 'Classic' },
        ]}
        onChange={(v) => onChange({ swipeOverlayStyle: v })}
      />
      <SelectField
        label="Swipe HUD Container"
        value={config.swipeOverlayContainerMode}
        options={[
          { id: 'default', label: 'Default' },
          { id: 'studio_pill', label: 'Studio Pill' },
          { id: 'frameless', label: 'Frameless' },
        ]}
        onChange={(v) => onChange({ swipeOverlayContainerMode: v })}
      />
      <ToggleField label="Horizontal Seek Swipe" checked={config.enableSeekSwipe} onChange={(v) => onChange({ enableSeekSwipe: v })} />
      <ToggleField label="Volume Swipe" checked={config.enableVolumeSwipe} onChange={(v) => onChange({ enableVolumeSwipe: v })} />
      <ToggleField label="Brightness Swipe" checked={config.enableBrightnessSwipe} onChange={(v) => onChange({ enableBrightnessSwipe: v })} />
      <ToggleField label="Speed Swipe" checked={config.enableSpeedSwipe} onChange={(v) => onChange({ enableSpeedSwipe: v })} />
      <SliderField label="Double-Tap Seek" value={config.doubleTapSeekSeconds} min={3} max={60} step={1} suffix="s" onChange={(v) => onChange({ doubleTapSeekSeconds: v })} />
      <ToggleField label="Double-Tap Seek Animation" checked={config.doubleTapSeekAnimation} onChange={(v) => onChange({ doubleTapSeekAnimation: v })} />
      <ToggleField label="Double-Tap Center Play/Pause" checked={config.doubleTapCenterPlayPause} onChange={(v) => onChange({ doubleTapCenterPlayPause: v })} />
      <ToggleField label="Press & Hold Speed Boost" checked={config.pressHold2x} onChange={(v) => onChange({ pressHold2x: v })} />
      <SliderField label="Hold Speed" value={config.pressHoldSpeed} min={1.25} max={4.0} step={0.25} suffix="x" onChange={(v) => onChange({ pressHoldSpeed: v })} />
      <ToggleField label="Master Haptic Feedback" checked={config.hapticFeedback} onChange={(v) => onChange({ hapticFeedback: v })} />
      <ToggleField label="Haptic: Seek" checked={config.hapticSeek} onChange={(v) => onChange({ hapticSeek: v })} />
      <ToggleField label="Haptic: Seekbar" checked={config.hapticSeekbar} onChange={(v) => onChange({ hapticSeekbar: v })} />
      <ToggleField label="Haptic: Volume/Brightness" checked={config.hapticVolumeBrightness} onChange={(v) => onChange({ hapticVolumeBrightness: v })} />
      <ToggleField label="Haptic: Lock" checked={config.hapticLock} onChange={(v) => onChange({ hapticLock: v })} />
    </SectionGroup>

    <SectionGroup title="Subtitles">
      <ToggleField label="Subtitles Enabled by Default" checked={config.subtitlesEnabledByDefault} onChange={(v) => onChange({ subtitlesEnabledByDefault: v })} />
      <FieldRow label="Default Language">
        <input className="studio-input" value={config.defaultSubtitleLanguage} onChange={(e) => onChange({ defaultSubtitleLanguage: e.target.value })} />
      </FieldRow>
      <SliderField label="Font Size" value={config.subtitleFontSize} min={18} max={72} step={1} suffix="sp" onChange={(v) => onChange({ subtitleFontSize: v })} />
      <ColorField label="Text Color" value={config.subtitleTextColor} fallback="#FFFFFF" onChange={(v) => onChange({ subtitleTextColor: v || '#FFFFFF' })} />
      <SliderField label="Background Opacity" value={config.subtitleBackgroundOpacity} min={0} max={100} step={1} suffix="%" onChange={(v) => onChange({ subtitleBackgroundOpacity: v })} />
      <SelectField
        label="Box Style"
        value={config.subtitleBoxStyle}
        options={[
          { id: 'pill', label: 'Pill' },
          { id: 'box', label: 'Box' },
          { id: 'none', label: 'None' },
        ]}
        onChange={(v) => onChange({ subtitleBoxStyle: v })}
      />
      <SliderField label="Pill Radius" value={config.subtitlePillRadiusPercent} min={0} max={50} step={1} suffix="%" onChange={(v) => onChange({ subtitlePillRadiusPercent: v })} />
      <ToggleField label="Bold Text" checked={config.subtitleBold} onChange={(v) => onChange({ subtitleBold: v })} />
      <ToggleField label="Border Outline" checked={config.subtitleBorderEnabled} onChange={(v) => onChange({ subtitleBorderEnabled: v })} />
      <ToggleField label="Drop Shadow" checked={config.subtitleShadowEnabled} onChange={(v) => onChange({ subtitleShadowEnabled: v })} />
      <SelectField
        label="Alignment"
        value={config.subtitleAlignment}
        options={[
          { id: 'left', label: 'Left' },
          { id: 'center', label: 'Center' },
          { id: 'right', label: 'Right' },
        ]}
        onChange={(v) => onChange({ subtitleAlignment: v })}
      />
      <SliderField label="Scale" value={config.subtitleScale} min={0.5} max={2.0} step={0.05} suffix="x" onChange={(v) => onChange({ subtitleScale: v })} />
      <SliderField label="Margin Y" value={config.subtitleMarginY} min={0} max={120} step={2} suffix="dp" onChange={(v) => onChange({ subtitleMarginY: v })} />
      <ToggleField label="Lift Above Controls" checked={config.liftSubtitlesAboveControls} onChange={(v) => onChange({ liftSubtitlesAboveControls: v })} />
      <SliderField label="Lift Amount" value={config.subtitleManualLiftAmount} min={0} max={140} step={4} suffix="dp" onChange={(v) => onChange({ subtitleManualLiftAmount: v })} />
    </SectionGroup>

    <SectionGroup title="Portrait & Panels">
      <SelectField
        label="Quick Actions Style"
        value={config.quickActionsStyle}
        options={[
          { id: 'bubbles', label: 'Bubbles' },
          { id: 'grid', label: 'Grid' },
        ]}
        onChange={(v) => onChange({ quickActionsStyle: v })}
      />
      <SelectField
        label="Chapters Panel Layout"
        value={config.chaptersPanelLayout}
        options={[
          { id: 'squeeze', label: 'Squeeze Video' },
          { id: 'overlay', label: 'Overlay' },
        ]}
        onChange={(v) => onChange({ chaptersPanelLayout: v })}
      />
      <SelectField
        label="Portrait Swipe Down"
        value={config.portraitSwipeDownAction}
        options={[
          { id: 'collapse_state_1', label: 'Collapse to Miniplayer' },
          { id: 'dismiss', label: 'Dismiss Player' },
        ]}
        onChange={(v) => onChange({ portraitSwipeDownAction: v })}
      />
    </SectionGroup>
  </div>
);
