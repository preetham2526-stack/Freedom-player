import React from 'react';
import { ArrowDown, ArrowUp, Plus, Trash2 } from 'lucide-react';
import { ACTION_ID_OPTIONS } from '../model/studioConstants';
import { toHtmlColorInput } from '../model/studioMath';

export const SectionGroup: React.FC<{ title: string; children: React.ReactNode }> = ({
  title,
  children,
}) => (
  <div
    style={{
      border: '1px solid var(--border-subtle)',
      borderRadius: 8,
      padding: 10,
      background: 'var(--bg-surface)',
      display: 'flex',
      flexDirection: 'column',
      gap: 8,
    }}
  >
    <div
      style={{
        fontSize: 11,
        fontWeight: 700,
        textTransform: 'uppercase',
        letterSpacing: 0.6,
        color: 'var(--accent)',
      }}
    >
      {title}
    </div>
    {children}
  </div>
);

export const FieldRow: React.FC<{ label: string; children: React.ReactNode }> = ({
  label,
  children,
}) => (
  <div style={{ display: 'flex', flexDirection: 'column', gap: 3 }}>
    <label style={{ fontSize: 11, color: 'var(--text-secondary)' }}>{label}</label>
    {children}
  </div>
);

export const ToggleField: React.FC<{
  label: string;
  checked: boolean;
  onChange: (val: boolean) => void;
}> = ({ label, checked, onChange }) => (
  <label
    style={{
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 8,
      cursor: 'pointer',
      padding: '2px 0',
    }}
  >
    <span style={{ fontSize: 12, color: 'var(--text-primary)' }}>{label}</span>
    <input
      type="checkbox"
      checked={checked}
      onChange={(e) => onChange(e.target.checked)}
      style={{ accentColor: 'var(--accent)', width: 15, height: 15 }}
    />
  </label>
);

export const SliderField: React.FC<{
  label: string;
  value: number;
  min: number;
  max: number;
  step?: number;
  suffix?: string;
  onChange: (val: number) => void;
}> = ({ label, value, min, max, step = 1, suffix = '', onChange }) => (
  <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11 }}>
      <span style={{ color: 'var(--text-secondary)' }}>{label}</span>
      <span style={{ color: 'var(--text-primary)', fontWeight: 600 }}>
        {Number.isInteger(step) ? Math.round(value) : value.toFixed(2)}
        {suffix}
      </span>
    </div>
    <input
      type="range"
      min={min}
      max={max}
      step={step}
      value={value}
      onChange={(e) => onChange(parseFloat(e.target.value))}
      style={{ width: '100%', accentColor: 'var(--accent)' }}
    />
  </div>
);

export const SelectField: React.FC<{
  label: string;
  value: string;
  options: ReadonlyArray<{ id: string; label: string }>;
  onChange: (val: string) => void;
}> = ({ label, value, options, onChange }) => (
  <FieldRow label={label}>
    <select className="studio-input" value={value} onChange={(e) => onChange(e.target.value)}>
      {options.map((o) => (
        <option key={o.id} value={o.id}>
          {o.label}
        </option>
      ))}
    </select>
  </FieldRow>
);

export const ColorField: React.FC<{
  label: string;
  value: string | null | undefined;
  fallback?: string;
  allowClear?: boolean;
  onChange: (val: string | null) => void;
}> = ({ label, value, fallback = '#000000', allowClear = false, onChange }) => (
  <FieldRow label={label}>
    <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
      <input
        type="color"
        value={toHtmlColorInput(value, fallback)}
        onChange={(e) => onChange(e.target.value.toUpperCase())}
        style={{ width: 32, height: 28, padding: 0, border: 'none', background: 'transparent', cursor: 'pointer' }}
      />
      <input
        className="studio-input"
        value={value ?? ''}
        placeholder={fallback}
        onChange={(e) => onChange(e.target.value || null)}
      />
      {allowClear && value && (
        <button className="studio-btn" style={{ padding: '4px 7px', fontSize: 11 }} onClick={() => onChange(null)}>
          Auto
        </button>
      )}
    </div>
  </FieldRow>
);

export const TokenIdListEditor: React.FC<{
  label: string;
  ids: string[];
  onChange: (next: string[]) => void;
}> = ({ label, ids, onChange }) => {
  const [pick, setPick] = React.useState(ACTION_ID_OPTIONS[0]?.id ?? 'subtitles');

  const move = (idx: number, dir: -1 | 1) => {
    const target = idx + dir;
    if (target < 0 || target >= ids.length) return;
    const copy = [...ids];
    [copy[idx], copy[target]] = [copy[target], copy[idx]];
    onChange(copy);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
      <span style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 600 }}>{label}</span>
      <div style={{ display: 'flex', gap: 4 }}>
        <select className="studio-input" value={pick} onChange={(e) => setPick(e.target.value)}>
          {ACTION_ID_OPTIONS.map((a) => (
            <option key={a.id} value={a.id}>
              {a.label} ({a.id})
            </option>
          ))}
        </select>
        <button
          className="studio-btn"
          style={{ padding: '4px 8px', flexShrink: 0 }}
          onClick={() => onChange([...ids, pick])}
        >
          <Plus size={12} />
        </button>
      </div>
      {ids.length === 0 ? (
        <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>Empty</div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 3 }}>
          {ids.map((id, idx) => (
            <div
              key={`${id}_${idx}`}
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 4,
                padding: '3px 6px',
                borderRadius: 5,
                background: 'var(--bg-app)',
                border: '1px solid var(--border-subtle)',
              }}
            >
              <span style={{ flex: 1, fontSize: 11 }}>{id}</span>
              <button className="studio-btn" style={{ padding: 2 }} disabled={idx === 0} onClick={() => move(idx, -1)}>
                <ArrowUp size={10} />
              </button>
              <button className="studio-btn" style={{ padding: 2 }} disabled={idx === ids.length - 1} onClick={() => move(idx, 1)}>
                <ArrowDown size={10} />
              </button>
              <button
                className="studio-btn studio-btn-danger"
                style={{ padding: 2 }}
                onClick={() => onChange(ids.filter((_, i) => i !== idx))}
              >
                <Trash2 size={10} />
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
