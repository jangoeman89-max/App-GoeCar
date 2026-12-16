import {
  Car,
  CloudDownload,
  Copy,
  FilterX,
  Info,
  Plus,
  Search,
  Wrench,
  X,
} from 'lucide-react';
import { FAULT_PRESETS } from '../data/presets';
import {
  FAULT_STATUS_OPTIONS,
  FaultFilterState,
  FaultRecord,
  FaultStatus,
} from '../types/fault';
import { formatDisplayDate } from '../utils/dateTime';
import { getFaultVehicleTitle, getVehicleShortLabel } from '../utils/faultHelpers';
import {
  DtcCodeBadge,
  LicensePlateTag,
  OnlineStatusPill,
  StatusBadge,
  SystemTag,
  getStatusAccentBarClass,
} from '../components/FaultBadges';

interface FaultListScreenProps {
  allFaultsCount: number;
  filteredFaults: FaultRecord[];
  openCount: number;
  investigatingCount: number;
  resolvedCount: number;
  filter: FaultFilterState;
  isLoaded: boolean;
  isOnline: boolean;
  onSearchChange: (q: string) => void;
  onToggleStatusFilter: (status: FaultStatus | null) => void;
  onToggleVehicleFilter: (keyword: string) => void;
  onToggleSystemFilter: (system: string) => void;
  onClearAllFilters: () => void;
  onOpenDetail: (id: string) => void;
  onCreateNew: () => void;
  onOpenBackup: () => void;
  onCopySummary: (record: FaultRecord) => void;
}

export function FaultListScreen({
  allFaultsCount,
  filteredFaults,
  openCount,
  investigatingCount,
  resolvedCount,
  filter,
  isLoaded,
  isOnline,
  onSearchChange,
  onToggleStatusFilter,
  onToggleVehicleFilter,
  onToggleSystemFilter,
  onClearAllFilters,
  onOpenDetail,
  onCreateNew,
  onOpenBackup,
  onCopySummary,
}: FaultListScreenProps) {
  const hasActiveFilters =
    Boolean(filter.searchQuery.trim()) ||
    filter.statusFilter !== null ||
    filter.systemFilter !== null ||
    filter.vehicleFilter !== null;

  const statusCounts: Record<FaultStatus, number> = {
    open: openCount,
    in_onderzoek: investigatingCount,
    opgelost: resolvedCount,
  };

  return (
    <div className="flex min-h-dvh flex-col bg-[#0F151A] text-[#EAF0F5]">
      {/* Top App Bar */}
      <header className="sticky top-0 z-30 border-b border-[#25333E] bg-[#162127]/95 backdrop-blur-md pt-safe">
        <div className="mx-auto flex w-full max-w-3xl items-center justify-between gap-2 px-4 py-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <img
                src="./icons/icon-192.png"
                alt="GoeCar logo"
                className="h-8 w-8 rounded-lg border border-[#344552] object-cover"
              />
              <h1 className="font-display text-xl font-bold tracking-tight text-[#EAF0F5] truncate">
                GoeCar
              </h1>
              <span className="rounded-md bg-[#F5B400] px-1.5 py-0.5 text-[10px] font-extrabold tracking-wide text-[#162127]">
                RENAULT+
              </span>
            </div>
            <p className="mt-0.5 text-xs text-[#A7B6C3]">
              {allFaultsCount} storingen · {openCount} open
            </p>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <OnlineStatusPill isOnline={isOnline} />
            <button
              type="button"
              onClick={onOpenBackup}
              aria-label="JSON Back-up en Portaal Export/Import"
              title="Back-up & Portaal JSON"
              className="flex h-12 w-12 items-center justify-center rounded-xl border border-[#344552] bg-[#212E37] text-[#EAF0F5] active:scale-95 transition"
            >
              <CloudDownload className="h-5 w-5 text-[#F5B400]" />
            </button>
          </div>
        </div>

        {/* Instant Search & Quick Filter Strip */}
        <div className="border-t border-[#212E37] bg-[#172027]">
          <div className="mx-auto w-full max-w-3xl space-y-2.5 px-4 py-3">
            {/* Search Input */}
            <div className="relative">
              <Search className="pointer-events-none absolute left-3.5 top-1/2 h-5 w-5 -translate-y-1/2 text-[#A7B6C3]" />
              <input
                type="search"
                value={filter.searchQuery}
                onChange={(e) => onSearchChange(e.target.value)}
                placeholder="Zoek op DTC, kenteken, model, symptoom…"
                aria-label="Zoek storingen"
                className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#0F151A] pl-11 pr-11 text-base text-[#EAF0F5] placeholder-[#7B8D9E] focus:border-[#F5B400] focus:outline-none"
              />
              {filter.searchQuery.length > 0 && (
                <button
                  type="button"
                  onClick={() => onSearchChange('')}
                  aria-label="Zoekopdracht wissen"
                  className="absolute right-1.5 top-1/2 -translate-y-1/2 flex h-10 w-10 items-center justify-center rounded-lg text-[#A7B6C3] hover:bg-[#212E37] hover:text-[#EAF0F5]"
                >
                  <X className="h-4 w-4" />
                </button>
              )}
            </div>

            {/* Status Filter Chips */}
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-0.5">
              <button
                type="button"
                onClick={() => onToggleStatusFilter(null)}
                className={`min-h-[42px] shrink-0 rounded-full border px-3.5 py-1.5 text-xs font-bold transition active:scale-95 ${
                  filter.statusFilter === null
                    ? 'border-[#F5B400] bg-[#F5B400] text-[#162127]'
                    : 'border-[#344552] bg-[#212E37] text-[#D2DCE5]'
                }`}
              >
                Alle ({allFaultsCount})
              </button>
              {FAULT_STATUS_OPTIONS.map((opt) => {
                const selected = filter.statusFilter === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => onToggleStatusFilter(opt.value)}
                    className={`min-h-[42px] shrink-0 rounded-full border px-3.5 py-1.5 text-xs font-bold transition active:scale-95 ${
                      selected
                        ? 'border-[#F5B400] bg-[#F5B400] text-[#162127]'
                        : 'border-[#344552] bg-[#212E37] text-[#D2DCE5]'
                    }`}
                  >
                    {opt.label} ({statusCounts[opt.value]})
                  </button>
                );
              })}
            </div>

            {/* Vehicle Model Chips */}
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-0.5">
              {FAULT_PRESETS.filterVehicleShortcuts.map((vehicleKey) => {
                const selected = filter.vehicleFilter === vehicleKey;
                return (
                  <button
                    key={vehicleKey}
                    type="button"
                    onClick={() => onToggleVehicleFilter(vehicleKey)}
                    className={`min-h-[40px] inline-flex shrink-0 items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold transition active:scale-95 ${
                      selected
                        ? 'border-[#8BB7FF] bg-[#1A345B] text-[#EAF0F5]'
                        : 'border-[#344552] bg-[#0F151A] text-[#A7B6C3]'
                    }`}
                  >
                    <Car className="h-3.5 w-3.5 shrink-0" />
                    <span>{vehicleKey}</span>
                  </button>
                );
              })}
            </div>

            {/* System Category Chips */}
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-0.5">
              {FAULT_PRESETS.systems.map((system) => {
                const selected = filter.systemFilter === system;
                return (
                  <button
                    key={system}
                    type="button"
                    onClick={() => onToggleSystemFilter(system)}
                    className={`min-h-[40px] inline-flex shrink-0 items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-semibold transition active:scale-95 ${
                      selected
                        ? 'border-[#F5B400] bg-[#F5B400]/20 text-[#F5B400]'
                        : 'border-[#344552] bg-[#0F151A] text-[#A7B6C3]'
                    }`}
                  >
                    <Wrench className="h-3.5 w-3.5 shrink-0" />
                    <span>{system}</span>
                  </button>
                );
              })}
            </div>

            {/* Active Filter Summary */}
            {hasActiveFilters && (
              <div className="flex items-center justify-between gap-2 pt-1">
                <span className="text-xs font-medium text-[#A7B6C3]">
                  {filteredFaults.length} van {allFaultsCount} getoond
                </span>
                <button
                  type="button"
                  onClick={onClearAllFilters}
                  className="min-h-[40px] inline-flex items-center gap-1.5 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-semibold text-[#EAF0F5] active:scale-95 transition"
                >
                  <FilterX className="h-3.5 w-3.5 text-[#F5B400]" />
                  <span>Filters wissen</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Main Content */}
      <main className="mx-auto w-full max-w-3xl flex-1 px-4 pt-4 pb-28 pb-safe">
        {isLoaded && filteredFaults.length === 0 ? (
          <div className="flex flex-col items-center justify-center rounded-2xl border border-[#25333E] bg-[#172027] px-6 py-12 text-center">
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-[#212E37] text-[#F5B400]">
              <Info className="h-8 w-8" />
            </div>
            <h2 className="mt-4 font-display text-xl font-bold text-[#EAF0F5]">
              {hasActiveFilters
                ? 'Geen storingen gevonden'
                : 'Nog geen storingen vastgelegd'}
            </h2>
            <p className="mt-2 max-w-sm text-sm text-[#A7B6C3]">
              {hasActiveFilters
                ? 'Pas de zoekterm (bv. DTC-code, kenteken of onderdeel) of filters aan om meldingen te zien.'
                : 'Voeg een eerste voertuigstoring toe met DTC-code, symptomen en oorzaak.'}
            </p>
            <div className="mt-6">
              {hasActiveFilters ? (
                <button
                  type="button"
                  onClick={onClearAllFilters}
                  className="min-h-[48px] rounded-xl border border-[#344552] bg-[#212E37] px-5 py-2.5 text-sm font-semibold text-[#EAF0F5] active:scale-95 transition"
                >
                  Alle filters wissen
                </button>
              ) : (
                <button
                  type="button"
                  onClick={onCreateNew}
                  className="min-h-[48px] inline-flex items-center gap-2 rounded-xl bg-[#F5B400] px-5 py-2.5 text-sm font-bold text-[#162127] active:scale-95 transition"
                >
                  <Plus className="h-5 w-5" />
                  <span>Eerste storing toevoegen</span>
                </button>
              )}
            </div>
          </div>
        ) : (
          <div className="space-y-3">
            {filteredFaults.map((record) => {
              const title = getFaultVehicleTitle(record);
              const subtitle =
                record.vehicles.length > 1
                  ? `${record.vehicles.length} modellen gekoppeld`
                  : record.vehicles[0]?.yearOrVariant || '';

              const uniquePlates = Array.from(
                new Set(
                  record.vehicles
                    .map((v) => v.licensePlate.trim())
                    .filter(Boolean)
                )
              );

              const uniqueVins = Array.from(
                new Set(record.vehicles.map((v) => v.vin.trim()).filter(Boolean))
              );

              return (
                <article
                  key={record.id}
                  onClick={() => onOpenDetail(record.id)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter' || e.key === ' ') {
                      e.preventDefault();
                      onOpenDetail(record.id);
                    }
                  }}
                  className="group relative flex overflow-hidden rounded-2xl border border-[#2B3B47] bg-[#172027] shadow-sm transition active:scale-[0.99] cursor-pointer hover:border-[#3E5363]"
                >
                  {/* Left status stripe */}
                  <div className={`w-1.5 shrink-0 ${getStatusAccentBarClass(record.status)}`} />

                  <div className="flex-1 p-4 space-y-2.5 min-w-0">
                    {/* Top row */}
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <h3 className="font-display text-base font-bold text-[#EAF0F5] truncate">
                          {title}
                        </h3>
                        {subtitle && (
                          <p className="text-xs text-[#A7B6C3] truncate">{subtitle}</p>
                        )}
                      </div>
                      <StatusBadge status={record.status} />
                    </div>

                    {/* Badges / Tags */}
                    <div className="flex flex-wrap items-center gap-1.5">
                      {record.vehicles.length > 1 &&
                        record.vehicles.map((v) => (
                          <span
                            key={v.id}
                            className="rounded-lg bg-[#212E37] px-2 py-1 text-xs font-medium text-[#A7B6C3]"
                          >
                            {getVehicleShortLabel(v)}
                          </span>
                        ))}
                      {uniquePlates.map((plate) => (
                        <LicensePlateTag key={plate} plate={plate} />
                      ))}
                      {uniqueVins.map((vin) => (
                        <span
                          key={vin}
                          className="rounded-lg bg-[#212E37] px-2 py-1 font-mono text-xs text-[#A7B6C3]"
                        >
                          VIN {vin.slice(-6)}
                        </span>
                      ))}
                      {record.systemCategory && <SystemTag system={record.systemCategory} />}
                      {record.dtcCodes.map((dtc) =>
                        dtc.code ? <DtcCodeBadge key={dtc.id} code={dtc.code} /> : null
                      )}
                    </div>

                    {/* Diagnostic Summary Lines */}
                    <div className="space-y-1 text-xs leading-relaxed">
                      {record.affectedPart && (
                        <div className="line-clamp-1">
                          <span className="font-bold text-[#A7B6C3]">Onderdeel: </span>
                          <span className="text-[#EAF0F5]">{record.affectedPart}</span>
                        </div>
                      )}
                      {record.symptoms && (
                        <div className="line-clamp-2">
                          <span className="font-bold text-[#A7B6C3]">Symptoom: </span>
                          <span className="text-[#EAF0F5]">{record.symptoms}</span>
                        </div>
                      )}
                      {record.suspectedCause && (
                        <div className="line-clamp-2">
                          <span className="font-bold text-[#A7B6C3]">Oorzaak: </span>
                          <span className="text-[#EAF0F5]">{record.suspectedCause}</span>
                        </div>
                      )}
                      <div className="line-clamp-2">
                        <span className="font-bold text-[#A7B6C3]">Oplossing: </span>
                        <span
                          className={
                            record.finalSolution ? 'text-[#EAF0F5]' : 'italic text-[#7B8D9E]'
                          }
                        >
                          {record.finalSolution || 'Nog in te vullen'}
                        </span>
                      </div>
                    </div>

                    {/* Footer row */}
                    <div className="flex items-center justify-between pt-1">
                      <span className="text-[11px] font-medium text-[#A7B6C3]">
                        {formatDisplayDate(record.faultDateIso)}
                      </span>
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onCopySummary(record);
                        }}
                        className="min-h-[40px] inline-flex items-center gap-1.5 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-semibold text-[#D2DCE5] hover:bg-[#2B3B47] active:scale-95 transition"
                      >
                        <Copy className="h-3.5 w-3.5" />
                        <span>Kopieer</span>
                      </button>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </main>

      {/* Floating Action Button */}
      <div className="pointer-events-none fixed inset-x-0 bottom-0 z-30 pb-safe">
        <div className="mx-auto flex w-full max-w-3xl justify-end px-4 pb-5">
          <button
            type="button"
            onClick={onCreateNew}
            className="pointer-events-auto min-h-[56px] inline-flex items-center gap-2.5 rounded-2xl bg-[#F5B400] px-5 py-3.5 font-display text-base font-bold text-[#162127] shadow-lg shadow-black/50 active:scale-95 transition"
          >
            <Plus className="h-5 w-5 stroke-[2.5]" />
            <span>Nieuwe storing</span>
          </button>
        </div>
      </div>
    </div>
  );
}
