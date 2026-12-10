import { useState } from 'react';
import {
  ArrowLeft,
  Car,
  Code2,
  Copy,
  Edit3,
  Share2,
  Stethoscope,
  Trash2,
  Wrench,
} from 'lucide-react';
import { FAULT_STATUS_OPTIONS, FaultRecord, FaultStatus } from '../types/fault';
import { formatDisplayDate, formatDisplayDateTime } from '../utils/dateTime';
import {
  getFaultVehicleTitle,
  getVehicleShortLabel,
  toCopyableSummary,
} from '../utils/faultHelpers';
import {
  DtcCodeBadge,
  LicensePlateTag,
  SectionHeader,
  StatusBadge,
  SystemTag,
} from '../components/FaultBadges';

interface FaultDetailScreenProps {
  record: FaultRecord | undefined;
  onBack: () => void;
  onEdit: (id: string) => void;
  onChangeStatus: (status: FaultStatus) => void;
  onDelete: () => void;
  onCopyText: (text: string, msg: string) => void;
}

export function FaultDetailScreen({
  record,
  onBack,
  onEdit,
  onChangeStatus,
  onDelete,
  onCopyText,
}: FaultDetailScreenProps) {
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);

  const handleShare = async (summary: string, title: string) => {
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      try {
        await navigator.share({
          title: `Storing ${title}`,
          text: summary,
        });
        return;
      } catch {
        // User cancelled or share unsupported — fall back to clipboard
      }
    }
    onCopyText(summary, 'Samenvatting gekopieerd om te delen');
  };

  if (!record) {
    return (
      <div className="flex min-h-dvh flex-col bg-[#0F151A] text-[#EAF0F5]">
        <header className="sticky top-0 z-30 border-b border-[#25333E] bg-[#162127] pt-safe">
          <div className="mx-auto flex w-full max-w-3xl items-center gap-2 px-3 py-2.5">
            <button
              type="button"
              onClick={onBack}
              aria-label="Terug naar overzicht"
              className="flex h-12 w-12 items-center justify-center rounded-xl text-[#EAF0F5] hover:bg-[#212E37]"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <h1 className="font-display text-lg font-bold">Storingsdetails</h1>
          </div>
        </header>
        <div className="flex flex-1 items-center justify-center p-6 text-sm text-[#A7B6C3]">
          Storing niet gevonden.
        </div>
      </div>
    );
  }

  const title = getFaultVehicleTitle(record);
  const summary = toCopyableSummary(record);

  return (
    <div className="flex min-h-dvh flex-col bg-[#0F151A] text-[#EAF0F5]">
      <header className="sticky top-0 z-30 border-b border-[#25333E] bg-[#162127]/95 backdrop-blur-md pt-safe">
        <div className="mx-auto flex w-full max-w-3xl items-center justify-between gap-2 px-3 py-2.5">
          <div className="flex min-w-0 items-center gap-2">
            <button
              type="button"
              onClick={onBack}
              aria-label="Terug naar overzicht"
              className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl text-[#EAF0F5] hover:bg-[#212E37] active:scale-95"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <h1 className="font-display text-lg font-bold truncate">{title}</h1>
          </div>

          <div className="flex items-center gap-1 shrink-0">
            <button
              type="button"
              onClick={() => onEdit(record.id)}
              aria-label="Storing bewerken"
              className="flex h-12 w-12 items-center justify-center rounded-xl text-[#F5B400] hover:bg-[#212E37] active:scale-95"
            >
              <Edit3 className="h-5 w-5" />
            </button>
            <button
              type="button"
              onClick={() => setShowDeleteConfirm(true)}
              aria-label="Storing verwijderen"
              className="flex h-12 w-12 items-center justify-center rounded-xl text-[#F87171] hover:bg-[#212E37] active:scale-95"
            >
              <Trash2 className="h-5 w-5" />
            </button>
          </div>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl flex-1 space-y-4 px-4 py-4 pb-12 pb-safe">
        {/* Vehicle & Status Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <div className="flex items-start justify-between gap-3">
            <div className="min-w-0 space-y-1">
              <SectionHeader
                title={
                  record.vehicles.length > 1
                    ? `Gekoppelde modellen (${record.vehicles.length})`
                    : 'Voertuig'
                }
                icon={<Car className="h-4 w-4" />}
              />
              <h2 className="pt-1 font-display text-xl font-bold text-[#EAF0F5]">
                {title}
              </h2>
              {record.vehicles.length === 1 && record.vehicles[0]?.yearOrVariant && (
                <p className="text-sm text-[#A7B6C3]">
                  {record.vehicles[0].yearOrVariant}
                </p>
              )}
              {record.vehicles.length === 1 && record.vehicles[0]?.vin && (
                <p className="font-mono text-xs text-[#A7B6C3]">
                  VIN: {record.vehicles[0].vin}
                </p>
              )}
              {record.vehicles.length === 1 && record.vehicles[0]?.customerReference && (
                <p className="text-xs text-[#A7B6C3]">
                  Klantreferentie: {record.vehicles[0].customerReference}
                </p>
              )}
            </div>
            <StatusBadge status={record.status} />
          </div>

          {record.vehicles.length > 1 && (
            <div className="space-y-2">
              {record.vehicles.map((v) => (
                <div
                  key={v.id}
                  className="flex items-center justify-between gap-2 rounded-xl border border-[#344552] bg-[#0F151A] px-3 py-2.5"
                >
                  <div className="min-w-0">
                    <div className="text-sm font-semibold text-[#EAF0F5]">
                      {getVehicleShortLabel(v)}
                    </div>
                    {v.yearOrVariant && (
                      <div className="text-xs text-[#A7B6C3]">{v.yearOrVariant}</div>
                    )}
                    {v.vin && (
                      <div className="font-mono text-xs text-[#A7B6C3]">VIN: {v.vin}</div>
                    )}
                    {v.customerReference && (
                      <div className="text-xs text-[#A7B6C3]">
                        Klantref.: {v.customerReference}
                      </div>
                    )}
                  </div>
                  {v.licensePlate && <LicensePlateTag plate={v.licensePlate} />}
                </div>
              ))}
            </div>
          )}

          <div className="flex flex-wrap items-center gap-2">
            {record.vehicles.length <= 1 && record.vehicles[0]?.licensePlate && (
              <LicensePlateTag plate={record.vehicles[0].licensePlate} />
            )}
            {record.systemCategory && <SystemTag system={record.systemCategory} />}
            <span className="rounded-lg bg-[#212E37] px-2.5 py-1 text-xs font-medium text-[#A7B6C3]">
              Datum: {formatDisplayDate(record.faultDateIso)}
            </span>
          </div>

          <div className="border-t border-[#2B3B47] pt-3">
            <div className="mb-2 text-xs font-semibold text-[#A7B6C3]">
              Snelle statuswissel
            </div>
            <div className="grid grid-cols-3 gap-2">
              {FAULT_STATUS_OPTIONS.map((opt) => {
                const selected = record.status === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => onChangeStatus(opt.value)}
                    className={`min-h-[46px] rounded-xl border px-2 py-2 text-xs font-bold transition active:scale-95 ${
                      selected
                        ? 'border-[#F5B400] bg-[#F5B400] text-[#162127]'
                        : 'border-[#344552] bg-[#0F151A] text-[#D2DCE5]'
                    }`}
                  >
                    {opt.label}
                  </button>
                );
              })}
            </div>
          </div>
        </section>

        {/* System & Part Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title="Systeem & Betrokken onderdeel"
            icon={<Wrench className="h-4 w-4" />}
          />
          <div>
            <div className="text-xs font-semibold text-[#A7B6C3]">Systeem</div>
            <div
              className={`mt-0.5 text-base ${
                record.systemCategory ? 'text-[#EAF0F5]' : 'text-[#7B8D9E] italic'
              }`}
            >
              {record.systemCategory || 'Niet opgegeven'}
            </div>
          </div>
          <div>
            <div className="text-xs font-semibold text-[#A7B6C3]">
              Betrokken onderdeel
            </div>
            <div
              className={`mt-0.5 text-base ${
                record.affectedPart ? 'text-[#EAF0F5]' : 'text-[#7B8D9E] italic'
              }`}
            >
              {record.affectedPart || 'Niet opgegeven'}
            </div>
          </div>
        </section>

        {/* DTC Codes Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title={`DTC-foutcodes (${record.dtcCodes.length})`}
            icon={<Code2 className="h-4 w-4" />}
          />
          {record.dtcCodes.length === 0 ? (
            <p className="text-sm text-[#A7B6C3]">Geen DTC-codes geregistreerd.</p>
          ) : (
            <div className="space-y-2">
              {record.dtcCodes.map((dtc) => (
                <div
                  key={dtc.id}
                  className="flex items-center gap-3 rounded-xl border border-[#344552] bg-[#0F151A] p-3"
                >
                  {dtc.code && <DtcCodeBadge code={dtc.code} />}
                  <span
                    className={`text-sm ${
                      dtc.description ? 'text-[#EAF0F5]' : 'text-[#A7B6C3] italic'
                    }`}
                  >
                    {dtc.description || 'Geen omschrijving ingevuld'}
                  </span>
                </div>
              ))}
            </div>
          )}
        </section>

        {/* Diagnosis & Solution Card */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3.5">
          <SectionHeader
            title="Diagnose & Oplossing"
            icon={<Stethoscope className="h-4 w-4" />}
          />
          <div>
            <div className="text-xs font-semibold text-[#A7B6C3]">Symptomen</div>
            <div
              className={`mt-0.5 whitespace-pre-wrap text-base ${
                record.symptoms ? 'text-[#EAF0F5]' : 'text-[#7B8D9E] italic'
              }`}
            >
              {record.symptoms || 'Niet ingevuld'}
            </div>
          </div>
          <div>
            <div className="text-xs font-semibold text-[#A7B6C3]">
              Vermoedelijke oorzaak
            </div>
            <div
              className={`mt-0.5 whitespace-pre-wrap text-base ${
                record.suspectedCause ? 'text-[#EAF0F5]' : 'text-[#7B8D9E] italic'
              }`}
            >
              {record.suspectedCause || 'Nog te onderzoeken'}
            </div>
          </div>
          <div>
            <div className="text-xs font-semibold text-[#A7B6C3]">
              Definitieve oplossing / uitgevoerde werkzaamheden
            </div>
            <div
              className={`mt-0.5 whitespace-pre-wrap text-base ${
                record.finalSolution ? 'text-[#EAF0F5]' : 'text-[#7B8D9E] italic'
              }`}
            >
              {record.finalSolution || 'Nog in te vullen'}
            </div>
          </div>
        </section>

        {/* Copyable Summary */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <h3 className="font-display text-sm font-bold text-[#EAF0F5]">
            Kopieerbare samenvatting
          </h3>
          <pre className="whitespace-pre-wrap rounded-xl border border-[#344552] bg-[#0F151A] p-3 font-sans text-xs leading-relaxed text-[#D2DCE5]">
            {summary}
          </pre>
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => onCopyText(summary, 'Samenvatting gekopieerd naar klembord')}
              className="min-h-[48px] flex-1 inline-flex items-center justify-center gap-2 rounded-xl bg-[#212E37] border border-[#344552] px-4 py-2.5 text-sm font-bold text-[#EAF0F5] active:scale-95 transition"
            >
              <Copy className="h-4 w-4 text-[#F5B400]" />
              <span>Kopieer samenvatting</span>
            </button>
            <button
              type="button"
              onClick={() => handleShare(summary, title)}
              aria-label="Samenvatting delen"
              className="min-h-[48px] min-w-[52px] inline-flex items-center justify-center rounded-xl border border-[#344552] bg-[#0F151A] px-4 py-2.5 text-[#EAF0F5] active:scale-95 transition"
            >
              <Share2 className="h-4 w-4 text-[#8BB7FF]" />
            </button>
          </div>
        </section>

        {/* Sync-ready Metadata Footer */}
        <section className="rounded-2xl border border-[#25333E] bg-[#172027]/60 p-4 space-y-1">
          <div className="text-[11px] font-semibold uppercase tracking-wide text-[#A7B6C3]">
            Sync & Portaal Record-UUID
          </div>
          <div className="font-mono text-xs text-[#EAF0F5] break-all">{record.id}</div>
          <div className="text-xs text-[#A7B6C3]">
            Aangemaakt: {formatDisplayDateTime(record.createdAtIso)} · Bijgewerkt:{' '}
            {formatDisplayDateTime(record.updatedAtIso)}
          </div>
        </section>

        {/* Bottom Edit CTA */}
        <button
          type="button"
          onClick={() => onEdit(record.id)}
          className="min-h-[54px] w-full inline-flex items-center justify-center gap-2 rounded-2xl bg-[#F5B400] px-5 py-3 font-display text-base font-bold text-[#162127] active:scale-[0.99] transition"
        >
          <Edit3 className="h-5 w-5" />
          <span>Storing bewerken</span>
        </button>
      </main>

      {/* Delete Confirmation Modal */}
      {showDeleteConfirm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-xs">
          <div className="w-full max-w-sm rounded-2xl border border-[#344552] bg-[#172027] p-5 shadow-2xl space-y-4">
            <h2 className="font-display text-lg font-bold text-[#EAF0F5]">
              Storing verwijderen?
            </h2>
            <p className="text-sm text-[#A7B6C3]">
              Weet je zeker dat je deze storing voor{' '}
              <strong className="text-[#EAF0F5]">{title}</strong> wilt verwijderen? Dit kan niet
              ongedaan worden gemaakt.
            </p>
            <div className="flex items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setShowDeleteConfirm(false)}
                className="min-h-[48px] rounded-xl border border-[#344552] bg-[#212E37] px-4 py-2 text-sm font-semibold text-[#EAF0F5]"
              >
                Annuleren
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowDeleteConfirm(false);
                  onDelete();
                }}
                className="min-h-[48px] rounded-xl bg-[#B3261E] px-4 py-2 text-sm font-bold text-white"
              >
                Verwijderen
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
