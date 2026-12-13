import type {
  NamedStudioPreset,
  StudioLayoutConfig,
  StudioScrim,
  StudioSection,
  StudioToken,
} from './studioTypes';
import { StudioZoneId } from './studioConstants';
import {
  createDefaultLayoutConfig,
  createDefaultSection,
  createDefaultToken,
} from './studioDefaults';

function encodeUtf8Base64(text: string): string {
  const bytes = new TextEncoder().encode(text);
  let binary = '';
  for (let i = 0; i < bytes.length; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

function decodeUtf8Base64(base64: string): string {
  const normalized = base64.replace(/\s+/g, '');
  const binary = atob(normalized);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return new TextDecoder('utf-8').decode(bytes);
}

function normalizeToken(raw: Partial<StudioToken>, canvasW: number, canvasH: number): StudioToken {
  const base = createDefaultToken({ id: raw.id || `tok_${Date.now()}` });
  const merged: StudioToken = {
    ...base,
    ...raw,
    nestedTokens: Array.isArray(raw.nestedTokens)
      ? raw.nestedTokens.map((t) => normalizeToken(t, canvasW, canvasH))
      : [],
    dropdownLeftTokens: Array.isArray(raw.dropdownLeftTokens)
      ? raw.dropdownLeftTokens.map((t) => normalizeToken(t, canvasW, canvasH))
      : [],
    dropdownCenterTokens: Array.isArray(raw.dropdownCenterTokens)
      ? raw.dropdownCenterTokens.map((t) => normalizeToken(t, canvasW, canvasH))
      : [],
    dropdownRightTokens: Array.isArray(raw.dropdownRightTokens)
      ? raw.dropdownRightTokens.map((t) => normalizeToken(t, canvasW, canvasH))
      : [],
  };

  // Mirror Kotlin's withNormalizedProportions for cross-device portability
  if (merged.type === 'stopper' || merged.type === 'rigid_stopper') {
    if (merged.barrierPercent == null && merged.barrierMode === 'percent') {
      merged.barrierPercent = merged.barrierValue;
    }
  }
  if (merged.dropdownYOffsetPercent == null && merged.dropdownYOffsetDp !== 0) {
    merged.dropdownYOffsetPercent = (merged.dropdownYOffsetDp / canvasH) * 100;
  }
  return merged;
}

function normalizeSection(raw: Partial<StudioSection>, canvasW: number, canvasH: number): StudioSection {
  const base = createDefaultSection({ id: raw.id || `sec_${Date.now()}` });
  const merged: StudioSection = { ...base, ...raw };
  merged.tokens = (Array.isArray(raw.tokens) ? raw.tokens : [])
    .filter((t) => !t?.id?.startsWith('scrim_'))
    .map((t) => normalizeToken(t, canvasW, canvasH));
  return merged;
}

function normalizeScrim(raw: Partial<StudioScrim>, canvasH: number): StudioScrim {
  const scrim: StudioScrim = {
    id: raw.id || `scrim_${Date.now()}`,
    name: raw.name ?? 'Scrim',
    yPercent: raw.yPercent ?? 0,
    xPercent: raw.xPercent ?? 0.5,
    widthPercent: raw.widthPercent ?? 100,
    heightDp: raw.heightDp ?? 88,
    heightPercent: raw.heightPercent ?? null,
    colorHex: raw.colorHex ?? '#000000',
    opacity: raw.opacity ?? 0.75,
    diffusion: raw.diffusion ?? 'feathered',
    blurRadiusDp: raw.blurRadiusDp ?? 0,
    cornerRadiusDp: raw.cornerRadiusDp ?? 0,
  };
  if (scrim.heightPercent == null) {
    scrim.heightPercent = Math.min(75, Math.max(5, (scrim.heightDp / canvasH) * 100));
  }
  return scrim;
}

export function ensureMigratedConfig(raw: Partial<StudioLayoutConfig>): StudioLayoutConfig {
  const base = createDefaultLayoutConfig();
  const merged: StudioLayoutConfig = { ...base, ...raw };
  if ((!merged.sections || merged.sections.length === 0)) {
    const legacyZones: Array<{ id: string; title: string; y: number; x: number; orient: string; tokens: StudioToken[] }> = [
      { id: StudioZoneId.TOP_HEADER, title: 'Top Header', y: 0.05, x: 0.5, orient: 'horizontal', tokens: merged.topHeader || [] },
      { id: StudioZoneId.TOOL_SHELF, title: 'Tool Shelf', y: 0.16, x: 0.5, orient: 'horizontal', tokens: merged.toolShelf || [] },
      { id: StudioZoneId.CENTER_STAGE, title: 'Center Stage', y: 0.5, x: 0.5, orient: 'horizontal', tokens: merged.centerStage || [] },
      { id: StudioZoneId.ABOVE_PROGRESS, title: 'Above Progress', y: 0.78, x: 0.5, orient: 'horizontal', tokens: merged.aboveProgress || [] },
      { id: StudioZoneId.PROGRESS_BAR, title: 'Progress Bar', y: 0.86, x: 0.5, orient: 'horizontal', tokens: merged.progressBar || [] },
      { id: StudioZoneId.BOTTOM_TRANSPORT, title: 'Bottom Transport', y: 0.94, x: 0.5, orient: 'horizontal', tokens: merged.bottomTransport || [] },
      { id: StudioZoneId.LEFT_THUMB, title: 'Left Thumb', y: 0.7, x: 0.02, orient: 'vertical', tokens: merged.leftThumb || [] },
      { id: StudioZoneId.RIGHT_THUMB, title: 'Right Thumb', y: 0.7, x: 0.98, orient: 'vertical', tokens: merged.rightThumb || [] },
    ];
    const migrated = legacyZones
      .filter((z) => z.tokens.length > 0)
      .map((z) =>
        createDefaultSection({
          id: z.id,
          title: z.title,
          yPercent: z.y,
          xPercent: z.x,
          orientation: z.orient,
          tokens: z.tokens,
        })
      );
    if (migrated.length > 0) {
      merged.sections = migrated;
    }
  }
  return merged;
}

export function withEnforcedIndestructibles(
  config: Partial<StudioLayoutConfig>,
  canvasWidthDp = 800,
  canvasHeightDp = 390
): StudioLayoutConfig {
  const safeW = Math.max(320, canvasWidthDp);
  const safeH = Math.max(240, canvasHeightDp);
  const migrated = ensureMigratedConfig(config);
  return {
    ...migrated,
    sections: (migrated.sections || []).map((s) => normalizeSection(s, safeW, safeH)),
    scrims: (migrated.scrims || []).map((sc) => normalizeScrim(sc, safeH)),
  };
}

export function exportToJson(preset: NamedStudioPreset): string {
  const normalized: NamedStudioPreset = {
    name: preset.name || 'Untitled Layout',
    config: withEnforcedIndestructibles(preset.config),
    createdAtMs: preset.createdAtMs || Date.now(),
  };
  return JSON.stringify(normalized, null, 2);
}

export function importFromJson(jsonStr: string): NamedStudioPreset | null {
  try {
    const parsed = JSON.parse(jsonStr.trim()) as Partial<NamedStudioPreset>;
    if (!parsed || typeof parsed !== 'object' || !parsed.config || typeof parsed.config !== 'object') {
      return null;
    }
    return {
      name: typeof parsed.name === 'string' && parsed.name.trim() ? parsed.name : 'Imported Layout',
      config: withEnforcedIndestructibles(parsed.config),
      createdAtMs: typeof parsed.createdAtMs === 'number' ? parsed.createdAtMs : Date.now(),
    };
  } catch {
    return null;
  }
}

export function exportToString(preset: NamedStudioPreset): string {
  const normalized: NamedStudioPreset = {
    name: preset.name || 'Untitled Layout',
    config: withEnforcedIndestructibles(preset.config),
    createdAtMs: preset.createdAtMs || Date.now(),
  };
  const raw = JSON.stringify(normalized);
  return `FPLAYER-LAYOUT:v1:${encodeUtf8Base64(raw)}`;
}

export function importFromString(data: string): NamedStudioPreset | null {
  try {
    const trimmed = data.trim();
    if (!trimmed) return null;
    if (trimmed.startsWith('{')) {
      return importFromJson(trimmed);
    }
    const base64 = trimmed.startsWith('FPLAYER-LAYOUT:v1:')
      ? trimmed.slice('FPLAYER-LAYOUT:v1:'.length)
      : trimmed;
    const jsonStr = decodeUtf8Base64(base64);
    return importFromJson(jsonStr);
  } catch {
    return null;
  }
}
