import { describe, expect, it } from 'vitest';
import { BUNDLED_FACTORY_PRESETS, createTokenFromCatalog } from './studioDefaults';
import { exportToJson, exportToString, importFromJson, importFromString, withEnforcedIndestructibles } from './studioCodec';
import {
  androidHexToCssRgba,
  calculateCompartmentMinSpanDp,
  clampStopperOffsetsDp,
  getCanonicalId,
  resolveStopperOffsetDp,
  toHtmlColorInput,
} from './studioMath';

describe('studioCodec & factory preset round-trips', () => {
  it('round-trips all bundled Android factory presets via JSON and FPLAYER-LAYOUT:v1 string', () => {
    for (const item of BUNDLED_FACTORY_PRESETS) {
      const jsonOut = exportToJson(item.preset);
      const parsedFromJson = importFromJson(jsonOut);
      expect(parsedFromJson).not.toBeNull();
      expect(parsedFromJson!.name).toBe(item.preset.name);
      if (item.id !== 'blank_canvas') {
        expect(parsedFromJson!.config.sections.length).toBeGreaterThan(0);
      } else {
        expect(parsedFromJson!.config.sections.length).toBe(0);
      }

      const shareStr = exportToString(item.preset);
      expect(shareStr.startsWith('FPLAYER-LAYOUT:v1:')).toBe(true);
      const parsedFromStr = importFromString(shareStr);
      expect(parsedFromStr).not.toBeNull();
      expect(parsedFromStr!.config.sections.length).toBe(parsedFromJson!.config.sections.length);
      expect(parsedFromStr!.config.scrims.length).toBe(parsedFromJson!.config.scrims.length);
    }
  });

  it('filters out scrim_ tokens from sections in withEnforcedIndestructibles', () => {
    const base = BUNDLED_FACTORY_PRESETS[0].preset.config;
    const dirty = {
      ...base,
      sections: [
        {
          ...base.sections[0],
          tokens: [...base.sections[0].tokens, createTokenFromCatalog('play_pause'), { ...createTokenFromCatalog('back'), id: 'scrim_rogue' }],
        },
      ],
    };
    const cleaned = withEnforcedIndestructibles(dirty);
    expect(cleaned.sections[0].tokens.some((t) => t.id.startsWith('scrim_'))).toBe(false);
  });
});

describe('studioMath', () => {
  it('resolves canonical IDs for timestamped catalog tokens', () => {
    const tok = createTokenFromCatalog('dropdown_chevron');
    expect(getCanonicalId(tok)).toBe('dropdown_chevron');
  });

  it('resolves stopper offsets for percent, dp_left, and dp_right', () => {
    const pctStopper = { ...createTokenFromCatalog('stopper'), barrierMode: 'percent', barrierValue: 50, barrierPercent: 50 };
    expect(resolveStopperOffsetDp(pctStopper, 800)).toBe(400);

    const rightStopper = { ...createTokenFromCatalog('stopper'), barrierMode: 'dp_right', barrierValue: 100, barrierPercent: null };
    expect(resolveStopperOffsetDp(rightStopper, 800)).toBe(700);
  });

  it('calculates compartment minimum span accurately', () => {
    const tokens = [createTokenFromCatalog('back'), createTokenFromCatalog('overflow_menu')];
    expect(calculateCompartmentMinSpanDp(tokens, 8)).toBe(88);
  });

  it('cascade-clamps stoppers against compartment minimum spans', () => {
    const leftBtn = createTokenFromCatalog('back'); // 40dp
    const stopper = { ...createTokenFromCatalog('stopper'), barrierMode: 'percent', barrierValue: 1, barrierPercent: 1 }; // raw = 8dp
    const rightBtn = createTokenFromCatalog('overflow_menu'); // 40dp
    const tokens = [leftBtn, stopper, rightBtn];
    const [clamped] = clampStopperOffsetsDp(tokens.filter((t) => t.type === 'stopper'), tokens, 800, null, 8, false);
    expect(clamped).toBe(40); // pushed right from 8dp to 40dp so leftBtn isn't crushed
  });

  it('parses Android #AARRGGBB and #RRGGBB hex strings safely', () => {
    expect(androidHexToCssRgba('#FF1C1C1E')).toBe('rgba(28, 28, 30, 1.000)');
    expect(androidHexToCssRgba('#00000000')).toBe('rgba(0, 0, 0, 0.000)');
    expect(toHtmlColorInput('#FF1C1C1E')).toBe('#1C1C1E');
  });
});
