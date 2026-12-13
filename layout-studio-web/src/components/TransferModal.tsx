import React, { useRef, useState } from 'react';
import { Check, Copy, Download, Upload, X } from 'lucide-react';
import type { NamedStudioPreset } from '../model/studioTypes';
import { exportToJson, exportToString, importFromJson, importFromString } from '../model/studioCodec';

interface TransferModalProps {
  preset: NamedStudioPreset;
  onImportPreset: (imported: NamedStudioPreset) => void;
  onClose: () => void;
}

export const TransferModal: React.FC<TransferModalProps> = ({
  preset,
  onImportPreset,
  onClose,
}) => {
  const [pasteInput, setPasteInput] = useState('');
  const [status, setStatus] = useState<{ msg: string; err: boolean } | null>(null);
  const [copiedType, setCopiedType] = useState<'string' | 'json' | null>(null);
  const fileRef = useRef<HTMLInputElement>(null);

  const handleDownloadJson = () => {
    const content = exportToJson(preset);
    const blob = new Blob([content], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const safeName = preset.name.replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 40) || 'layout';
    const a = document.createElement('a');
    a.href = url;
    a.download = `${safeName}.json`;
    a.click();
    URL.revokeObjectURL(url);
    setStatus({ msg: `Downloaded ${safeName}.json — import in FreedomPlayer via Transfer & Share Layout.`, err: false });
  };

  const handleCopy = async (kind: 'string' | 'json') => {
    const text = kind === 'string' ? exportToString(preset) : exportToJson(preset);
    await navigator.clipboard.writeText(text);
    setCopiedType(kind);
    setTimeout(() => setCopiedType(null), 2000);
    setStatus({
      msg:
        kind === 'string'
          ? 'Copied FPLAYER-LAYOUT:v1:... string to clipboard!'
          : 'Copied raw JSON to clipboard!',
      err: false,
    });
  };

  const handleFilePick = async (file: File | undefined) => {
    if (!file) return;
    const text = await file.text();
    const parsed = importFromJson(text) ?? importFromString(text);
    if (!parsed) {
      setStatus({ msg: 'Invalid layout file format.', err: true });
      return;
    }
    onImportPreset(parsed);
    onClose();
  };

  const handlePasteImport = () => {
    const parsed = importFromString(pasteInput) ?? importFromJson(pasteInput);
    if (!parsed) {
      setStatus({ msg: 'Could not parse FPLAYER-LAYOUT:v1: string or JSON.', err: true });
      return;
    }
    onImportPreset(parsed);
    onClose();
  };

  return (
    <div
      onClick={onClose}
      style={{
        position: 'fixed',
        inset: 0,
        background: 'rgba(0,0,0,0.68)',
        backdropFilter: 'blur(6px)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 100,
      }}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        style={{
          width: 520,
          maxWidth: '92vw',
          background: 'var(--bg-panel)',
          border: '1px solid var(--border-strong)',
          borderRadius: 16,
          padding: 20,
          display: 'flex',
          flexDirection: 'column',
          gap: 16,
          boxShadow: '0 24px 60px rgba(0,0,0,0.6)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <div>
            <div style={{ fontSize: 16, fontWeight: 700 }}>Export & Import Layout</div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              100% compatible with FreedomPlayer Android Transfer & Share Dialog
            </div>
          </div>
          <button className="studio-btn" style={{ padding: 6 }} onClick={onClose}>
            <X size={15} />
          </button>
        </div>

        {/* Export */}
        <div style={{ border: '1px solid var(--border-subtle)', borderRadius: 10, padding: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--accent)' }}>EXPORT TO PHONE</div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button className="studio-btn studio-btn-primary" onClick={handleDownloadJson}>
              <Download size={14} /> Download .json
            </button>
            <button className="studio-btn" onClick={() => handleCopy('string')}>
              {copiedType === 'string' ? <Check size={14} color="var(--success)" /> : <Copy size={14} />}
              Copy FPLAYER-LAYOUT String
            </button>
            <button className="studio-btn" onClick={() => handleCopy('json')}>
              {copiedType === 'json' ? <Check size={14} color="var(--success)" /> : <Copy size={14} />}
              Copy JSON
            </button>
          </div>
        </div>

        {/* Import */}
        <div style={{ border: '1px solid var(--border-subtle)', borderRadius: 10, padding: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
          <div style={{ fontSize: 12, fontWeight: 700, color: 'var(--accent)' }}>IMPORT INTO WEB STUDIO</div>
          <input
            ref={fileRef}
            type="file"
            accept=".json,application/json,text/plain"
            style={{ display: 'none' }}
            onChange={(e) => handleFilePick(e.target.files?.[0])}
          />
          <button className="studio-btn" onClick={() => fileRef.current?.click()}>
            <Upload size={14} /> Open .json Layout File
          </button>
          <textarea
            className="studio-input"
            rows={4}
            placeholder="Or paste FPLAYER-LAYOUT:v1:... string or JSON here..."
            value={pasteInput}
            onChange={(e) => setPasteInput(e.target.value)}
            style={{ resize: 'vertical', fontFamily: 'monospace', fontSize: 11 }}
          />
          <button
            className="studio-btn studio-btn-primary"
            disabled={!pasteInput.trim()}
            onClick={handlePasteImport}
          >
            Load Pasted Layout
          </button>
        </div>

        {status && (
          <div
            style={{
              padding: '8px 10px',
              borderRadius: 8,
              fontSize: 12,
              background: status.err ? 'rgba(248,113,113,0.14)' : 'rgba(52,211,153,0.14)',
              color: status.err ? 'var(--danger)' : 'var(--success)',
            }}
          >
            {status.msg}
          </div>
        )}
      </div>
    </div>
  );
};
