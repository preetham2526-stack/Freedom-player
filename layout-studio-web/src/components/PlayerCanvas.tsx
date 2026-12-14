import React, { useEffect, useRef, useState } from 'react';
import { Crosshair, Eye, EyeOff, Image as ImageIcon, Shield, Smartphone, Sparkles, Subtitles, X, ZoomIn } from 'lucide-react';
import type {
  StudioLayoutConfig,
  StudioPillSpec,
  StudioScrim,
  StudioSection,
  StudioToken,
} from '../model/studioTypes';
import {
  DEVICE_PRESETS,
  StudioBoundsMode,
  StudioPillContainerMode,
  StudioSpacerMode,
  StudioTokenType,
} from '../model/studioConstants';
import {
  androidHexToCssRgba,
  clampStopperOffsetsDp,
  effectiveIconSizeDp,
  effectiveTokenBoxDp,
  getCanonicalId,
  isPillVisible,
  resolveMasterPillSpec,
  resolveScrimHeightDp,
  resolveSpacerWidthDp,
  resolveStopperOffsetDp,
} from '../model/studioMath';
import type { DragPayload, SelectionTarget } from './LeftPane';
import { TokenIcon } from './TokenIcon';

interface PlayerCanvasProps {
  config: StudioLayoutConfig;
  selection: SelectionTarget;
  activeDrag: DragPayload;
  onSelect: (sel: SelectionTarget) => void;
  onDragStartPayload: (payload: DragPayload) => void;
  onDragEndPayload: () => void;
  onDropToken: (targetSectionId: string, insertIndex: number) => void;
}

export const PlayerCanvas: React.FC<PlayerCanvasProps> = ({
  config,
  selection,
  activeDrag,
  onSelect,
  onDragStartPayload,
  onDragEndPayload,
  onDropToken,
}) => {
  const [deviceId, setDeviceId] = useState(DEVICE_PRESETS[0].id);
  const [zoom, setZoom] = useState(1);
  const [showSafeGuides, setShowSafeGuides] = useState(true);
  const [showCenterGuides, setShowCenterGuides] = useState(true);
  const [showScrims, setShowScrims] = useState(true);
  const [showSubtitles, setShowSubtitles] = useState(true);
  const [simulateActive, setSimulateActive] = useState(false);
  const [dragOver, setDragOver] = useState<{ sectionId: string; insertIndex: number } | null>(null);
  const [traceUrl, setTraceUrl] = useState<string | null>(null);
  const [traceVisible, setTraceVisible] = useState(true);
  const [traceOpacity, setTraceOpacity] = useState(0.45);
  const [traceFit, setTraceFit] = useState<'contain' | 'cover'>('contain');
  const traceInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    return () => {
      if (traceUrl) URL.revokeObjectURL(traceUrl);
    };
  }, [traceUrl]);

  const loadTraceFile = (file: File | undefined) => {
    if (!file || !file.type.startsWith('image/')) return;
    const nextUrl = URL.createObjectURL(file);
    setTraceUrl((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return nextUrl;
    });
    setTraceVisible(true);
  };

  const device = DEVICE_PRESETS.find((d) => d.id === deviceId) ?? DEVICE_PRESETS[0];
  const masterPill = resolveMasterPillSpec(config);

  const getPillStyle = (token: StudioToken): React.CSSProperties => {
    if (!isPillVisible(token)) {
      return { background: 'transparent', border: 'none', boxShadow: 'none' };
    }
    const spec: StudioPillSpec =
      token.pillContainerMode === StudioPillContainerMode.CUSTOM && token.customPillSpec
        ? token.customPillSpec
        : masterPill;

    const isAct = simulateActive || token.isSimulatingActive;
    const fill = token.customPillFillHex
      ? androidHexToCssRgba(token.customPillFillHex, spec.bgTopAlpha)
      : androidHexToCssRgba(spec.fillColorHex, spec.bgTopAlpha);
    const borderCol = androidHexToCssRgba(spec.borderColorHex, spec.borderTopAlpha);
    const radius =
      spec.shape === 'circle'
        ? '9999px'
        : spec.shape === 'squircle'
        ? '12px'
        : `${spec.cornerRadiusDp}px`;

    return {
      background: isAct ? 'rgba(56, 189, 248, 0.30)' : fill,
      border: spec.borderWidthDp > 0 ? `${spec.borderWidthDp}px solid ${isAct ? '#38bdf8' : borderCol}` : 'none',
      borderRadius: radius,
      backdropFilter: spec.isFrostedGlass && spec.blurRadiusDp > 0 ? `blur(${Math.min(16, spec.blurRadiusDp / 2)}px)` : undefined,
      boxShadow:
        spec.shadowAlpha > 0
          ? `0 ${spec.shadowOffsetYDp}px ${spec.shadowBlurDp}px rgba(0,0,0,${spec.shadowAlpha})`
          : undefined,
    };
  };

  const renderToken = (
    sec: StudioSection,
    tok: StudioToken,
    idx: number,
    sectionWidthDp: number,
    clampedStopperDp?: number
  ) => {
    const el = renderTokenElement(sec, tok, idx, sectionWidthDp, clampedStopperDp);
    const isBeingDragged =
      activeDrag?.kind === 'existing-token' &&
      activeDrag.sectionId === sec.id &&
      activeDrag.tokenIndex === idx;

    return React.cloneElement(el, {
      'data-token-index': idx,
      draggable: true,
      onDragStart: (e: React.DragEvent) => {
        e.stopPropagation();
        e.dataTransfer.effectAllowed = 'move';
        e.dataTransfer.setData('text/plain', tok.id);
        onDragStartPayload({ kind: 'existing-token', sectionId: sec.id, tokenIndex: idx });
      },
      onDragEnd: () => {
        setDragOver(null);
        onDragEndPayload();
      },
      style: {
        ...(el.props.style || {}),
        opacity: isBeingDragged ? 0.35 : 1,
        cursor: 'grab',
      },
    } as React.HTMLAttributes<HTMLElement>);
  };

  const renderTokenElement = (
    sec: StudioSection,
    tok: StudioToken,
    idx: number,
    sectionWidthDp: number,
    clampedStopperDp?: number
  ): React.ReactElement<React.HTMLAttributes<HTMLElement>> => {
    const cid = getCanonicalId(tok);
    const isSelected =
      selection?.kind === 'token' &&
      selection.sectionId === sec.id &&
      selection.tokenIndex === idx;

    const selOutline: React.CSSProperties = isSelected
      ? { outline: '2px solid #38bdf8', outlineOffset: 2 }
      : {};

    if (tok.type === StudioTokenType.STOPPER || tok.type === StudioTokenType.RIGID_STOPPER) {
      const offsetDp = clampedStopperDp ?? resolveStopperOffsetDp(tok, sectionWidthDp);
      const isHoriz = sec.orientation === 'horizontal';
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          title={`Stopper Wall (${Math.round(offsetDp)}dp) — drag to reorder`}
          style={{
            position: 'absolute',
            left: isHoriz ? offsetDp - 6 : 0,
            top: isHoriz ? 0 : offsetDp - 6,
            width: isHoriz ? 12 : '100%',
            height: isHoriz ? '100%' : 12,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            cursor: 'grab',
            zIndex: 30,
          }}
        >
          <div
            style={{
              width: isHoriz ? 2 : '75%',
              height: isHoriz ? 22 : 2,
              background: isSelected ? '#38bdf8' : 'rgba(251, 191, 36, 0.85)',
              borderRadius: 99,
              pointerEvents: 'none',
            }}
          />
        </div>
      );
    }

    if (tok.type === StudioTokenType.SPACER) {
      const isElastic = tok.spacerMode === StudioSpacerMode.ELASTIC;
      const widthDp = resolveSpacerWidthDp(tok, sectionWidthDp);
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          title={isElastic ? 'Elastic Expander — drag to reorder' : `Fixed Spacer (${Math.round(widthDp)}dp) — drag to reorder`}
          style={{
            flex: isElastic ? '1 1 12px' : '0 0 auto',
            width: sec.orientation === 'horizontal' && !isElastic ? Math.max(10, widthDp) : undefined,
            height: sec.orientation === 'vertical' && !isElastic ? Math.max(10, widthDp) : 24,
            minWidth: isElastic ? Math.max(12, tok.minElasticWidthDp) : 10,
            border: isSelected ? '1.5px dashed #38bdf8' : '1px dashed rgba(255,255,255,0.22)',
            borderRadius: 4,
            background: isSelected ? 'rgba(56,189,248,0.16)' : 'rgba(255,255,255,0.03)',
            cursor: 'grab',
          }}
        />
      );
    }

    if (tok.type === StudioTokenType.SEPARATOR) {
      const isHoriz = sec.orientation === 'horizontal';
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          title="Separator | — drag to reorder"
          style={{
            width: isHoriz ? Math.max(12, tok.separatorWidthDp + 8) : 22,
            height: isHoriz ? Math.max(20, tok.separatorHeightDp) : Math.max(12, tok.separatorWidthDp + 8),
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            cursor: 'grab',
            flexShrink: 0,
            ...selOutline,
          }}
        >
          <div
            style={{
              width: isHoriz ? Math.max(1, tok.separatorWidthDp) : 18,
              height: isHoriz ? tok.separatorHeightDp : Math.max(1, tok.separatorWidthDp),
              background: `rgba(255,255,255,${tok.separatorAlpha})`,
              pointerEvents: 'none',
            }}
          />
        </div>
      );
    }

    if (cid === 'seek_bar') {
      const barColor =
        config.progressBarColorHex && config.progressBarColorHex !== 'default'
          ? config.progressBarColorHex
          : '#ef4444';
      const thick =
        config.progressBarThickness === 'thin' ? 3 : config.progressBarThickness === 'thick' ? 7 : 5;
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            flex: 1,
            minWidth: 80,
            height: 24,
            display: 'flex',
            alignItems: 'center',
            padding: '0 6px',
            cursor: 'pointer',
            ...selOutline,
          }}
        >
          <div style={{ width: '100%', height: thick, borderRadius: 99, background: 'rgba(255,255,255,0.28)', position: 'relative' }}>
            <div style={{ width: '42%', height: '100%', borderRadius: 99, background: barColor }} />
            <div
              style={{
                position: 'absolute',
                left: '42%',
                top: '50%',
                transform: 'translate(-50%, -50%)',
                width: thick + 8,
                height: thick + 8,
                borderRadius: '50%',
                background: config.progressBarPinColorHex !== 'auto' ? config.progressBarPinColorHex : barColor,
                boxShadow: '0 0 6px rgba(0,0,0,0.5)',
              }}
            />
          </div>
        </div>
      );
    }

    if (cid === 'video_title') {
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            maxWidth: tok.maxTextWidthDp ?? 220,
            fontSize: tok.fontSizeSp ?? 14,
            fontWeight: tok.fontWeightTier === 'bold' ? 700 : 500,
            color: '#fff',
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            padding: '4px 8px',
            cursor: 'pointer',
            ...getPillStyle(tok),
            ...selOutline,
          }}
        >
          Sample_4K_HDR_Cinema_Demo.mkv
        </div>
      );
    }

    if (cid === 'time_combined' || cid === 'time_elapsed' || cid === 'time_duration') {
      const sample = cid === 'time_combined' ? '12:34 / 45:10' : cid === 'time_elapsed' ? '12:34' : '45:10';
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            fontSize: tok.fontSizeSp ?? 12,
            fontFamily: tok.isMonospace ? 'monospace' : 'inherit',
            color: '#fff',
            padding: '4px 10px',
            whiteSpace: 'nowrap',
            cursor: 'pointer',
            ...getPillStyle(tok),
            ...selOutline,
          }}
        >
          {sample}
        </div>
      );
    }

    if (cid === 'chapter_pill') {
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            fontSize: tok.fontSizeSp ?? 12,
            color: '#fff',
            padding: '4px 10px',
            whiteSpace: 'nowrap',
            cursor: 'pointer',
            ...getPillStyle(tok),
            ...selOutline,
          }}
        >
          Ch 3 · Intro
        </div>
      );
    }

    if (cid === 'custom_slider') {
      const isVert = tok.sliderOrientation === 'vertical';
      const len = tok.sliderLengthMode === 'flex' ? 96 : Math.min(220, tok.sliderLengthDp);
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            display: 'flex',
            flexDirection: isVert ? 'column' : 'row',
            alignItems: 'center',
            gap: 6,
            padding: '4px 10px',
            cursor: 'pointer',
            ...getPillStyle(tok),
            ...selOutline,
          }}
        >
          <TokenIcon canonicalId="mute" size={14} color="#fff" />
          <div
            style={{
              width: isVert ? tok.sliderThicknessDp : len,
              height: isVert ? Math.min(100, len) : tok.sliderThicknessDp,
              background: tok.sliderTrackColorHex || 'rgba(255,255,255,0.28)',
              borderRadius: 99,
              overflow: 'hidden',
            }}
          >
            <div
              style={{
                width: isVert ? '100%' : '65%',
                height: isVert ? '65%' : '100%',
                background: tok.sliderColorHex || '#38bdf8',
              }}
            />
          </div>
          {tok.sliderShowValue && <span style={{ fontSize: 11, color: '#fff' }}>65%</span>}
        </div>
      );
    }

    if (cid === 'island_container') {
      const children = tok.nestedTokens.length > 0
        ? tok.nestedTokens.map((nt) => getCanonicalId(nt))
        : tok.nestedTokenIds;
      return (
        <div
          key={`${tok.id}_${idx}`}
          onClick={(e) => {
            e.stopPropagation();
            onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
          }}
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: tok.islandSpacingDp ?? 6,
            padding: `${tok.islandPaddingVDp ?? 4}px ${tok.islandPaddingHDp ?? 8}px`,
            borderRadius: tok.islandCornerRadiusDp ?? 20,
            background: `rgba(20, 24, 34, ${tok.islandBgAlpha ?? 0.45})`,
            border: `${tok.islandBorderWidthDp ?? 1}px solid rgba(255,255,255,${tok.islandBorderAlpha ?? 0.35})`,
            cursor: 'pointer',
            ...selOutline,
          }}
        >
          {(children.length > 0 ? children : ['subtitles', 'audio_track']).map((childId, cIdx) => (
            <TokenIcon key={`${childId}_${cIdx}`} canonicalId={childId} size={effectiveIconSizeDp(tok)} color="#fff" />
          ))}
        </div>
      );
    }

    const boxDp = effectiveTokenBoxDp(tok);
    const iconDp = effectiveIconSizeDp(tok, cid === 'play_pause');
    return (
      <div
        key={`${tok.id}_${idx}`}
        onClick={(e) => {
          e.stopPropagation();
          onSelect({ kind: 'token', sectionId: sec.id, tokenIndex: idx });
        }}
        title={`${tok.label || cid} (${cid})`}
        style={{
          minWidth: boxDp,
          height: boxDp,
          padding: '0 8px',
          display: 'inline-flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: '#fff',
          cursor: 'pointer',
          flexShrink: 0,
          transform: tok.horizontalOffsetDp ? `translateX(${tok.horizontalOffsetDp}px)` : undefined,
          ...getPillStyle(tok),
          ...selOutline,
        }}
      >
        <TokenIcon canonicalId={cid} size={iconDp} color="#fff" />
      </div>
    );
  };

  return (
    <main
      style={{
        flex: 1,
        display: 'flex',
        flexDirection: 'column',
        background: '#07090e',
        overflow: 'hidden',
      }}
    >
      {/* Canvas Toolbar */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 8,
          padding: '8px 14px',
          background: 'var(--bg-panel)',
          borderBottom: '1px solid var(--border-subtle)',
          flexWrap: 'wrap',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
          <Smartphone size={14} color="var(--accent)" />
          <select
            className="studio-input"
            style={{ width: 'auto', padding: '4px 8px' }}
            value={deviceId}
            onChange={(e) => setDeviceId(e.target.value)}
          >
            {DEVICE_PRESETS.map((d) => (
              <option key={d.id} value={d.id}>
                {d.label} ({d.widthDp}×{d.heightDp}dp)
              </option>
            ))}
          </select>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
          <ZoomIn size={14} color="var(--text-secondary)" />
          {[0.75, 1, 1.15].map((z) => (
            <button
              key={z}
              className={`studio-btn ${zoom === z ? 'studio-btn-primary' : ''}`}
              style={{ padding: '4px 8px', fontSize: 11 }}
              onClick={() => setZoom(z)}
            >
              {Math.round(z * 100)}%
            </button>
          ))}
        </div>

        <div style={{ flex: 1 }} />

        <button
          className={`studio-btn ${showSafeGuides ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          onClick={() => setShowSafeGuides((v) => !v)}
        >
          <Shield size={13} /> Safe Guides
        </button>
        <button
          className={`studio-btn ${showCenterGuides ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          onClick={() => setShowCenterGuides((v) => !v)}
        >
          <Crosshair size={13} /> Center
        </button>
        <button
          className={`studio-btn ${showScrims ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          onClick={() => setShowScrims((v) => !v)}
        >
          {showScrims ? <Eye size={13} /> : <EyeOff size={13} />} Scrims
        </button>
        <button
          className={`studio-btn ${showSubtitles ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          onClick={() => setShowSubtitles((v) => !v)}
        >
          <Subtitles size={13} /> Subtitles
        </button>
        <button
          className={`studio-btn ${simulateActive ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          onClick={() => setSimulateActive((v) => !v)}
        >
          <Sparkles size={13} /> Active State
        </button>

        {/* Tracing Paper Controls */}
        <input
          ref={traceInputRef}
          type="file"
          accept="image/*"
          style={{ display: 'none' }}
          onChange={(e) => {
            loadTraceFile(e.target.files?.[0]);
            e.target.value = '';
          }}
        />
        <button
          className={`studio-btn ${traceUrl ? 'studio-btn-primary' : ''}`}
          style={{ padding: '4px 9px', fontSize: 11 }}
          title="Load a player screenshot underneath to trace over"
          onClick={() => traceInputRef.current?.click()}
        >
          <ImageIcon size={13} /> {traceUrl ? 'Change Trace' : 'Trace Image'}
        </button>
        {traceUrl && (
          <div style={{ display: 'flex', alignItems: 'center', gap: 5, background: 'var(--bg-surface)', padding: '2px 7px', borderRadius: 7, border: '1px solid var(--border-subtle)' }}>
            <button
              className="studio-btn"
              style={{ padding: '2px 6px', fontSize: 11 }}
              title={traceVisible ? 'Hide Trace Image' : 'Show Trace Image'}
              onClick={() => setTraceVisible((v) => !v)}
            >
              {traceVisible ? <Eye size={12} /> : <EyeOff size={12} />}
            </button>
            <input
              type="range"
              min={10}
              max={100}
              step={5}
              value={Math.round(traceOpacity * 100)}
              onChange={(e) => setTraceOpacity(Number(e.target.value) / 100)}
              title={`Trace Opacity: ${Math.round(traceOpacity * 100)}%`}
              style={{ width: 64, accentColor: 'var(--accent)' }}
            />
            <span style={{ fontSize: 10, color: 'var(--text-secondary)', minWidth: 28 }}>
              {Math.round(traceOpacity * 100)}%
            </span>
            <button
              className="studio-btn"
              style={{ padding: '2px 6px', fontSize: 10 }}
              title="Toggle Fit (Contain / Cover)"
              onClick={() => setTraceFit((f) => (f === 'contain' ? 'cover' : 'contain'))}
            >
              {traceFit === 'contain' ? 'Fit' : 'Fill'}
            </button>
            <button
              className="studio-btn studio-btn-danger"
              style={{ padding: 2 }}
              title="Clear Trace Image"
              onClick={() => {
                if (traceUrl) URL.revokeObjectURL(traceUrl);
                setTraceUrl(null);
              }}
            >
              <X size={12} />
            </button>
          </div>
        )}
      </div>

      {/* Viewport */}
      <div
        onClick={() => onSelect(null)}
        style={{
          flex: 1,
          overflow: 'auto',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          padding: 32,
          backgroundImage:
            'radial-gradient(circle at 1px 1px, rgba(255,255,255,0.06) 1px, transparent 0)',
          backgroundSize: '20px 20px',
        }}
      >
        <div
          onDragOver={(e) => {
            if (e.dataTransfer.types.includes('Files')) {
              e.preventDefault();
            }
          }}
          onDrop={(e) => {
            const file = e.dataTransfer.files?.[0];
            if (file && file.type.startsWith('image/')) {
              e.preventDefault();
              e.stopPropagation();
              loadTraceFile(file);
            }
          }}
          style={{
            width: device.widthDp,
            height: device.heightDp,
            transform: `scale(${zoom})`,
            transformOrigin: 'center center',
            position: 'relative',
            borderRadius: 24,
            overflow: 'hidden',
            border: '3px solid #263044',
            boxShadow: '0 25px 70px rgba(0,0,0,0.75)',
            background:
              'linear-gradient(135deg, #1b2838 0%, #0f172a 42%, #2a1b3d 75%, #0b1120 100%)',
            flexShrink: 0,
          }}
        >
          {/* Tracing Paper Screenshot Layer */}
          {traceUrl && traceVisible && (
            <img
              src={traceUrl}
              alt="Tracing reference"
              style={{
                position: 'absolute',
                inset: 0,
                width: '100%',
                height: '100%',
                objectFit: traceFit,
                opacity: traceOpacity,
                pointerEvents: 'none',
                zIndex: 0,
              }}
            />
          )}
          {/* Simulated Video Frame */}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              pointerEvents: 'none',
              opacity: 0.14,
              fontSize: 24,
              fontWeight: 800,
              letterSpacing: 4,
              color: '#fff',
            }}
          >
            16:9 VIDEO STAGE
          </div>

          {/* Ambient Glow Preview */}
          {config.ambientGlowEnabled && (
            <div
              style={{
                position: 'absolute',
                inset: 0,
                pointerEvents: 'none',
                boxShadow: `inset 0 0 ${config.ambientGlowSpreadDp}px ${androidHexToCssRgba(
                  config.ambientGlowMode === 'cinema_warm'
                    ? '#FFE0B2'
                    : config.ambientGlowMode === 'cinema_daylight'
                    ? '#E0F7FA'
                    : config.ambientGlowColorHex,
                  config.ambientGlowIntensity
                )}`,
              }}
            />
          )}

          {/* Scrims */}
          {showScrims &&
            config.scrims.map((sc: StudioScrim) => {
              const hDp = resolveScrimHeightDp(sc, device.heightDp);
              const isSel = selection?.kind === 'scrim' && selection.scrimId === sc.id;
              const topPx = sc.yPercent * (device.heightDp - hDp);
              const baseCol = androidHexToCssRgba(sc.colorHex, sc.opacity);
              const bg =
                sc.diffusion === 'feathered' || sc.diffusion === 'linear'
                  ? sc.yPercent < 0.5
                    ? `linear-gradient(to bottom, ${baseCol}, transparent)`
                    : `linear-gradient(to top, ${baseCol}, transparent)`
                  : baseCol;
              return (
                <div
                  key={sc.id}
                  onClick={(e) => {
                    e.stopPropagation();
                    onSelect({ kind: 'scrim', scrimId: sc.id });
                  }}
                  style={{
                    position: 'absolute',
                    left: `${sc.xPercent * 100}%`,
                    transform: 'translateX(-50%)',
                    top: topPx,
                    width: `${sc.widthPercent}%`,
                    height: hDp,
                    background: bg,
                    borderRadius: sc.cornerRadiusDp,
                    backdropFilter: sc.blurRadiusDp > 0 ? `blur(${sc.blurRadiusDp / 2}px)` : undefined,
                    outline: isSel ? '2px dashed #38bdf8' : undefined,
                    cursor: 'pointer',
                    zIndex: 1,
                  }}
                />
              );
            })}

          {/* Simulated Android Status Bar */}
          {config.showStatusBarInPlayer && (
            <div
              style={{
                position: 'absolute',
                top: 0,
                left: 0,
                right: 0,
                height: device.statusBarTopDp,
                background: config.transparentStatusBarInLandscape
                  ? 'transparent'
                  : 'rgba(0, 0, 0, 0.55)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                padding: `0 ${Math.max(18, device.cutoutLeftDp)}px`,
                fontSize: 10,
                fontWeight: 600,
                color: 'rgba(255,255,255,0.85)',
                pointerEvents: 'none',
                zIndex: 35,
              }}
            >
              <span>11:16</span>
              <span>5G · 88%</span>
            </div>
          )}

          {/* Simulated Android Side Navigation Bar (Landscape 3-Button) */}
          {config.showNavBarInPlayer && (
            <div
              style={{
                position: 'absolute',
                top: 0,
                bottom: 0,
                right: 0,
                width: 40,
                background: config.transparentNavBarInLandscape
                  ? 'transparent'
                  : 'rgba(0, 0, 0, 0.72)',
                borderLeft: config.transparentNavBarInLandscape
                  ? '1px dashed rgba(255, 204, 0, 0.35)'
                  : '1px solid rgba(255, 255, 255, 0.10)',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                justifyContent: 'space-evenly',
                padding: '36px 0',
                pointerEvents: 'none',
                zIndex: 35,
              }}
            >
              <div style={{ width: 11, height: 11, borderRadius: 2, border: '1.5px solid rgba(255,255,255,0.75)' }} />
              <div style={{ width: 12, height: 12, borderRadius: '50%', border: '1.5px solid rgba(255,255,255,0.75)' }} />
              <div style={{ width: 0, height: 0, borderTop: '6px solid transparent', borderBottom: '6px solid transparent', borderRight: '10px solid rgba(255,255,255,0.75)' }} />
            </div>
          )}

          {/* Absolute Physical Center Crosshair (50% X, 50% Y) */}
          {showCenterGuides && (
            <div style={{ position: 'absolute', inset: 0, pointerEvents: 'none', zIndex: 41 }}>
              <div
                style={{
                  position: 'absolute',
                  left: '50%',
                  top: 0,
                  bottom: 0,
                  width: 0,
                  borderLeft: '1px dashed rgba(34, 211, 238, 0.55)',
                }}
              />
              <div
                style={{
                  position: 'absolute',
                  top: '50%',
                  left: 0,
                  right: 0,
                  height: 0,
                  borderTop: '1px dashed rgba(34, 211, 238, 0.55)',
                }}
              />
              <div
                style={{
                  position: 'absolute',
                  left: '50%',
                  top: '50%',
                  transform: 'translate(-50%, -50%)',
                  width: 7,
                  height: 7,
                  borderRadius: '50%',
                  background: 'rgba(34, 211, 238, 0.9)',
                  boxShadow: '0 0 6px rgba(34, 211, 238, 0.8)',
                }}
              />
            </div>
          )}

          {/* Safe Area Guides */}
          {showSafeGuides && (
            <div style={{ position: 'absolute', inset: 0, pointerEvents: 'none', zIndex: 40 }}>
              {device.cutoutLeftDp > 0 && (
                <div
                  style={{
                    position: 'absolute',
                    left: 14,
                    top: '50%',
                    transform: 'translateY(-50%)',
                    width: 14,
                    height: 14,
                    borderRadius: '50%',
                    background: '#000',
                    border: '1px solid rgba(255,255,255,0.25)',
                  }}
                />
              )}
              <div
                style={{
                  position: 'absolute',
                  left: device.cutoutLeftDp,
                  right: config.showNavBarInPlayer ? 42 : 12,
                  top: config.showStatusBarInPlayer ? device.statusBarTopDp : 8,
                  bottom: 8,
                  border: '1px dashed rgba(56, 189, 248, 0.25)',
                  borderRadius: 10,
                }}
              />
            </div>
          )}

          {/* Sections */}
          {config.sections.map((sec) => {
            const isSecSel = selection?.kind === 'section' && selection.sectionId === sec.id;
            const isDragTarget = dragOver?.sectionId === sec.id;
            const insertIdx = isDragTarget ? dragOver.insertIndex : -1;
            const isEdge = sec.boundsMode === StudioBoundsMode.EDGE_TO_EDGE;
            const padLeft = isEdge ? 0 : Math.max(16, device.cutoutLeftDp);
            const padRight = isEdge ? 0 : config.showNavBarInPlayer ? 46 : 16;
            const availWidth = device.widthDp - padLeft - padRight;
            const isVert = sec.orientation === 'vertical';
            const rawTopPx = sec.yPercent * device.heightDp + sec.yOffsetDp;
            // Clamp visually inside the web canvas frame so negative/over-1.0 yPercent presets (e.g. Pill YouTube) stay visible
            const topPx = isVert
              ? rawTopPx
              : Math.min(device.heightDp - 24, Math.max(28, rawTopPx));

            const insertionBar = (key: string) => (
              <div
                key={key}
                style={{
                  width: isVert ? 28 : 3,
                  height: isVert ? 3 : 30,
                  borderRadius: 99,
                  background: '#38bdf8',
                  boxShadow: '0 0 8px #38bdf8',
                  flexShrink: 0,
                  pointerEvents: 'none',
                }}
              />
            );

            const availSpan = isVert ? device.heightDp - 32 : availWidth;
            type Compartment = {
              startDp: number;
              endDp: number;
              startTokenIdx: number;
              endTokenIdx: number; // exclusive (the stopper index, or sec.tokens.length)
              items: Array<{ tok: StudioToken; idx: number }>;
            };
            const compartments: Compartment[] = [];
            const stoppers: Array<{ tok: StudioToken; idx: number; offsetDp: number }> = [];
            let curStartDp = 0;
            let curStartIdx = 0;
            let curItems: Array<{ tok: StudioToken; idx: number }> = [];

            const sectionStoppers = sec.tokens.filter(
              (t) => t.type === StudioTokenType.STOPPER || t.type === StudioTokenType.RIGID_STOPPER
            );
            const clampedOffsets = clampStopperOffsetsDp(
              sectionStoppers,
              sec.tokens,
              availSpan,
              null,
              sec.itemSpacingDp,
              isVert
            );
            let stopperCursor = 0;

            sec.tokens.forEach((tok, idx) => {
              if (tok.type === StudioTokenType.STOPPER || tok.type === StudioTokenType.RIGID_STOPPER) {
                const offsetDp = clampedOffsets[stopperCursor++] ?? resolveStopperOffsetDp(tok, availSpan);
                compartments.push({
                  startDp: curStartDp,
                  endDp: Math.max(curStartDp, offsetDp),
                  startTokenIdx: curStartIdx,
                  endTokenIdx: idx,
                  items: curItems,
                });
                stoppers.push({ tok, idx, offsetDp });
                curStartDp = offsetDp;
                curStartIdx = idx + 1;
                curItems = [];
              } else {
                curItems.push({ tok, idx });
              }
            });
            compartments.push({
              startDp: curStartDp,
              endDp: availSpan,
              startTokenIdx: curStartIdx,
              endTokenIdx: sec.tokens.length,
              items: curItems,
            });

            const hasStoppers = stoppers.length > 0;

            return (
              <div
                key={sec.id}
                onClick={(e) => {
                  e.stopPropagation();
                  onSelect({ kind: 'section', sectionId: sec.id });
                }}
                onDragOver={(e) => {
                  if (!activeDrag) return;
                  e.preventDefault();
                  e.stopPropagation();
                  e.dataTransfer.dropEffect = activeDrag.kind === 'catalog-token' ? 'copy' : 'move';
                  const items = Array.from(
                    e.currentTarget.querySelectorAll<HTMLElement>('[data-token-index]')
                  ).sort((a, b) => Number(a.dataset.tokenIndex) - Number(b.dataset.tokenIndex));
                  let computedIdx = sec.tokens.length;
                  for (const item of items) {
                    const rect = item.getBoundingClientRect();
                    const mid = isVert ? rect.top + rect.height / 2 : rect.left + rect.width / 2;
                    const pointer = isVert ? e.clientY : e.clientX;
                    if (pointer < mid) {
                      const parsed = Number(item.dataset.tokenIndex);
                      if (!Number.isNaN(parsed)) {
                        computedIdx = parsed;
                        break;
                      }
                    }
                  }
                  setDragOver({ sectionId: sec.id, insertIndex: computedIdx });
                }}
                onDrop={(e) => {
                  if (!activeDrag) return;
                  e.preventDefault();
                  e.stopPropagation();
                  const idxToUse = dragOver?.sectionId === sec.id ? dragOver.insertIndex : sec.tokens.length;
                  setDragOver(null);
                  onDropToken(sec.id, idxToUse);
                }}
                style={{
                  position: 'absolute',
                  left: isVert ? `${sec.xPercent * 100}%` : padLeft,
                  width: isVert ? 40 : availWidth,
                  height: isVert ? (hasStoppers ? availSpan : 'auto') : hasStoppers ? 36 : 'auto',
                  minHeight: 36,
                  top: isVert && hasStoppers ? 16 : topPx,
                  transform: isVert ? (hasStoppers ? 'translateX(-50%)' : 'translate(-50%, -50%)') : 'translateY(-50%)',
                  display: hasStoppers ? 'block' : 'flex',
                  flexDirection: isVert ? 'column' : 'row',
                  alignItems: 'center',
                  gap: sec.itemSpacingDp,
                  zIndex: Math.max(5, Math.round(sec.zIndex) + 5),
                  outline: isDragTarget
                    ? '1.5px solid #38bdf8'
                    : isSecSel
                    ? '1px dashed #38bdf8'
                    : '1px solid transparent',
                  background: isDragTarget ? 'rgba(56, 189, 248, 0.08)' : undefined,
                  borderRadius: 8,
                  padding: hasStoppers ? 0 : 3,
                  cursor: 'pointer',
                }}
              >
                {!hasStoppers ? (
                  <>
                    {sec.tokens.map((tok, idx) => (
                      <React.Fragment key={`${tok.id}_${idx}`}>
                        {isDragTarget && insertIdx === idx && insertionBar(`bar_${idx}`)}
                        {renderToken(sec, tok, idx, availWidth)}
                      </React.Fragment>
                    ))}
                    {isDragTarget && insertIdx >= sec.tokens.length && insertionBar('bar_end')}
                  </>
                ) : (
                  <>
                    {compartments.map((comp, cIdx) => {
                      const span = Math.max(0, comp.endDp - comp.startDp);
                      const showEndBar =
                        isDragTarget &&
                        insertIdx >= comp.startTokenIdx &&
                        insertIdx <= comp.endTokenIdx &&
                        (comp.items.length === 0 || insertIdx === comp.endTokenIdx);

                      return (
                        <div
                          key={`comp_${cIdx}`}
                          style={{
                            position: 'absolute',
                            left: isVert ? 0 : comp.startDp,
                            top: isVert ? comp.startDp : 0,
                            width: isVert ? '100%' : span,
                            height: isVert ? span : '100%',
                            display: 'flex',
                            flexDirection: isVert ? 'column' : 'row',
                            alignItems: 'center',
                            gap: sec.itemSpacingDp,
                            padding: '0 4px',
                            overflow: 'visible',
                          }}
                        >
                          {comp.items.map(({ tok, idx }) => (
                            <React.Fragment key={`${tok.id}_${idx}`}>
                              {isDragTarget && insertIdx === idx && insertionBar(`bar_${idx}`)}
                              {renderToken(sec, tok, idx, availWidth)}
                            </React.Fragment>
                          ))}
                          {showEndBar && insertionBar(`bar_comp_end_${cIdx}`)}
                        </div>
                      );
                    })}
                    {stoppers.map(({ tok, idx, offsetDp }) => renderToken(sec, tok, idx, availSpan, offsetDp))}
                  </>
                )}
              </div>
            );
          })}

          {/* Live Subtitle Preview */}
          {showSubtitles && config.subtitlesEnabledByDefault && (
            <div
              style={{
                position: 'absolute',
                left:
                  config.subtitleAlignment === 'left'
                    ? 36
                    : config.subtitleAlignment === 'right'
                    ? undefined
                    : '50%',
                right: config.subtitleAlignment === 'right' ? 36 : undefined,
                transform: config.subtitleAlignment === 'center' ? 'translateX(-50%)' : undefined,
                bottom:
                  (config.liftSubtitlesAboveControls ? config.subtitleManualLiftAmount : 0) +
                  config.subtitleMarginY * 0.6,
                padding: config.subtitleBoxStyle === 'none' ? 0 : '4px 14px',
                borderRadius:
                  config.subtitleBoxStyle === 'pill'
                    ? `${config.subtitlePillRadiusPercent}px`
                    : config.subtitleBoxStyle === 'box'
                    ? 4
                    : 0,
                background:
                  config.subtitleBoxStyle === 'none'
                    ? 'transparent'
                    : `rgba(0,0,0,${config.subtitleBackgroundOpacity / 100})`,
                color: config.subtitleTextColor || '#FFFFFF',
                fontSize: Math.max(11, Math.round(config.subtitleFontSize * 0.42 * config.subtitleScale)),
                fontWeight: config.subtitleBold ? 700 : 500,
                textShadow: config.subtitleShadowEnabled ? '0 1px 4px rgba(0,0,0,0.9)' : undefined,
                pointerEvents: 'none',
                zIndex: 25,
                whiteSpace: 'nowrap',
              }}
            >
              Sample subtitle line — FreedomPlayer
            </div>
          )}
        </div>
      </div>
    </main>
  );
};
