import React, { useMemo, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Copy,
  Layers,
  Plus,
  Search,
  Sparkles,
  Trash2,
} from 'lucide-react';
import type { StudioLayoutConfig, StudioScrim, StudioSection, StudioToken } from '../model/studioTypes';
import { STUDIO_CATALOG } from '../model/studioConstants';
import { getCanonicalId } from '../model/studioMath';
import { TokenIcon } from './TokenIcon';

export type SelectionTarget =
  | { kind: 'section'; sectionId: string }
  | { kind: 'token'; sectionId: string; tokenIndex: number }
  | { kind: 'scrim'; scrimId: string }
  | null;

export type DragPayload =
  | { kind: 'existing-token'; sectionId: string; tokenIndex: number }
  | { kind: 'catalog-token'; catalogId: string }
  | null;

interface LeftPaneProps {
  config: StudioLayoutConfig;
  selection: SelectionTarget;
  onSelect: (sel: SelectionTarget) => void;
  onDragStartPayload: (payload: DragPayload) => void;
  onDragEndPayload: () => void;
  onAddSection: () => void;
  onDeleteSection: (sectionId: string) => void;
  onMoveSection: (sectionId: string, dir: -1 | 1) => void;
  onAddScrim: () => void;
  onDeleteScrim: (scrimId: string) => void;
  onAddTokenToSection: (sectionId: string, catalogId: string) => void;
  onMoveToken: (sectionId: string, index: number, dir: -1 | 1) => void;
  onDuplicateToken: (sectionId: string, index: number) => void;
  onDeleteToken: (sectionId: string, index: number) => void;
}

export const LeftPane: React.FC<LeftPaneProps> = ({
  config,
  selection,
  onSelect,
  onDragStartPayload,
  onDragEndPayload,
  onAddSection,
  onDeleteSection,
  onMoveSection,
  onAddScrim,
  onDeleteScrim,
  onAddTokenToSection,
  onMoveToken,
  onDuplicateToken,
  onDeleteToken,
}) => {
  const [tab, setTab] = useState<'layers' | 'catalog'>('layers');
  const [search, setSearch] = useState('');
  const [catFilter, setCatFilter] = useState<string>('All');

  const activeSectionId =
    selection?.kind === 'section' || selection?.kind === 'token'
      ? selection.sectionId
      : config.sections[0]?.id ?? null;

  const activeSection: StudioSection | undefined = config.sections.find(
    (s) => s.id === activeSectionId
  );

  const filteredCatalog = useMemo(() => {
    const q = search.trim().toLowerCase();
    return STUDIO_CATALOG.filter((item) => {
      if (catFilter !== 'All' && item.category !== catFilter) return false;
      if (!q) return true;
      return item.label.toLowerCase().includes(q) || item.id.toLowerCase().includes(q);
    });
  }, [search, catFilter]);

  return (
    <aside
      style={{
        width: 290,
        minWidth: 260,
        background: 'var(--bg-panel)',
        borderRight: '1px solid var(--border-subtle)',
        display: 'flex',
        flexDirection: 'column',
        height: '100%',
      }}
    >
      {/* Pane Tabs */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: '1fr 1fr',
          borderBottom: '1px solid var(--border-subtle)',
          padding: 6,
          gap: 6,
        }}
      >
        <button
          className={`studio-btn ${tab === 'layers' ? 'studio-btn-primary' : ''}`}
          onClick={() => setTab('layers')}
        >
          <Layers size={14} /> Layers
        </button>
        <button
          className={`studio-btn ${tab === 'catalog' ? 'studio-btn-primary' : ''}`}
          onClick={() => setTab('catalog')}
        >
          <Sparkles size={14} /> Catalog
        </button>
      </div>

      {tab === 'layers' ? (
        <div style={{ flex: 1, overflowY: 'auto', padding: 10, display: 'flex', flexDirection: 'column', gap: 14 }}>
          {/* Sections */}
          <div>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 6 }}>
              <span style={{ fontSize: 11, fontWeight: 700, textTransform: 'uppercase', color: 'var(--text-secondary)', letterSpacing: 0.6 }}>
                Sections ({config.sections.length})
              </span>
              <button className="studio-btn" style={{ padding: '3px 7px', fontSize: 11 }} onClick={onAddSection}>
                <Plus size={12} /> Add
              </button>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              {config.sections.map((sec, idx) => {
                const isSelected = selection?.kind === 'section' && selection.sectionId === sec.id;
                const isActiveParent = activeSectionId === sec.id;
                return (
                  <div
                    key={sec.id}
                    onClick={() => onSelect({ kind: 'section', sectionId: sec.id })}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 6,
                      padding: '6px 8px',
                      borderRadius: 7,
                      cursor: 'pointer',
                      background: isSelected
                        ? 'var(--accent-soft)'
                        : isActiveParent
                        ? 'var(--bg-surface)'
                        : 'transparent',
                      border: isSelected
                        ? '1px solid var(--accent)'
                        : '1px solid var(--border-subtle)',
                    }}
                  >
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontWeight: 600, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                        {sec.title || sec.id}
                      </div>
                      <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>
                        {sec.orientation === 'vertical' ? 'Vert' : 'Horiz'} · y:{Math.round(sec.yPercent * 100)}% · {sec.tokens.length} items
                      </div>
                    </div>
                    <button
                      className="studio-btn"
                      style={{ padding: 3 }}
                      title="Move Up"
                      disabled={idx === 0}
                      onClick={(e) => {
                        e.stopPropagation();
                        onMoveSection(sec.id, -1);
                      }}
                    >
                      <ArrowUp size={12} />
                    </button>
                    <button
                      className="studio-btn"
                      style={{ padding: 3 }}
                      title="Move Down"
                      disabled={idx === config.sections.length - 1}
                      onClick={(e) => {
                        e.stopPropagation();
                        onMoveSection(sec.id, 1);
                      }}
                    >
                      <ArrowDown size={12} />
                    </button>
                    <button
                      className="studio-btn studio-btn-danger"
                      style={{ padding: 3 }}
                      title="Delete Section"
                      onClick={(e) => {
                        e.stopPropagation();
                        onDeleteSection(sec.id);
                      }}
                    >
                      <Trash2 size={12} />
                    </button>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Active Section Tokens */}
          {activeSection && (
            <div>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 6 }}>
                <span style={{ fontSize: 11, fontWeight: 700, textTransform: 'uppercase', color: 'var(--text-secondary)', letterSpacing: 0.6 }}>
                  Tokens in "{activeSection.title || activeSection.id}"
                </span>
                <button
                  className="studio-btn"
                  style={{ padding: '3px 7px', fontSize: 11 }}
                  onClick={() => setTab('catalog')}
                >
                  <Plus size={12} /> Add Token
                </button>
              </div>
              {activeSection.tokens.length === 0 ? (
                <div style={{ fontSize: 12, color: 'var(--text-muted)', padding: 8, border: '1px dashed var(--border-subtle)', borderRadius: 6 }}>
                  No tokens yet. Switch to Catalog to add buttons, spacers, or sliders.
                </div>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                  {activeSection.tokens.map((tok: StudioToken, idx: number) => {
                    const isSel =
                      selection?.kind === 'token' &&
                      selection.sectionId === activeSection.id &&
                      selection.tokenIndex === idx;
                    const cid = getCanonicalId(tok);
                    return (
                      <div
                        key={`${tok.id}_${idx}`}
                        draggable
                        onDragStart={(e) => {
                          e.dataTransfer.effectAllowed = 'move';
                          e.dataTransfer.setData('text/plain', tok.id);
                          onDragStartPayload({
                            kind: 'existing-token',
                            sectionId: activeSection.id,
                            tokenIndex: idx,
                          });
                        }}
                        onDragEnd={onDragEndPayload}
                        onClick={() =>
                          onSelect({ kind: 'token', sectionId: activeSection.id, tokenIndex: idx })
                        }
                        style={{
                          display: 'flex',
                          alignItems: 'center',
                          gap: 6,
                          padding: '5px 7px',
                          borderRadius: 6,
                          cursor: 'pointer',
                          background: isSel ? 'var(--accent-soft)' : 'var(--bg-surface)',
                          border: isSel ? '1px solid var(--accent)' : '1px solid var(--border-subtle)',
                        }}
                      >
                        <TokenIcon canonicalId={cid} size={14} />
                        <div style={{ flex: 1, minWidth: 0 }}>
                          <div style={{ fontSize: 12, fontWeight: 500, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                            {tok.label || cid}
                          </div>
                          <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>
                            {cid} · {tok.size}
                          </div>
                        </div>
                        <button
                          className="studio-btn"
                          style={{ padding: 2 }}
                          title="Move Earlier"
                          disabled={idx === 0}
                          onClick={(e) => {
                            e.stopPropagation();
                            onMoveToken(activeSection.id, idx, -1);
                          }}
                        >
                          <ArrowUp size={11} />
                        </button>
                        <button
                          className="studio-btn"
                          style={{ padding: 2 }}
                          title="Move Later"
                          disabled={idx === activeSection.tokens.length - 1}
                          onClick={(e) => {
                            e.stopPropagation();
                            onMoveToken(activeSection.id, idx, 1);
                          }}
                        >
                          <ArrowDown size={11} />
                        </button>
                        <button
                          className="studio-btn"
                          style={{ padding: 2 }}
                          title="Duplicate"
                          onClick={(e) => {
                            e.stopPropagation();
                            onDuplicateToken(activeSection.id, idx);
                          }}
                        >
                          <Copy size={11} />
                        </button>
                        <button
                          className="studio-btn studio-btn-danger"
                          style={{ padding: 2 }}
                          title="Delete"
                          onClick={(e) => {
                            e.stopPropagation();
                            onDeleteToken(activeSection.id, idx);
                          }}
                        >
                          <Trash2 size={11} />
                        </button>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          {/* Scrims */}
          <div>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 6 }}>
              <span style={{ fontSize: 11, fontWeight: 700, textTransform: 'uppercase', color: 'var(--text-secondary)', letterSpacing: 0.6 }}>
                Scrims / Shadow Paper ({config.scrims.length})
              </span>
              <button className="studio-btn" style={{ padding: '3px 7px', fontSize: 11 }} onClick={onAddScrim}>
                <Plus size={12} /> Add
              </button>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
              {config.scrims.map((sc: StudioScrim) => {
                const isSel = selection?.kind === 'scrim' && selection.scrimId === sc.id;
                return (
                  <div
                    key={sc.id}
                    onClick={() => onSelect({ kind: 'scrim', scrimId: sc.id })}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 6,
                      padding: '5px 8px',
                      borderRadius: 6,
                      cursor: 'pointer',
                      background: isSel ? 'var(--accent-soft)' : 'var(--bg-surface)',
                      border: isSel ? '1px solid var(--accent)' : '1px solid var(--border-subtle)',
                    }}
                  >
                    <div
                      style={{
                        width: 12,
                        height: 12,
                        borderRadius: 3,
                        background: sc.colorHex,
                        border: '1px solid var(--border-strong)',
                      }}
                    />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontSize: 12, fontWeight: 500, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                        {sc.name || sc.id}
                      </div>
                      <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>
                        {sc.diffusion} · {Math.round(sc.opacity * 100)}%
                      </div>
                    </div>
                    <button
                      className="studio-btn studio-btn-danger"
                      style={{ padding: 2 }}
                      onClick={(e) => {
                        e.stopPropagation();
                        onDeleteScrim(sc.id);
                      }}
                    >
                      <Trash2 size={11} />
                    </button>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      ) : (
        /* Catalog Tab */
        <div style={{ flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden', padding: 10, gap: 8 }}>
          <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
            Adding to: <strong style={{ color: 'var(--accent)' }}>{activeSection?.title || 'None selected'}</strong>
          </div>
          <div style={{ position: 'relative' }}>
            <Search size={13} style={{ position: 'absolute', left: 8, top: 8, color: 'var(--text-muted)' }} />
            <input
              className="studio-input"
              style={{ paddingLeft: 26 }}
              placeholder="Search tokens..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
            {['All', 'Structure', 'Transport', 'Compound', 'Actions'].map((cat) => (
              <button
                key={cat}
                className={`studio-btn ${catFilter === cat ? 'studio-btn-primary' : ''}`}
                style={{ padding: '3px 7px', fontSize: 11 }}
                onClick={() => setCatFilter(cat)}
              >
                {cat}
              </button>
            ))}
          </div>
          <div style={{ flex: 1, overflowY: 'auto', display: 'flex', flexDirection: 'column', gap: 4 }}>
            {filteredCatalog.map((item) => (
              <button
                key={item.id}
                draggable={Boolean(activeSectionId)}
                onDragStart={(e) => {
                  e.dataTransfer.effectAllowed = 'copy';
                  e.dataTransfer.setData('text/plain', item.id);
                  onDragStartPayload({ kind: 'catalog-token', catalogId: item.id });
                }}
                onDragEnd={onDragEndPayload}
                disabled={!activeSectionId}
                onClick={() => activeSectionId && onAddTokenToSection(activeSectionId, item.id)}
                className="studio-btn"
                style={{
                  justifyContent: 'flex-start',
                  padding: '7px 8px',
                  textAlign: 'left',
                  width: '100%',
                }}
              >
                <TokenIcon canonicalId={item.id} size={15} />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontWeight: 500, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    {item.label}
                  </div>
                  <div style={{ fontSize: 10, color: 'var(--text-muted)' }}>
                    {item.category} · {item.id}
                  </div>
                </div>
                <Plus size={13} color="var(--accent)" />
              </button>
            ))}
          </div>
        </div>
      )}
    </aside>
  );
};
