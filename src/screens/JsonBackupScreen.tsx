import React, { useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Code2,
  Copy,
  Database,
  Download,
  Share2,
  ShieldCheck,
  Upload,
} from 'lucide-react';
import {
  CURRENT_SCHEMA_VERSION,
  FORMAT_IDENTIFIER,
  ParsedImportBundle,
  getSampleSchemaPreview,
  parseAndValidateImportJson,
  serializeFaultsToJson,
} from '../data/jsonSerializer';
import { applyImportedFaults, getAllFaultsSorted } from '../data/db';
import { fileTimestamp } from '../utils/dateTime';
import { SectionHeader } from '../components/FaultBadges';

interface JsonBackupScreenProps {
  totalEntriesCount: number;
  onBack: () => void;
  onCopyText: (text: string, msg: string) => void;
  onShowToast: (msg: string) => void;
}

export function JsonBackupScreen({
  totalEntriesCount,
  onBack,
  onCopyText,
  onShowToast,
}: JsonBackupScreenProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [omitSensitive, setOmitSensitive] = useState(false);
  const [pendingBundle, setPendingBundle] = useState<ParsedImportBundle | null>(null);
  const [statusMsg, setStatusMsg] = useState<{ text: string; isError: boolean } | null>(
    null
  );

  const schemaPreview = useMemo(
    () => getSampleSchemaPreview(omitSensitive),
    [omitSensitive]
  );

  const handleExportDownload = async () => {
    try {
      const records = await getAllFaultsSorted();
      const jsonText = serializeFaultsToJson(records, omitSensitive);
      const prefix = omitSensitive ? 'storinglog_kennisbank' : 'storinglog_backup';
      const filename = `${prefix}_${fileTimestamp()}.json`;

      const blob = new Blob([jsonText], { type: 'application/json;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      URL.revokeObjectURL(url);

      setStatusMsg({
        isError: false,
        text: omitSensitive
          ? `${records.length} storingen geëxporteerd naar kennisbank-JSON (zonder kenteken, VIN en klantreferentie).`
          : `${records.length} storingen succesvol geëxporteerd naar JSON-back-up.`,
      });
      onShowToast(`JSON-export voltooid (${records.length} storingen)`);
    } catch (err) {
      setStatusMsg({
        isError: true,
        text: err instanceof Error ? err.message : 'Exporteren mislukt.',
      });
    }
  };

  const handleShareJson = async () => {
    try {
      const records = await getAllFaultsSorted();
      const jsonText = serializeFaultsToJson(records, omitSensitive);
      const prefix = omitSensitive ? 'storinglog_kennisbank' : 'storinglog_backup';
      const filename = `${prefix}_${fileTimestamp()}.json`;

      if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
        const file = new File([jsonText], filename, { type: 'application/json' });
        if (navigator.canShare && navigator.canShare({ files: [file] })) {
          await navigator.share({
            title: 'GoeCar StoringLog JSON Back-up',
            files: [file],
          });
          return;
        }
        await navigator.share({
          title: 'GoeCar StoringLog JSON Back-up',
          text: jsonText,
        });
        return;
      }
      onCopyText(jsonText, `${records.length} storingen als JSON gekopieerd`);
    } catch {
      // Fallback or user cancelled share
    }
  };

  const handleFileSelected = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    try {
      const rawText = await file.text();
      const parsed = parseAndValidateImportJson(rawText);
      if (!parsed.ok) {
        setStatusMsg({ isError: true, text: parsed.error });
        return;
      }
      setStatusMsg(null);
      setPendingBundle(parsed.bundle);
    } catch {
      setStatusMsg({
        isError: true,
        text: 'JSON-bestand kon niet worden ingelezen.',
      });
    }
  };

  const confirmImport = async (replaceExisting: boolean) => {
    if (!pendingBundle) return;
    const bundle = pendingBundle;
    setPendingBundle(null);

    try {
      await applyImportedFaults(bundle.records, replaceExisting);
      setStatusMsg({
        isError: false,
        text: replaceExisting
          ? `Database vervangen door ${bundle.records.length} geïmporteerde storingen.`
          : `${bundle.records.length} storingen samengevoegd met het lokale logboek.`,
      });
      onShowToast(
        replaceExisting
          ? `${bundle.records.length} storingen geïmporteerd (vervangen)`
          : `${bundle.records.length} storingen samengevoegd`
      );
    } catch (err) {
      setStatusMsg({
        isError: true,
        text: err instanceof Error ? err.message : 'Importeren mislukt.',
      });
    }
  };

  return (
    <div className="flex min-h-dvh flex-col bg-[#0F151A] text-[#EAF0F5]">
      <header className="sticky top-0 z-30 border-b border-[#25333E] bg-[#162127]/95 backdrop-blur-md pt-safe">
        <div className="mx-auto flex w-full max-w-3xl items-center gap-2 px-3 py-2.5">
          <button
            type="button"
            onClick={onBack}
            aria-label="Terug"
            className="flex h-12 w-12 items-center justify-center rounded-xl text-[#EAF0F5] hover:bg-[#212E37] active:scale-95"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <h1 className="font-display text-lg font-bold">Back-up & Portaal JSON</h1>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl flex-1 space-y-4 px-4 py-4 pb-12 pb-safe">
        {statusMsg && (
          <div
            className={`rounded-2xl border p-4 text-sm font-semibold ${
              statusMsg.isError
                ? 'border-red-500/70 bg-red-950/70 text-red-200'
                : 'border-[#3B6BB8]/60 bg-[#1A345B]/70 text-[#D6E6FF]'
            }`}
          >
            {statusMsg.text}
          </div>
        )}

        {/* IndexedDB Storage & Export/Import Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3.5">
          <SectionHeader
            title="Lokale IndexedDB-opslag & JSON"
            icon={<Database className="h-4 w-4" />}
          />
          <p className="text-sm leading-relaxed text-[#A7B6C3]">
            Alle <strong className="text-[#EAF0F5]">{totalEntriesCount}</strong> storingen
            worden persistent lokaal op dit toestel opgeslagen in IndexedDB (met unieke UUID en{' '}
            <code className="font-mono text-xs text-[#F5B400]">updatedAt</code>-timestamp voor
            toekomstige centrale synchronisatie).
          </p>

          {/* Privacy Switch */}
          <label className="flex min-h-[56px] cursor-pointer items-center justify-between gap-3 rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 py-3">
            <div className="space-y-0.5">
              <div className="flex items-center gap-1.5 text-sm font-semibold text-[#EAF0F5]">
                <ShieldCheck className="h-4 w-4 text-[#8BB7FF]" />
                <span>Voertuig-/klantspecifieke gegevens weglaten</span>
              </div>
              <p className="text-xs text-[#A7B6C3]">
                Laat kenteken, klantreferentie en VIN weg bij export (geschikt voor gedeelde
                kennisbank).
              </p>
            </div>
            <input
              type="checkbox"
              checked={omitSensitive}
              onChange={(e) => setOmitSensitive(e.target.checked)}
              className="h-6 w-6 shrink-0 accent-[#F5B400]"
            />
          </label>

          {/* Export & Share Actions */}
          <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
            <button
              type="button"
              onClick={handleExportDownload}
              className="min-h-[52px] inline-flex items-center justify-center gap-2 rounded-xl bg-[#F5B400] px-4 py-3 text-sm font-bold text-[#162127] active:scale-[0.99] transition"
            >
              <Download className="h-4 w-4 stroke-[2.5]" />
              <span>
                {omitSensitive
                  ? `Kennisbank-JSON (${totalEntriesCount})`
                  : `JSON exporteren (${totalEntriesCount})`}
              </span>
            </button>
            <button
              type="button"
              onClick={handleShareJson}
              className="min-h-[52px] inline-flex items-center justify-center gap-2 rounded-xl border border-[#344552] bg-[#212E37] px-4 py-3 text-sm font-semibold text-[#EAF0F5] active:scale-[0.99] transition"
            >
              <Share2 className="h-4 w-4 text-[#8BB7FF]" />
              <span>Delen / Kopiëren met collega</span>
            </button>
          </div>

          <input
            ref={fileInputRef}
            type="file"
            accept=".json,application/json,text/plain"
            onChange={handleFileSelected}
            className="hidden"
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="min-h-[52px] w-full inline-flex items-center justify-center gap-2 rounded-xl border border-[#344552] bg-[#0F151A] px-4 py-3 text-sm font-semibold text-[#EAF0F5] active:scale-[0.99] transition"
          >
            <Upload className="h-4 w-4 text-[#F5B400]" />
            <span>Importeren uit JSON-bestand</span>
          </button>
        </section>

        {/* Schema Preview Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <div className="flex items-center justify-between gap-2">
            <SectionHeader
              title={`JSON-schema (v${CURRENT_SCHEMA_VERSION})`}
              icon={<Code2 className="h-4 w-4" />}
            />
            <button
              type="button"
              onClick={() => onCopyText(schemaPreview, 'Voorbeeldschema gekopieerd')}
              className="min-h-[42px] inline-flex items-center gap-1.5 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-semibold text-[#EAF0F5] active:scale-95"
            >
              <Copy className="h-3.5 w-3.5" />
              <span>Kopieer</span>
            </button>
          </div>

          <p className="text-xs text-[#A7B6C3]">
            Formaat: <code className="font-mono text-[#EAF0F5]">{FORMAT_IDENTIFIER}</code> ·
            Inclusief UUID, <code className="font-mono text-[#EAF0F5]">updatedAt</code>, VIN en
            klantreferentie.
          </p>

          <pre className="max-h-80 overflow-auto rounded-xl border border-[#344552] bg-[#0F151A] p-3 font-mono text-[11px] leading-relaxed text-[#D2DCE5]">
            {schemaPreview}
          </pre>
        </section>
      </main>

      {/* Import Confirmation Modal */}
      {pendingBundle && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#344552] bg-[#172027] p-5 shadow-2xl space-y-4">
            <h2 className="font-display text-lg font-bold text-[#EAF0F5]">
              JSON-import bevestigen
            </h2>
            <p className="text-sm font-semibold text-[#F5B400]">
              {pendingBundle.records.length} storingen gevonden (schema v
              {pendingBundle.schemaVersion}, {pendingBundle.format}).
            </p>
            <p className="text-sm leading-relaxed text-[#A7B6C3]">
              Kies hoe je deze gegevens wilt inlezen:
              <br />• <strong className="text-[#EAF0F5]">Samenvoegen:</strong> nieuwe
              toevoegen en bestaande UUID&apos;s bijwerken.
              <br />• <strong className="text-[#EAF0F5]">Alles vervangen:</strong> huidige
              lokale lijst volledig vervangen.
            </p>
            <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setPendingBundle(null)}
                className="min-h-[46px] rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 py-2 text-xs font-semibold text-[#A7B6C3]"
              >
                Annuleren
              </button>
              <button
                type="button"
                onClick={() => confirmImport(true)}
                className="min-h-[46px] rounded-xl bg-[#B3261E] px-3.5 py-2 text-xs font-bold text-white"
              >
                Alles vervangen
              </button>
              <button
                type="button"
                onClick={() => confirmImport(false)}
                className="min-h-[46px] rounded-xl bg-[#F5B400] px-4 py-2 text-xs font-bold text-[#162127]"
              >
                Samenvoegen
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
