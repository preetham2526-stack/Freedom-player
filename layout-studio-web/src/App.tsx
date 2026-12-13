import { useState } from 'react';
import {
  ArrowLeftRight,
  Palette,
  Redo2,
  SlidersHorizontal,
  Sparkles,
  Undo2,
  Wrench,
} from 'lucide-react';
import type {
  NamedStudioPreset,
  StudioLayoutConfig,
  StudioScrim,
  StudioSection,
  StudioToken,
} from './model/studioTypes';
import {
  BUNDLED_FACTORY_PRESETS,
  createDefaultScrim,
  createDefaultSection,
  createTokenFromCatalog,
} from './model/studioDefaults';
import { withEnforcedIndestructibles } from './model/studioCodec';
import { LeftPane, type DragPayload, type SelectionTarget } from './components/LeftPane';
import { PlayerCanvas } from './components/PlayerCanvas';
import { ElementInspector } from './components/ElementInspector';
import {
  ExperienceInspector,
  ThemeInspector,
} from './components/ThemeAndExperienceInspectors';
import { TransferModal } from './components/TransferModal';

type InspectorTab = 'element' | 'theme' | 'experience';

export function App() {
  const initialPreset = BUNDLED_FACTORY_PRESETS[0].preset;
  const [presetName, setPresetName] = useState(initialPreset.name);
  const [config, setConfig] = useState<StudioLayoutConfig>(() =>
    withEnforcedIndestructibles(initialPreset.config)
  );
  const [history, setHistory] = useState<StudioLayoutConfig[]>([]);
  const [future, setFuture] = useState<StudioLayoutConfig[]>([]);
  const [selection, setSelection] = useState<SelectionTarget>(
    initialPreset.config.sections[0]
      ? { kind: 'section', sectionId: initialPreset.config.sections[0].id }
      : null
  );
  const [inspectorTab, setInspectorTab] = useState<InspectorTab>('element');
  const [showTransfer, setShowTransfer] = useState(false);
  const [activeDrag, setActiveDrag] = useState<DragPayload>(null);

  const commitConfig = (updater: (prev: StudioLayoutConfig) => StudioLayoutConfig) => {
    setConfig((prev) => {
      const next = updater(prev);
      setHistory((h) => [...h.slice(-29), prev]);
      setFuture([]);
      return next;
    });
  };

  const handleUndo = () => {
    if (history.length === 0) return;
    const previous = history[history.length - 1];
    setHistory((h) => h.slice(0, -1));
    setFuture((f) => [config, ...f]);
    setConfig(previous);
  };

  const handleRedo = () => {
    if (future.length === 0) return;
    const next = future[0];
    setFuture((f) => f.slice(1));
    setHistory((h) => [...h, config]);
    setConfig(next);
  };

  const handleLoadTemplate = (templateId: string) => {
    const found = BUNDLED_FACTORY_PRESETS.find((t) => t.id === templateId);
    if (!found) return;
    const normalized = withEnforcedIndestructibles(found.preset.config);
    setPresetName(found.preset.name);
    setHistory((h) => [...h.slice(-29), config]);
    setFuture([]);
    setConfig(normalized);
    setSelection(
      normalized.sections[0]
        ? { kind: 'section', sectionId: normalized.sections[0].id }
        : null
    );
  };

  const handleSelect = (sel: SelectionTarget) => {
    setSelection(sel);
    if (sel) setInspectorTab('element');
  };

  const handleImportPreset = (imported: NamedStudioPreset) => {
    setPresetName(imported.name);
    setHistory((h) => [...h.slice(-29), config]);
    setFuture([]);
    setConfig(imported.config);
    setSelection(
      imported.config.sections[0]
        ? { kind: 'section', sectionId: imported.config.sections[0].id }
        : null
    );
  };

  const handleDropToken = (targetSectionId: string, insertIndex: number) => {
    const drag = activeDrag;
    setActiveDrag(null);
    if (!drag) return;

    if (drag.kind === 'catalog-token') {
      const tok = createTokenFromCatalog(drag.catalogId);
      let finalIdx = insertIndex;
      commitConfig((prev) => ({
        ...prev,
        sections: prev.sections.map((s) => {
          if (s.id !== targetSectionId) return s;
          const clamped = Math.max(0, Math.min(insertIndex, s.tokens.length));
          finalIdx = clamped;
          const copy = [...s.tokens];
          copy.splice(clamped, 0, tok);
          return { ...s, tokens: copy };
        }),
      }));
      handleSelect({ kind: 'token', sectionId: targetSectionId, tokenIndex: finalIdx });
      return;
    }

    // Move existing token (within same section or across sections)
    const { sectionId: srcSectionId, tokenIndex: srcIdx } = drag;
    let finalIdx = insertIndex;
    commitConfig((prev) => {
      const srcSection = prev.sections.find((s) => s.id === srcSectionId);
      const movingToken = srcSection?.tokens[srcIdx];
      if (!movingToken) return prev;

      if (srcSectionId === targetSectionId) {
        const copy = [...srcSection.tokens];
        copy.splice(srcIdx, 1);
        const adjusted = Math.max(
          0,
          Math.min(insertIndex > srcIdx ? insertIndex - 1 : insertIndex, copy.length)
        );
        finalIdx = adjusted;
        copy.splice(adjusted, 0, movingToken);
        return {
          ...prev,
          sections: prev.sections.map((s) =>
            s.id === srcSectionId ? { ...s, tokens: copy } : s
          ),
        };
      }

      return {
        ...prev,
        sections: prev.sections.map((s) => {
          if (s.id === srcSectionId) {
            return { ...s, tokens: s.tokens.filter((_, i) => i !== srcIdx) };
          }
          if (s.id === targetSectionId) {
            const copy = [...s.tokens];
            const clamped = Math.max(0, Math.min(insertIndex, copy.length));
            finalIdx = clamped;
            copy.splice(clamped, 0, movingToken);
            return { ...s, tokens: copy };
          }
          return s;
        }),
      };
    });
    handleSelect({ kind: 'token', sectionId: targetSectionId, tokenIndex: finalIdx });
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', width: '100vw', height: '100vh' }}>
      {/* Top Bar */}
      <header
        style={{
          height: 52,
          background: 'var(--bg-panel)',
          borderBottom: '1px solid var(--border-subtle)',
          display: 'flex',
          alignItems: 'center',
          padding: '0 14px',
          gap: 12,
          flexShrink: 0,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Sparkles size={18} color="var(--accent)" />
          <span style={{ fontWeight: 700, fontSize: 14 }}>FreedomPlayer</span>
          <span style={{ fontSize: 11, color: 'var(--accent)', background: 'var(--accent-soft)', padding: '2px 7px', borderRadius: 99, fontWeight: 600 }}>
            Web Layout Studio
          </span>
        </div>

        <input
          className="studio-input"
          style={{ width: 200, fontWeight: 600 }}
          value={presetName}
          onChange={(e) => setPresetName(e.target.value)}
          placeholder="Preset Name"
        />

        <select
          className="studio-input"
          style={{ width: 170 }}
          value=""
          onChange={(e) => e.target.value && handleLoadTemplate(e.target.value)}
        >
          <option value="" disabled>
            Load Template...
          </option>
          {BUNDLED_FACTORY_PRESETS.map((t) => (
            <option key={t.id} value={t.id}>
              {t.name}
            </option>
          ))}
        </select>

        <div style={{ display: 'flex', gap: 4 }}>
          <button className="studio-btn" disabled={history.length === 0} onClick={handleUndo} title="Undo">
            <Undo2 size={14} />
          </button>
          <button className="studio-btn" disabled={future.length === 0} onClick={handleRedo} title="Redo">
            <Redo2 size={14} />
          </button>
        </div>

        <div style={{ flex: 1 }} />

        <button className="studio-btn studio-btn-primary" onClick={() => setShowTransfer(true)}>
          <ArrowLeftRight size={14} /> Export / Import
        </button>
      </header>

      {/* 3-Pane Studio */}
      <div style={{ flex: 1, display: 'flex', overflow: 'hidden' }}>
        <LeftPane
          config={config}
          selection={selection}
          onSelect={handleSelect}
          onDragStartPayload={setActiveDrag}
          onDragEndPayload={() => setActiveDrag(null)}
          onAddSection={() => {
            const sec = createDefaultSection({ title: `Section ${config.sections.length + 1}` });
            commitConfig((prev) => ({ ...prev, sections: [...prev.sections, sec] }));
            handleSelect({ kind: 'section', sectionId: sec.id });
          }}
          onDeleteSection={(sectionId) => {
            commitConfig((prev) => ({
              ...prev,
              sections: prev.sections.filter((s) => s.id !== sectionId),
            }));
            setSelection(null);
          }}
          onMoveSection={(sectionId, dir) => {
            commitConfig((prev) => {
              const idx = prev.sections.findIndex((s) => s.id === sectionId);
              const target = idx + dir;
              if (idx < 0 || target < 0 || target >= prev.sections.length) return prev;
              const copy = [...prev.sections];
              [copy[idx], copy[target]] = [copy[target], copy[idx]];
              return { ...prev, sections: copy };
            });
          }}
          onAddScrim={() => {
            const sc = createDefaultScrim({ name: `Scrim ${config.scrims.length + 1}` });
            commitConfig((prev) => ({ ...prev, scrims: [...prev.scrims, sc] }));
            handleSelect({ kind: 'scrim', scrimId: sc.id });
          }}
          onDeleteScrim={(scrimId) => {
            commitConfig((prev) => ({
              ...prev,
              scrims: prev.scrims.filter((s) => s.id !== scrimId),
            }));
            setSelection(null);
          }}
          onAddTokenToSection={(sectionId, catalogId) => {
            const tok = createTokenFromCatalog(catalogId);
            let newIdx = 0;
            commitConfig((prev) => ({
              ...prev,
              sections: prev.sections.map((s) => {
                if (s.id !== sectionId) return s;
                newIdx = s.tokens.length;
                return { ...s, tokens: [...s.tokens, tok] };
              }),
            }));
            handleSelect({ kind: 'token', sectionId, tokenIndex: newIdx });
          }}
          onMoveToken={(sectionId, index, dir) => {
            const target = index + dir;
            commitConfig((prev) => ({
              ...prev,
              sections: prev.sections.map((s) => {
                if (s.id !== sectionId) return s;
                if (target < 0 || target >= s.tokens.length) return s;
                const copy = [...s.tokens];
                [copy[index], copy[target]] = [copy[target], copy[index]];
                return { ...s, tokens: copy };
              }),
            }));
            setSelection({ kind: 'token', sectionId, tokenIndex: target });
          }}
          onDuplicateToken={(sectionId, index) => {
            commitConfig((prev) => ({
              ...prev,
              sections: prev.sections.map((s) => {
                if (s.id !== sectionId) return s;
                const orig = s.tokens[index];
                if (!orig) return s;
                const dup: StudioToken = {
                  ...orig,
                  id: `${orig.id}_copy_${Date.now().toString(36)}`,
                };
                const copy = [...s.tokens];
                copy.splice(index + 1, 0, dup);
                return { ...s, tokens: copy };
              }),
            }));
          }}
          onDeleteToken={(sectionId, index) => {
            commitConfig((prev) => ({
              ...prev,
              sections: prev.sections.map((s) =>
                s.id === sectionId
                  ? { ...s, tokens: s.tokens.filter((_, i) => i !== index) }
                  : s
              ),
            }));
            setSelection({ kind: 'section', sectionId });
          }}
        />

        <PlayerCanvas
          config={config}
          selection={selection}
          activeDrag={activeDrag}
          onSelect={handleSelect}
          onDragStartPayload={setActiveDrag}
          onDragEndPayload={() => setActiveDrag(null)}
          onDropToken={handleDropToken}
        />

        {/* Right Inspector */}
        <aside
          style={{
            width: 340,
            minWidth: 310,
            background: 'var(--bg-panel)',
            borderLeft: '1px solid var(--border-subtle)',
            display: 'flex',
            flexDirection: 'column',
            height: '100%',
          }}
        >
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: '1fr 1fr 1fr',
              gap: 4,
              padding: 6,
              borderBottom: '1px solid var(--border-subtle)',
            }}
          >
            <button
              className={`studio-btn ${inspectorTab === 'element' ? 'studio-btn-primary' : ''}`}
              style={{ fontSize: 11, padding: '6px 4px' }}
              onClick={() => setInspectorTab('element')}
            >
              <Wrench size={12} /> Element
            </button>
            <button
              className={`studio-btn ${inspectorTab === 'theme' ? 'studio-btn-primary' : ''}`}
              style={{ fontSize: 11, padding: '6px 4px' }}
              onClick={() => setInspectorTab('theme')}
            >
              <Palette size={12} /> Theme
            </button>
            <button
              className={`studio-btn ${inspectorTab === 'experience' ? 'studio-btn-primary' : ''}`}
              style={{ fontSize: 11, padding: '6px 4px' }}
              onClick={() => setInspectorTab('experience')}
            >
              <SlidersHorizontal size={12} /> Experience
            </button>
          </div>

          <div style={{ flex: 1, overflowY: 'auto', padding: 10 }}>
            {inspectorTab === 'element' && (
              <ElementInspector
                config={config}
                selection={selection}
                onSelectSection={(sectionId) =>
                  handleSelect({ kind: 'section', sectionId })
                }
                onUpdateSection={(sectionId, patch: Partial<StudioSection>) =>
                  commitConfig((prev) => ({
                    ...prev,
                    sections: prev.sections.map((s) =>
                      s.id === sectionId ? { ...s, ...patch } : s
                    ),
                  }))
                }
                onUpdateToken={(sectionId, tokenIndex, patch: Partial<StudioToken>) =>
                  commitConfig((prev) => ({
                    ...prev,
                    sections: prev.sections.map((s) =>
                      s.id === sectionId
                        ? {
                            ...s,
                            tokens: s.tokens.map((t, i) =>
                              i === tokenIndex ? { ...t, ...patch } : t
                            ),
                          }
                        : s
                    ),
                  }))
                }
                onUpdateScrim={(scrimId, patch: Partial<StudioScrim>) =>
                  commitConfig((prev) => ({
                    ...prev,
                    scrims: prev.scrims.map((sc) =>
                      sc.id === scrimId ? { ...sc, ...patch } : sc
                    ),
                  }))
                }
              />
            )}
            {inspectorTab === 'theme' && (
              <ThemeInspector
                config={config}
                onChange={(patch) => commitConfig((prev) => ({ ...prev, ...patch }))}
              />
            )}
            {inspectorTab === 'experience' && (
              <ExperienceInspector
                config={config}
                onChange={(patch) => commitConfig((prev) => ({ ...prev, ...patch }))}
              />
            )}
          </div>
        </aside>
      </div>

      {showTransfer && (
        <TransferModal
          preset={{ name: presetName, config, createdAtMs: Date.now() }}
          onImportPreset={handleImportPreset}
          onClose={() => setShowTransfer(false)}
        />
      )}
    </div>
  );
}

export default App;
