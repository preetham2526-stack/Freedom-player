import React from 'react';
import type { StudioLayoutConfig, StudioScrim, StudioSection, StudioToken } from '../model/studioTypes';
import {
  ACTION_ID_OPTIONS,
  SLIDER_FUNCTION_OPTIONS,
  STEPPER_FUNCTION_OPTIONS,
  StudioActiveIndicator,
  StudioAlignment,
  StudioBarrierMode,
  StudioBoundsMode,
  StudioPillContainerMode,
  StudioSliderIconPlacement,
  StudioSpacerExpand,
  StudioSpacerMode,
  StudioTextOverflow,
  StudioTokenSize,
  StudioTokenType,
} from '../model/studioConstants';
import { getCanonicalId } from '../model/studioMath';
import type { SelectionTarget } from './LeftPane';
import {
  ColorField,
  FieldRow,
  SectionGroup,
  SelectField,
  SliderField,
  ToggleField,
  TokenIdListEditor,
} from './InspectorHelpers';

interface ElementInspectorProps {
  config: StudioLayoutConfig;
  selection: SelectionTarget;
  onSelectSection: (sectionId: string) => void;
  onUpdateSection: (sectionId: string, patch: Partial<StudioSection>) => void;
  onUpdateToken: (sectionId: string, tokenIndex: number, patch: Partial<StudioToken>) => void;
  onUpdateScrim: (scrimId: string, patch: Partial<StudioScrim>) => void;
}

export const ElementInspector: React.FC<ElementInspectorProps> = ({
  config,
  selection,
  onSelectSection,
  onUpdateSection,
  onUpdateToken,
  onUpdateScrim,
}) => {
  if (!selection) {
    return (
      <div style={{ padding: 16, color: 'var(--text-muted)', fontSize: 12 }}>
        Click any Section, Token, or Scrim on the canvas or Layers list to edit its properties.
      </div>
    );
  }

  if (selection.kind === 'section') {
    const sec = config.sections.find((s) => s.id === selection.sectionId);
    if (!sec) return null;
    const upd = (patch: Partial<StudioSection>) => onUpdateSection(sec.id, patch);

    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <SectionGroup title={`Section: ${sec.title || sec.id}`}>
          <FieldRow label="Title">
            <input className="studio-input" value={sec.title} onChange={(e) => upd({ title: e.target.value })} />
          </FieldRow>
          <SelectField
            label="Orientation"
            value={sec.orientation}
            options={[
              { id: 'horizontal', label: 'Horizontal Row' },
              { id: 'vertical', label: 'Vertical Column' },
            ]}
            onChange={(v) => upd({ orientation: v })}
          />
          <SelectField
            label="Bounds Mode"
            value={sec.boundsMode}
            options={[
              { id: StudioBoundsMode.SAFE_INSETS, label: 'Safe Insets (Respect Cutouts)' },
              { id: StudioBoundsMode.EDGE_TO_EDGE, label: 'Edge-to-Edge (Full Screen)' },
            ]}
            onChange={(v) => upd({ boundsMode: v })}
          />
          <SliderField label="Y Position" value={sec.yPercent * 100} min={-5} max={105} step={1} suffix="%" onChange={(v) => upd({ yPercent: v / 100 })} />
          {sec.orientation === 'vertical' && (
            <SliderField label="X Position (Left/Right)" value={sec.xPercent * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => upd({ xPercent: v / 100 })} />
          )}
          <SliderField label="Y Offset (Fine)" value={sec.yOffsetDp} min={-40} max={40} step={2} suffix="dp" onChange={(v) => upd({ yOffsetDp: v })} />
          <SliderField label="Item Spacing" value={sec.itemSpacingDp} min={0} max={32} step={1} suffix="dp" onChange={(v) => upd({ itemSpacingDp: v })} />
          <SliderField label="Z-Index (Layer Order)" value={sec.zIndex} min={-5} max={20} step={1} onChange={(v) => upd({ zIndex: v })} />
        </SectionGroup>
      </div>
    );
  }

  if (selection.kind === 'scrim') {
    const sc = config.scrims.find((s) => s.id === selection.scrimId);
    if (!sc) return null;
    const upd = (patch: Partial<StudioScrim>) => onUpdateScrim(sc.id, patch);

    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <SectionGroup title={`Scrim: ${sc.name || sc.id}`}>
          <FieldRow label="Name">
            <input className="studio-input" value={sc.name} onChange={(e) => upd({ name: e.target.value })} />
          </FieldRow>
          <SelectField
            label="Diffusion"
            value={sc.diffusion}
            options={[
              { id: 'feathered', label: 'Feathered Gradient' },
              { id: 'linear', label: 'Linear Gradient' },
              { id: 'uniform', label: 'Uniform Solid' },
            ]}
            onChange={(v) => upd({ diffusion: v })}
          />
          <ColorField label="Tint Color" value={sc.colorHex} fallback="#000000" onChange={(v) => upd({ colorHex: v || '#000000' })} />
          <SliderField label="Opacity" value={sc.opacity * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => upd({ opacity: v / 100 })} />
          <SliderField label="Y Position" value={sc.yPercent * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => upd({ yPercent: v / 100 })} />
          <SliderField label="X Position" value={sc.xPercent * 100} min={0} max={100} step={1} suffix="%" onChange={(v) => upd({ xPercent: v / 100 })} />
          <SliderField label="Width" value={sc.widthPercent} min={10} max={100} step={1} suffix="%" onChange={(v) => upd({ widthPercent: v })} />
          <SliderField label="Height (%)" value={sc.heightPercent ?? 22} min={5} max={75} step={1} suffix="%" onChange={(v) => upd({ heightPercent: v })} />
          <SliderField label="Blur Radius" value={sc.blurRadiusDp} min={0} max={24} step={1} suffix="dp" onChange={(v) => upd({ blurRadiusDp: v })} />
          <SliderField label="Corner Radius" value={sc.cornerRadiusDp} min={0} max={28} step={1} suffix="dp" onChange={(v) => upd({ cornerRadiusDp: v })} />
        </SectionGroup>
      </div>
    );
  }

  const sec = config.sections.find((s) => s.id === selection.sectionId);
  const tok = sec?.tokens[selection.tokenIndex];
  if (!sec || !tok) return null;
  const cid = getCanonicalId(tok);
  const upd = (patch: Partial<StudioToken>) => onUpdateToken(sec.id, selection.tokenIndex, patch);
  const actionOptions = [{ id: '', label: '(Default / None)' }, ...ACTION_ID_OPTIONS];

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 8,
          padding: '6px 10px',
          borderRadius: 8,
          background: 'var(--bg-surface)',
          border: '1px solid var(--border-subtle)',
        }}
      >
        <div style={{ minWidth: 0 }}>
          <div style={{ fontSize: 10, color: 'var(--text-muted)', textTransform: 'uppercase' }}>
            Parent Section
          </div>
          <div style={{ fontSize: 12, fontWeight: 600, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
            {sec.title || sec.id} · {sec.boundsMode === StudioBoundsMode.EDGE_TO_EDGE ? 'Edge-to-Edge' : 'Safe Insets'}
          </div>
        </div>
        <button
          className="studio-btn"
          style={{ padding: '4px 8px', fontSize: 11, flexShrink: 0 }}
          onClick={() => onSelectSection(sec.id)}
        >
          Edit Section →
        </button>
      </div>

      <SectionGroup title={`Token: ${tok.label || cid} (${cid})`}>
        <FieldRow label="Display Label">
          <input className="studio-input" value={tok.label} onChange={(e) => upd({ label: e.target.value })} />
        </FieldRow>
        <SelectField
          label="Size Tier"
          value={tok.size}
          options={[
            { id: StudioTokenSize.S, label: 'Small (S)' },
            { id: StudioTokenSize.M, label: 'Medium (M)' },
            { id: StudioTokenSize.L, label: 'Large (L)' },
            { id: StudioTokenSize.XL, label: 'Extra Large (XL)' },
          ]}
          onChange={(v) => upd({ size: v })}
        />
        <SliderField
          label="Custom Size Override (0 = Auto)"
          value={tok.sizeDp ?? 0}
          min={0}
          max={72}
          step={1}
          suffix="dp"
          onChange={(v) => upd({ sizeDp: v === 0 ? null : v })}
        />
        <SliderField label="Horizontal Offset" value={tok.horizontalOffsetDp} min={-40} max={40} step={1} suffix="dp" onChange={(v) => upd({ horizontalOffsetDp: v })} />
        <ToggleField label="Lock Token" checked={tok.isLocked} onChange={(v) => upd({ isLocked: v })} />
      </SectionGroup>

      {/* Stopper Inspector */}
      {(tok.type === StudioTokenType.STOPPER || tok.type === StudioTokenType.RIGID_STOPPER) && (
        <SectionGroup title="Stopper Wall">
          <SelectField
            label="Barrier Mode"
            value={tok.barrierMode}
            options={[
              { id: StudioBarrierMode.PERCENT, label: 'Percent (%)' },
              { id: StudioBarrierMode.DP_LEFT, label: 'DP from Left' },
              { id: StudioBarrierMode.DP_RIGHT, label: 'DP from Right' },
              { id: StudioBarrierMode.DP_TOP, label: 'DP from Top' },
              { id: StudioBarrierMode.DP_BOTTOM, label: 'DP from Bottom' },
            ]}
            onChange={(v) => upd({ barrierMode: v })}
          />
          <SliderField
            label="Barrier Percent"
            value={tok.barrierPercent ?? tok.barrierValue}
            min={0}
            max={100}
            step={1}
            suffix="%"
            onChange={(v) => upd({ barrierPercent: v, barrierValue: v })}
          />
        </SectionGroup>
      )}

      {/* Spacer Inspector */}
      {tok.type === StudioTokenType.SPACER && (
        <SectionGroup title="Spacer">
          <SelectField
            label="Mode"
            value={tok.spacerMode}
            options={[
              { id: StudioSpacerMode.FIXED, label: 'Fixed Size' },
              { id: StudioSpacerMode.ELASTIC, label: 'Elastic Expander' },
            ]}
            onChange={(v) => upd({ spacerMode: v })}
          />
          {tok.spacerMode === StudioSpacerMode.FIXED && (
            <>
              <SelectField
                label="Unit"
                value={tok.spacerWidthMode}
                options={[
                  { id: 'dp', label: 'Fixed DP' },
                  { id: 'percent', label: 'Percent (%)' },
                ]}
                onChange={(v) => upd({ spacerWidthMode: v })}
              />
              <SliderField label="Width / Span" value={tok.spacerDp} min={2} max={300} step={2} onChange={(v) => upd({ spacerDp: v })} />
              <SelectField
                label="Expand Direction"
                value={tok.spacerExpandDirection}
                options={[
                  { id: StudioSpacerExpand.EXPAND_RIGHT, label: 'Expand Right' },
                  { id: StudioSpacerExpand.EXPAND_CENTER, label: 'Expand Center' },
                  { id: StudioSpacerExpand.EXPAND_LEFT, label: 'Expand Left' },
                  { id: StudioSpacerExpand.EXPAND_DOWN, label: 'Expand Down' },
                  { id: StudioSpacerExpand.EXPAND_UP, label: 'Expand Up' },
                ]}
                onChange={(v) => upd({ spacerExpandDirection: v })}
              />
            </>
          )}
        </SectionGroup>
      )}

      {/* Separator Inspector */}
      {tok.type === StudioTokenType.SEPARATOR && (
        <SectionGroup title="Separator">
          <SliderField label="Height" value={tok.separatorHeightDp} min={8} max={48} step={1} suffix="dp" onChange={(v) => upd({ separatorHeightDp: v })} />
          <SliderField label="Thickness" value={tok.separatorWidthDp} min={1} max={6} step={0.5} suffix="dp" onChange={(v) => upd({ separatorWidthDp: v })} />
          <SliderField label="Alpha" value={tok.separatorAlpha * 100} min={5} max={100} step={5} suffix="%" onChange={(v) => upd({ separatorAlpha: v / 100 })} />
        </SectionGroup>
      )}

      {/* Custom Slider Inspector */}
      {cid === 'custom_slider' && (
        <SectionGroup title="Custom Slider">
          <SelectField
            label="Function"
            value={tok.sliderFunction}
            options={SLIDER_FUNCTION_OPTIONS}
            onChange={(v) => upd({ sliderFunction: v })}
          />
          <SelectField
            label="Orientation"
            value={tok.sliderOrientation}
            options={[
              { id: 'horizontal', label: 'Horizontal' },
              { id: 'vertical', label: 'Vertical' },
            ]}
            onChange={(v) => upd({ sliderOrientation: v })}
          />
          <SelectField
            label="Length Mode"
            value={tok.sliderLengthMode}
            options={[
              { id: 'fixed', label: 'Fixed DP' },
              { id: 'flex', label: 'Flexible Fill' },
            ]}
            onChange={(v) => upd({ sliderLengthMode: v })}
          />
          {tok.sliderLengthMode === 'fixed' && (
            <SliderField label="Length" value={tok.sliderLengthDp} min={40} max={400} step={4} suffix="dp" onChange={(v) => upd({ sliderLengthDp: v })} />
          )}
          <SliderField label="Thickness" value={tok.sliderThicknessDp} min={2} max={8} step={0.5} suffix="dp" onChange={(v) => upd({ sliderThicknessDp: v })} />
          <SelectField
            label="Icon Placement"
            value={tok.sliderIconPlacement}
            options={[
              { id: StudioSliderIconPlacement.START, label: 'Start' },
              { id: StudioSliderIconPlacement.END, label: 'End' },
              { id: StudioSliderIconPlacement.NONE, label: 'None' },
            ]}
            onChange={(v) => upd({ sliderIconPlacement: v })}
          />
          <ColorField label="Active Fill Color" value={tok.sliderColorHex} fallback="#38BDF8" allowClear onChange={(v) => upd({ sliderColorHex: v })} />
          <ColorField label="Track Color" value={tok.sliderTrackColorHex} fallback="#475569" allowClear onChange={(v) => upd({ sliderTrackColorHex: v })} />
          <ToggleField label="Show Numeric Value" checked={tok.sliderShowValue} onChange={(v) => upd({ sliderShowValue: v })} />
          <ToggleField label="Show Tooltip on Drag" checked={tok.sliderShowTooltip} onChange={(v) => upd({ sliderShowTooltip: v })} />
          <ToggleField label="Icon Tap Bonus" checked={tok.sliderIconTapBonus} onChange={(v) => upd({ sliderIconTapBonus: v })} />
        </SectionGroup>
      )}

      {/* Custom Stepper Inspector */}
      {cid === 'custom_stepper' && (
        <SectionGroup title="Custom Stepper / Nudge Pill">
          <SelectField
            label="Function"
            value={tok.stepperFunction}
            options={STEPPER_FUNCTION_OPTIONS.map((o) => ({ id: o.id, label: o.label }))}
            onChange={(v) => upd({ stepperFunction: v })}
          />
          <SelectField
            label="Orientation"
            value={tok.stepperOrientation}
            options={[
              { id: 'horizontal', label: 'Horizontal' },
              { id: 'vertical', label: 'Vertical' },
            ]}
            onChange={(v) => upd({ stepperOrientation: v })}
          />
          <SelectField
            label="Buttons"
            value={tok.stepperButtonMode}
            options={[
              { id: 'both', label: 'Both (- / +)' },
              { id: 'minus_only', label: 'Minus Only (-)' },
              { id: 'plus_only', label: 'Plus Only (+)' },
            ]}
            onChange={(v) => upd({ stepperButtonMode: v })}
          />
          <ToggleField label="Show Center Label" checked={tok.stepperShowCenterLabel} onChange={(v) => upd({ stepperShowCenterLabel: v })} />
          <ToggleField label="Center Tap Bonus" checked={tok.stepperCenterTapBonus} onChange={(v) => upd({ stepperCenterTapBonus: v })} />
          <ToggleField label="Hold to Repeat" checked={tok.stepperHoldToRepeat} onChange={(v) => upd({ stepperHoldToRepeat: v })} />
          <ColorField label="Accent Color" value={tok.stepperColorHex} fallback="#38BDF8" allowClear onChange={(v) => upd({ stepperColorHex: v })} />
        </SectionGroup>
      )}

      {/* Compound: Dropdown Chevron (3-Island) */}
      {cid === 'dropdown_chevron' && (
        <SectionGroup title="Dropdown Chevron (3-Island Shelf)">
          <SliderField label="Shelf Y Offset" value={tok.dropdownYOffsetDp} min={-40} max={80} step={2} suffix="dp" onChange={(v) => upd({ dropdownYOffsetDp: v })} />
          <TokenIdListEditor label="Left Island Tools" ids={tok.dropdownLeftTokenIds} onChange={(v) => upd({ dropdownLeftTokenIds: v })} />
          <TokenIdListEditor label="Center Island Tools" ids={tok.dropdownCenterTokenIds} onChange={(v) => upd({ dropdownCenterTokenIds: v })} />
          <TokenIdListEditor label="Right Island Tools" ids={tok.dropdownRightTokenIds} onChange={(v) => upd({ dropdownRightTokenIds: v })} />
        </SectionGroup>
      )}

      {/* Compound: Quick Actions */}
      {cid === 'quick_actions' && (
        <SectionGroup title="Quick Actions Bubble">
          <SelectField
            label="Lead Token (Collapsed)"
            value={tok.leadTokenId ?? ''}
            options={actionOptions}
            onChange={(v) => upd({ leadTokenId: v || null })}
          />
          <TokenIdListEditor label="Expanded Bubble Tools" ids={tok.nestedTokenIds} onChange={(v) => upd({ nestedTokenIds: v })} />
        </SectionGroup>
      )}

      {/* Compound: Island Container */}
      {cid === 'island_container' && (
        <SectionGroup title="Island Capsule Container">
          <TokenIdListEditor label="Island Child Tools" ids={tok.nestedTokenIds} onChange={(v) => upd({ nestedTokenIds: v })} />
          <SliderField label="Corner Radius" value={tok.islandCornerRadiusDp ?? 20} min={0} max={32} step={1} suffix="dp" onChange={(v) => upd({ islandCornerRadiusDp: v })} />
          <SliderField label="Horizontal Padding" value={tok.islandPaddingHDp ?? 8} min={0} max={24} step={1} suffix="dp" onChange={(v) => upd({ islandPaddingHDp: v })} />
          <SliderField label="Vertical Padding" value={tok.islandPaddingVDp ?? 4} min={0} max={16} step={1} suffix="dp" onChange={(v) => upd({ islandPaddingVDp: v })} />
          <SliderField label="Child Spacing" value={tok.islandSpacingDp ?? 4} min={0} max={16} step={1} suffix="dp" onChange={(v) => upd({ islandSpacingDp: v })} />
          <SliderField label="Background Alpha" value={(tok.islandBgAlpha ?? 0.4) * 100} min={0} max={100} step={5} suffix="%" onChange={(v) => upd({ islandBgAlpha: v / 100 })} />
          <SliderField label="Border Alpha" value={(tok.islandBorderAlpha ?? 0.5) * 100} min={0} max={100} step={5} suffix="%" onChange={(v) => upd({ islandBorderAlpha: v / 100 })} />
          <ToggleField label="Frosted Glass" checked={tok.islandFrostedGlass} onChange={(v) => upd({ islandFrostedGlass: v })} />
        </SectionGroup>
      )}

      {/* Pill & Active Indicator for Action / Furniture */}
      {tok.type !== StudioTokenType.SPACER &&
        tok.type !== StudioTokenType.STOPPER &&
        tok.type !== StudioTokenType.RIGID_STOPPER &&
        tok.type !== StudioTokenType.SEPARATOR && (
          <>
            <SectionGroup title="Pill & Active State">
              <SelectField
                label="Pill Container Mode"
                value={tok.pillContainerMode}
                options={[
                  { id: StudioPillContainerMode.INHERIT, label: 'Inherit Master Pill' },
                  { id: StudioPillContainerMode.FRAMELESS, label: 'Frameless (No Pill)' },
                  { id: StudioPillContainerMode.CUSTOM, label: 'Custom Override' },
                ]}
                onChange={(v) => upd({ pillContainerMode: v })}
              />
              <ColorField label="Custom Pill Fill" value={tok.customPillFillHex} fallback="#1C1C1E" allowClear onChange={(v) => upd({ customPillFillHex: v })} />
              <SelectField
                label="Active Indicator Style"
                value={tok.activeIndicatorStyle}
                options={[
                  { id: StudioActiveIndicator.MORPH_FILL, label: 'Morph Fill' },
                  { id: StudioActiveIndicator.ACCENT_RING, label: 'Accent Ring' },
                  { id: StudioActiveIndicator.DOT_UNDERLINE, label: 'Dot Underline' },
                  { id: StudioActiveIndicator.GLOW_PILL, label: 'Glow Pill' },
                  { id: StudioActiveIndicator.NONE, label: 'None' },
                ]}
                onChange={(v) => upd({ activeIndicatorStyle: v })}
              />
              <ToggleField label="Simulate Active on Canvas" checked={tok.isSimulatingActive} onChange={(v) => upd({ isSimulatingActive: v })} />
            </SectionGroup>

            <SectionGroup title="Tap, Long-Press & Swipe Actions">
              <SelectField label="Tap Action" value={tok.tapActionId ?? ''} options={actionOptions} onChange={(v) => upd({ tapActionId: v || null })} />
              <SelectField label="Long Press Action" value={tok.longPressActionId ?? ''} options={actionOptions} onChange={(v) => upd({ longPressActionId: v || null })} />
              <SelectField label="Swipe Up Action" value={tok.swipeUpActionId ?? ''} options={actionOptions} onChange={(v) => upd({ swipeUpActionId: v || null })} />
              <SelectField label="Swipe Down Action" value={tok.swipeDownActionId ?? ''} options={actionOptions} onChange={(v) => upd({ swipeDownActionId: v || null })} />
            </SectionGroup>
          </>
        )}

      {/* Typography for text/title/time */}
      {(cid === 'video_title' || cid.startsWith('time_') || cid === 'chapter_pill') && (
        <SectionGroup title="Typography">
          <SliderField label="Font Size" value={tok.fontSizeSp ?? 14} min={10} max={24} step={1} suffix="sp" onChange={(v) => upd({ fontSizeSp: v })} />
          <SelectField
            label="Alignment"
            value={tok.alignment}
            options={[
              { id: StudioAlignment.LEFT, label: 'Left' },
              { id: StudioAlignment.CENTER, label: 'Center' },
              { id: StudioAlignment.RIGHT, label: 'Right' },
            ]}
            onChange={(v) => upd({ alignment: v })}
          />
          <SelectField
            label="Overflow Style"
            value={tok.textOverflowStyle}
            options={[
              { id: StudioTextOverflow.ELLIPSIS, label: 'Ellipsis (...)' },
              { id: StudioTextOverflow.FADE, label: 'Edge Fade' },
              { id: StudioTextOverflow.MARQUEE, label: 'Marquee Scroll' },
              { id: StudioTextOverflow.CLIP, label: 'Hard Clip' },
            ]}
            onChange={(v) => upd({ textOverflowStyle: v })}
          />
          <ToggleField label="Monospace Font" checked={tok.isMonospace} onChange={(v) => upd({ isMonospace: v })} />
        </SectionGroup>
      )}
    </div>
  );
};
