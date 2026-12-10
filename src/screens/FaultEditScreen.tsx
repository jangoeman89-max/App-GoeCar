import { useState } from 'react';
import {
  ArrowLeft,
  Calendar,
  Car,
  Check,
  Code2,
  Plus,
  Stethoscope,
  Trash2,
  Wrench,
} from 'lucide-react';
import { FAULT_PRESETS, getModelsForMake } from '../data/presets';
import {
  VinDecodeResult,
  decodeVinLocal,
  getSuggestedYearOrVariant,
  hasAnyDecodedData,
  lookupVinOnlineWithFallback,
  sanitizeVinInput,
} from '../data/vinDecoder';
import { FAULT_STATUS_OPTIONS, FaultRecord, FaultStatus } from '../types/fault';
import { formatDisplayDate, generateUuid, nowIsoUtc, todayIsoDate } from '../utils/dateTime';
import { SectionHeader } from '../components/FaultBadges';
import { VinDecoderBox } from '../components/VinDecoderBox';

interface EditableVehicleRow {
  id: string;
  make: string;
  model: string;
  yearOrVariant: string;
  licensePlate: string;
  vin: string;
  customerReference: string;
  makeWasManuallyEdited: boolean;
  forbiddenVinCharWarning: boolean;
  onlineDecodeResult: VinDecodeResult | null;
  onlineLookupNotice: string | null;
  isLookingUpOnline: boolean;
}

interface EditableDtcRow {
  id: string;
  code: string;
  description: string;
}

interface PendingVinOverwriteDialog {
  rowIndex: number;
  decoded: VinDecodeResult;
  conflicts: string[];
}

function createEmptyVehicleRow(make = 'Renault', model = ''): EditableVehicleRow {
  return {
    id: generateUuid(),
    make,
    model,
    yearOrVariant: '',
    licensePlate: '',
    vin: '',
    customerReference: '',
    makeWasManuallyEdited: false,
    forbiddenVinCharWarning: false,
    onlineDecodeResult: null,
    onlineLookupNotice: null,
    isLookingUpOnline: false,
  };
}

interface FaultEditScreenProps {
  existingRecord?: FaultRecord;
  onBack: () => void;
  onSave: (record: FaultRecord) => void;
}

export function FaultEditScreen({
  existingRecord,
  onBack,
  onSave,
}: FaultEditScreenProps) {
  const isEditing = Boolean(existingRecord);

  const [vehicleRows, setVehicleRows] = useState<EditableVehicleRow[]>(() => {
    if (!existingRecord || existingRecord.vehicles.length === 0) {
      return [createEmptyVehicleRow()];
    }
    return existingRecord.vehicles.map((v) => ({
      id: v.id,
      make: v.make,
      model: v.model,
      yearOrVariant: v.yearOrVariant,
      licensePlate: v.licensePlate,
      vin: v.vin,
      customerReference: v.customerReference,
      makeWasManuallyEdited: true,
      forbiddenVinCharWarning: false,
      onlineDecodeResult: null,
      onlineLookupNotice: null,
      isLookingUpOnline: false,
    }));
  });

  const [systemCategory, setSystemCategory] = useState(
    existingRecord?.systemCategory || 'Airbag/SRS'
  );
  const [affectedPart, setAffectedPart] = useState(existingRecord?.affectedPart || '');
  const [symptoms, setSymptoms] = useState(existingRecord?.symptoms || '');
  const [suspectedCause, setSuspectedCause] = useState(
    existingRecord?.suspectedCause || ''
  );
  const [finalSolution, setFinalSolution] = useState(existingRecord?.finalSolution || '');
  const [status, setStatus] = useState<FaultStatus>(existingRecord?.status || 'open');
  const [faultDateIso, setFaultDateIso] = useState(
    existingRecord?.faultDateIso || todayIsoDate()
  );

  const [dtcRows, setDtcRows] = useState<EditableDtcRow[]>(() => {
    if (!existingRecord || existingRecord.dtcCodes.length === 0) {
      return [{ id: generateUuid(), code: '', description: '' }];
    }
    return existingRecord.dtcCodes.map((d) => ({
      id: d.id,
      code: d.code,
      description: d.description,
    }));
  });

  const [validationError, setValidationError] = useState<string | null>(null);
  const [pendingOverwrite, setPendingOverwrite] =
    useState<PendingVinOverwriteDialog | null>(null);

  const buildConflicts = (row: EditableVehicleRow, decoded: VinDecodeResult): string[] => {
    const conflicts: string[] = [];
    const canAutoReplaceDefaultMake = !row.makeWasManuallyEdited && !row.model.trim();
    if (
      decoded.make &&
      row.make.trim() &&
      row.make.trim().toLowerCase() !== decoded.make.toLowerCase() &&
      !canAutoReplaceDefaultMake
    ) {
      conflicts.push(`Merk: "${row.make}" → "${decoded.make}"`);
    }
    if (
      decoded.modelHint &&
      row.model.trim() &&
      row.model.trim().toLowerCase() !== decoded.modelHint.toLowerCase()
    ) {
      conflicts.push(`Model: "${row.model}" → "${decoded.modelHint}"`);
    }
    const suggested = getSuggestedYearOrVariant(decoded);
    if (
      suggested &&
      row.yearOrVariant.trim() &&
      row.yearOrVariant.trim().toLowerCase() !== suggested.toLowerCase()
    ) {
      conflicts.push(`Bouwjaar/variant: "${row.yearOrVariant}" → "${suggested}"`);
    }
    return conflicts;
  };

  const applyDecodedToEmptyFieldsOnly = (index: number, decoded: VinDecodeResult) => {
    setVehicleRows((prev) =>
      prev.map((row, idx) => {
        if (idx !== index) return row;
        const canFillDefaultMake =
          !row.make.trim() || (!row.makeWasManuallyEdited && !row.model.trim());
        const suggested = getSuggestedYearOrVariant(decoded);
        return {
          ...row,
          make: decoded.make && canFillDefaultMake ? decoded.make : row.make,
          model: decoded.modelHint && !row.model.trim() ? decoded.modelHint : row.model,
          yearOrVariant:
            suggested && !row.yearOrVariant.trim() ? suggested : row.yearOrVariant,
        };
      })
    );
  };

  const applyDecodedWithOverwrite = (index: number, decoded: VinDecodeResult) => {
    setVehicleRows((prev) =>
      prev.map((row, idx) => {
        if (idx !== index) return row;
        const suggested = getSuggestedYearOrVariant(decoded);
        return {
          ...row,
          make: decoded.make || row.make,
          model: decoded.modelHint || row.model,
          yearOrVariant: suggested || row.yearOrVariant,
        };
      })
    );
  };

  const handleApplyVinClick = (index: number, decoded: VinDecodeResult) => {
    const row = vehicleRows[index];
    if (!row) return;
    const conflicts = buildConflicts(row, decoded);
    if (conflicts.length === 0) {
      applyDecodedToEmptyFieldsOnly(index, decoded);
    } else {
      setPendingOverwrite({ rowIndex: index, decoded, conflicts });
    }
  };

  const toggleQuickRenaultModel = (modelName: string) => {
    setVehicleRows((prev) => {
      const existingIdx = prev.findIndex(
        (v) =>
          v.make.trim().toLowerCase() === 'renault' &&
          v.model.trim().toLowerCase() === modelName.toLowerCase()
      );
      if (existingIdx >= 0) {
        if (prev.length > 1) {
          return prev.filter((_, idx) => idx !== existingIdx);
        }
        return prev;
      }
      const blankIdx = prev.findIndex(
        (v) => v.make.trim().toLowerCase() === 'renault' && !v.model.trim()
      );
      if (blankIdx >= 0) {
        return prev.map((v, idx) =>
          idx === blankIdx ? { ...v, model: modelName } : v
        );
      }
      return [...prev, createEmptyVehicleRow('Renault', modelName)];
    });
    setValidationError(null);
  };

  const attemptSave = () => {
    const validVehicles = vehicleRows.filter(
      (v) => v.make.trim() || v.model.trim() || v.vin.trim()
    );
    if (validVehicles.length === 0) {
      setValidationError('Vul ten minste het merk, model of VIN van één voertuig in.');
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    const hasDiagnosticInfo =
      Boolean(symptoms.trim()) ||
      Boolean(affectedPart.trim()) ||
      dtcRows.some((d) => Boolean(d.code.trim()));

    if (!hasDiagnosticInfo) {
      setValidationError(
        'Vul een symptoom, onderdeel of DTC-code in om de storing op te slaan.'
      );
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    const now = nowIsoUtc();
    const record: FaultRecord = {
      id: existingRecord?.id || generateUuid(),
      vehicles: validVehicles.map((v) => ({
        id: v.id,
        make: v.make.trim(),
        model: v.model.trim(),
        yearOrVariant: v.yearOrVariant.trim(),
        licensePlate: v.licensePlate.trim().toUpperCase(),
        vin: sanitizeVinInput(v.vin).cleaned,
        customerReference: v.customerReference.trim(),
      })),
      systemCategory: systemCategory.trim() || 'Overig',
      affectedPart: affectedPart.trim(),
      dtcCodes: dtcRows
        .filter((d) => Boolean(d.code.trim() || d.description.trim()))
        .map((d) => ({
          id: d.id,
          code: d.code.trim().toUpperCase(),
          description: d.description.trim(),
        })),
      symptoms: symptoms.trim(),
      suspectedCause: suspectedCause.trim(),
      finalSolution: finalSolution.trim(),
      status,
      faultDateIso,
      createdAtIso: existingRecord?.createdAtIso || now,
      updatedAtIso: now,
    };

    onSave(record);
  };

  return (
    <div className="flex min-h-dvh flex-col bg-[#0F151A] text-[#EAF0F5]">
      <header className="sticky top-0 z-30 border-b border-[#25333E] bg-[#162127]/95 backdrop-blur-md pt-safe">
        <div className="mx-auto flex w-full max-w-3xl items-center justify-between gap-2 px-3 py-2.5">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onBack}
              aria-label="Annuleren en terug"
              className="flex h-12 w-12 items-center justify-center rounded-xl text-[#EAF0F5] hover:bg-[#212E37] active:scale-95"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <h1 className="font-display text-lg font-bold">
              {isEditing ? 'Storing bewerken' : 'Nieuwe storing'}
            </h1>
          </div>

          <button
            type="button"
            onClick={attemptSave}
            className="min-h-[46px] inline-flex items-center gap-1.5 rounded-xl bg-[#F5B400] px-4 py-2 text-sm font-bold text-[#162127] active:scale-95 transition"
          >
            <Check className="h-4 w-4 stroke-[2.5]" />
            <span>Opslaan</span>
          </button>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl flex-1 space-y-4 px-4 py-4 pb-12 pb-safe">
        {validationError && (
          <div className="rounded-xl border border-red-500/70 bg-red-950/70 p-3.5 text-sm font-semibold text-red-200">
            {validationError}
          </div>
        )}

        {/* Section 1: Vehicles, VIN & Models */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title={`Voertuigen, VIN & modellen (${vehicleRows.length})`}
            icon={<Car className="h-4 w-4" />}
          />
          <p className="text-xs text-[#A7B6C3]">
            Voer optioneel een VIN in om merk, bouwjaar en model vooraf in te vullen, of koppel snel meerdere Renault-modellen.
          </p>

          <div>
            <div className="mb-2 text-xs font-semibold text-[#A7B6C3]">
              Snel Renault-modellen koppelen
            </div>
            <div className="flex flex-wrap gap-2">
              {getModelsForMake('Renault').map((model) => {
                const isLinked = vehicleRows.some(
                  (v) =>
                    v.make.trim().toLowerCase() === 'renault' &&
                    v.model.trim().toLowerCase() === model.toLowerCase()
                );
                return (
                  <button
                    key={model}
                    type="button"
                    onClick={() => toggleQuickRenaultModel(model)}
                    className={`min-h-[42px] inline-flex items-center gap-1.5 rounded-xl border px-3 py-1.5 text-xs font-bold transition active:scale-95 ${
                      isLinked
                        ? 'border-[#F5B400] bg-[#F5B400] text-[#162127]'
                        : 'border-[#344552] bg-[#0F151A] text-[#D2DCE5]'
                    }`}
                  >
                    {isLinked && <Check className="h-3.5 w-3.5 stroke-[2.5]" />}
                    <span>{model}</span>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="space-y-3">
            {vehicleRows.map((row, index) => {
              const localDecoded = decodeVinLocal(row.vin);
              const activeDecoded =
                row.onlineDecodeResult &&
                row.onlineDecodeResult.cleanedVin === localDecoded.cleanedVin
                  ? row.onlineDecodeResult
                  : localDecoded;

              return (
                <div
                  key={row.id}
                  className="rounded-xl border border-[#344552] bg-[#0F151A] p-3.5 space-y-3"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold uppercase tracking-wide text-[#F5B400]">
                      {vehicleRows.length === 1
                        ? 'Voertuiggegevens'
                        : `Voertuig / model #${index + 1}`}
                    </span>
                    {vehicleRows.length > 1 && (
                      <button
                        type="button"
                        onClick={() =>
                          setVehicleRows((prev) => prev.filter((_, i) => i !== index))
                        }
                        aria-label="Voertuig verwijderen"
                        className="flex h-10 w-10 items-center justify-center rounded-lg text-[#F87171] hover:bg-[#212E37]"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>

                  {/* VIN Decoder */}
                  <VinDecoderBox
                    vin={row.vin}
                    decoded={activeDecoded}
                    forbiddenCharWarning={row.forbiddenVinCharWarning}
                    isLookingUpOnline={row.isLookingUpOnline}
                    onlineNotice={row.onlineLookupNotice}
                    onVinChange={(rawInput) => {
                      const sanitized = sanitizeVinInput(rawInput);
                      setVehicleRows((prev) =>
                        prev.map((r, i) =>
                          i === index
                            ? {
                                ...r,
                                vin: sanitized.cleaned,
                                forbiddenVinCharWarning: sanitized.strippedForbiddenChars,
                                onlineDecodeResult: null,
                                onlineLookupNotice: null,
                              }
                            : r
                        )
                      );
                      const decodedNow = decodeVinLocal(sanitized.cleaned);
                      if (hasAnyDecodedData(decodedNow) && sanitized.cleaned.length >= 3) {
                        applyDecodedToEmptyFieldsOnly(index, decodedNow);
                      }
                      setValidationError(null);
                    }}
                    onClearVin={() =>
                      setVehicleRows((prev) =>
                        prev.map((r, i) =>
                          i === index
                            ? {
                                ...r,
                                vin: '',
                                forbiddenVinCharWarning: false,
                                onlineDecodeResult: null,
                                onlineLookupNotice: null,
                              }
                            : r
                        )
                      )
                    }
                    onApplyDecoded={() => handleApplyVinClick(index, activeDecoded)}
                    onLookupOnline={async () => {
                      const currentVin = row.vin;
                      setVehicleRows((prev) =>
                        prev.map((r, i) =>
                          i === index
                            ? { ...r, isLookingUpOnline: true, onlineLookupNotice: null }
                            : r
                        )
                      );
                      const { result, notice } =
                        await lookupVinOnlineWithFallback(currentVin);
                      setVehicleRows((prev) =>
                        prev.map((r, i) => {
                          if (i !== index || r.vin !== result.cleanedVin) return r;
                          return {
                            ...r,
                            isLookingUpOnline: false,
                            onlineDecodeResult: result,
                            onlineLookupNotice: notice,
                          };
                        })
                      );
                      if (hasAnyDecodedData(result)) {
                        applyDecodedToEmptyFieldsOnly(index, result);
                      }
                    }}
                  />

                  {/* Make Chips */}
                  <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-0.5">
                    {FAULT_PRESETS.makes.map((make) => {
                      const selected =
                        row.make.trim().toLowerCase() === make.toLowerCase();
                      return (
                        <button
                          key={make}
                          type="button"
                          onClick={() => {
                            setVehicleRows((prev) =>
                              prev.map((r, i) =>
                                i === index
                                  ? { ...r, make, makeWasManuallyEdited: true }
                                  : r
                              )
                            );
                            setValidationError(null);
                          }}
                          className={`min-h-[40px] shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
                            selected
                              ? 'border-[#8BB7FF] bg-[#1A345B] text-[#EAF0F5]'
                              : 'border-[#344552] bg-[#172027] text-[#A7B6C3]'
                          }`}
                        >
                          {make}
                        </button>
                      );
                    })}
                  </div>

                  <div>
                    <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                      Merk
                    </label>
                    <input
                      type="text"
                      value={row.make}
                      onChange={(e) => {
                        const val = e.target.value;
                        setVehicleRows((prev) =>
                          prev.map((r, i) =>
                            i === index
                              ? { ...r, make: val, makeWasManuallyEdited: true }
                              : r
                          )
                        );
                        setValidationError(null);
                      }}
                      placeholder="bv. Renault, Dacia of ander merk"
                      className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                    />
                  </div>

                  {/* Model Chips */}
                  <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-0.5">
                    {getModelsForMake(row.make).map((model) => {
                      const selected =
                        row.model.trim().toLowerCase() === model.toLowerCase();
                      return (
                        <button
                          key={model}
                          type="button"
                          onClick={() => {
                            setVehicleRows((prev) =>
                              prev.map((r, i) => (i === index ? { ...r, model } : r))
                            );
                            setValidationError(null);
                          }}
                          className={`min-h-[40px] shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
                            selected
                              ? 'border-[#8BB7FF] bg-[#1A345B] text-[#EAF0F5]'
                              : 'border-[#344552] bg-[#172027] text-[#A7B6C3]'
                          }`}
                        >
                          {model}
                        </button>
                      );
                    })}
                  </div>

                  <div>
                    <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                      Model
                    </label>
                    <input
                      type="text"
                      value={row.model}
                      onChange={(e) => {
                        const val = e.target.value;
                        setVehicleRows((prev) =>
                          prev.map((r, i) => (i === index ? { ...r, model: val } : r))
                        );
                        setValidationError(null);
                      }}
                      placeholder="bv. Master, Trafic, Kangoo, Clio, Mégane"
                      className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                    />
                  </div>

                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                    <div>
                      <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                        Bouwjaar / variant
                      </label>
                      <input
                        type="text"
                        value={row.yearOrVariant}
                        onChange={(e) => {
                          const val = e.target.value;
                          setVehicleRows((prev) =>
                            prev.map((r, i) =>
                              i === index ? { ...r, yearOrVariant: val } : r
                            )
                          );
                        }}
                        placeholder="bv. 2019 · 2.3 dCi"
                        className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                        Kenteken (optioneel)
                      </label>
                      <input
                        type="text"
                        value={row.licensePlate}
                        onChange={(e) => {
                          const val = e.target.value.toUpperCase();
                          setVehicleRows((prev) =>
                            prev.map((r, i) =>
                              i === index ? { ...r, licensePlate: val } : r
                            )
                          );
                        }}
                        autoCapitalize="characters"
                        placeholder="V-482-RN"
                        className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 font-mono text-base font-bold uppercase text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                      Klantreferentie / werkbon (optioneel)
                    </label>
                    <input
                      type="text"
                      value={row.customerReference}
                      onChange={(e) => {
                        const val = e.target.value;
                        setVehicleRows((prev) =>
                          prev.map((r, i) =>
                            i === index ? { ...r, customerReference: val } : r
                          )
                        );
                      }}
                      placeholder="bv. Werkbon #412 of klantnaam"
                      className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                    />
                  </div>
                </div>
              );
            })}
          </div>

          <button
            type="button"
            onClick={() =>
              setVehicleRows((prev) => [...prev, createEmptyVehicleRow()])
            }
            className="min-h-[48px] w-full inline-flex items-center justify-center gap-2 rounded-xl border border-[#344552] bg-[#212E37] px-4 py-2.5 text-sm font-semibold text-[#EAF0F5] active:scale-[0.99] transition"
          >
            <Plus className="h-4 w-4 text-[#F5B400]" />
            <span>Extra voertuig / model toevoegen</span>
          </button>
        </section>

        {/* Section 2: System & Part */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title="Systeem & Betrokken onderdeel"
            icon={<Wrench className="h-4 w-4" />}
          />

          <div className="flex flex-wrap gap-2">
            {FAULT_PRESETS.systems.map((system) => {
              const selected =
                systemCategory.trim().toLowerCase() === system.toLowerCase();
              return (
                <button
                  key={system}
                  type="button"
                  onClick={() => setSystemCategory(system)}
                  className={`min-h-[44px] rounded-xl border px-3.5 py-2 text-xs font-bold transition active:scale-95 ${
                    selected
                      ? 'border-[#F5B400] bg-[#F5B400] text-[#162127]'
                      : 'border-[#344552] bg-[#0F151A] text-[#D2DCE5]'
                  }`}
                >
                  {system}
                </button>
              );
            })}
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Systeem (of eigen keuze)
            </label>
            <input
              type="text"
              value={systemCategory}
              onChange={(e) => setSystemCategory(e.target.value)}
              className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 text-base text-[#EAF0F5] focus:border-[#F5B400] focus:outline-none"
            />
          </div>

          <div>
            <div className="mb-1.5 text-xs font-semibold text-[#A7B6C3]">
              Veelvoorkomende onderdelen
            </div>
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-1">
              {FAULT_PRESETS.commonParts.map((part) => (
                <button
                  key={part}
                  type="button"
                  onClick={() => {
                    setAffectedPart((prev) => {
                      if (!prev.trim()) return part;
                      if (prev.toLowerCase().includes(part.toLowerCase())) return prev;
                      return `${prev}, ${part}`;
                    });
                    setValidationError(null);
                  }}
                  className="min-h-[40px] shrink-0 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-medium text-[#EAF0F5] active:scale-95"
                >
                  + {part}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Betrokken onderdeel
            </label>
            <input
              type="text"
              value={affectedPart}
              onChange={(e) => {
                setAffectedPart(e.target.value);
                setValidationError(null);
              }}
              placeholder="bv. Airbagmodule, stekker, sensor, kabelboom"
              className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
            />
          </div>
        </section>

        {/* Section 3: DTC Codes */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title="DTC-foutcode(s) & Omschrijving"
            icon={<Code2 className="h-4 w-4" />}
          />
          <p className="text-xs text-[#A7B6C3]">
            Elke foutcode wordt apart opgeslagen voor snel zoeken en gestructureerde JSON-export.
          </p>

          <div className="space-y-3">
            {dtcRows.map((row, index) => (
              <div
                key={row.id}
                className="rounded-xl border border-[#344552] bg-[#0F151A] p-3.5 space-y-2.5"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold uppercase tracking-wide text-[#F5B400]">
                    DTC #{index + 1}
                  </span>
                  {dtcRows.length > 1 && (
                    <button
                      type="button"
                      onClick={() =>
                        setDtcRows((prev) => prev.filter((_, i) => i !== index))
                      }
                      aria-label="DTC-code verwijderen"
                      className="flex h-10 w-10 items-center justify-center rounded-lg text-[#F87171] hover:bg-[#212E37]"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>

                <div className="no-scrollbar flex items-center gap-1.5 overflow-x-auto pb-0.5">
                  {FAULT_PRESETS.dtcPrefixes.map((prefix) => (
                    <button
                      key={prefix}
                      type="button"
                      onClick={() =>
                        setDtcRows((prev) =>
                          prev.map((d, i) =>
                            i === index && !d.code.trim() ? { ...d, code: prefix } : d
                          )
                        )
                      }
                      className="min-h-[38px] shrink-0 rounded-lg border border-[#344552] bg-[#212E37] px-3 py-1 font-mono text-xs font-bold text-[#F5B400] active:scale-95"
                    >
                      {prefix}
                    </button>
                  ))}
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                    DTC-code
                  </label>
                  <input
                    type="text"
                    value={row.code}
                    onChange={(e) => {
                      const val = e.target.value.toUpperCase();
                      setDtcRows((prev) =>
                        prev.map((d, i) => (i === index ? { ...d, code: val } : d))
                      );
                      setValidationError(null);
                    }}
                    autoCapitalize="characters"
                    placeholder="bv. DF001, P20EE, B1001"
                    className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#172027] px-3.5 font-mono text-base font-bold uppercase text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                  />
                </div>

                <div>
                  <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
                    Omschrijving DTC-code
                  </label>
                  <textarea
                    rows={2}
                    value={row.description}
                    onChange={(e) => {
                      const val = e.target.value;
                      setDtcRows((prev) =>
                        prev.map((d, i) =>
                          i === index ? { ...d, description: val } : d
                        )
                      );
                    }}
                    placeholder="bv. Rekeneenheid airbag — interne fout"
                    className="w-full rounded-xl border border-[#344552] bg-[#172027] p-3 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
                  />
                </div>
              </div>
            ))}
          </div>

          <button
            type="button"
            onClick={() =>
              setDtcRows((prev) => [
                ...prev,
                { id: generateUuid(), code: '', description: '' },
              ])
            }
            className="min-h-[48px] w-full inline-flex items-center justify-center gap-2 rounded-xl border border-[#344552] bg-[#212E37] px-4 py-2.5 text-sm font-semibold text-[#EAF0F5] active:scale-[0.99] transition"
          >
            <Plus className="h-4 w-4 text-[#F5B400]" />
            <span>Extra DTC-code toevoegen</span>
          </button>
        </section>

        {/* Section 4: Diagnosis & Solution */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title="Diagnose & Werkzaamheden"
            icon={<Stethoscope className="h-4 w-4" />}
          />

          <div>
            <div className="mb-1.5 text-xs font-semibold text-[#A7B6C3]">
              Snelle symptomen
            </div>
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-1">
              {FAULT_PRESETS.commonSymptoms.map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() => {
                    setSymptoms((prev) =>
                      prev.trim() ? `${prev}; ${preset}` : preset
                    );
                    setValidationError(null);
                  }}
                  className="min-h-[40px] shrink-0 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-medium text-[#EAF0F5] active:scale-95"
                >
                  + {preset}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Symptomen / klachtbeschrijving
            </label>
            <textarea
              rows={3}
              value={symptoms}
              onChange={(e) => {
                setSymptoms(e.target.value);
                setValidationError(null);
              }}
              placeholder="bv. Lampje airbag brandt continu op dashboard"
              className="w-full rounded-xl border border-[#344552] bg-[#0F151A] p-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
            />
          </div>

          <div>
            <div className="mb-1.5 text-xs font-semibold text-[#A7B6C3]">
              Snelle vermoedelijke oorzaken
            </div>
            <div className="no-scrollbar flex items-center gap-2 overflow-x-auto pb-1">
              {FAULT_PRESETS.commonCauses.map((preset) => (
                <button
                  key={preset}
                  type="button"
                  onClick={() =>
                    setSuspectedCause((prev) =>
                      prev.trim() ? `${prev}; ${preset}` : preset
                    )
                  }
                  className="min-h-[40px] shrink-0 rounded-xl border border-[#344552] bg-[#212E37] px-3 py-1.5 text-xs font-medium text-[#EAF0F5] active:scale-95"
                >
                  + {preset}
                </button>
              ))}
            </div>
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Oorzaak / vermoedelijke oorzaak
            </label>
            <textarea
              rows={3}
              value={suspectedCause}
              onChange={(e) => setSuspectedCause(e.target.value)}
              placeholder="bv. Mogelijke waterinsijpeling bij stekkerverbinding"
              className="w-full rounded-xl border border-[#344552] bg-[#0F151A] p-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Uitgevoerde oplossing / herstelling
            </label>
            <textarea
              rows={3}
              value={finalSolution}
              onChange={(e) => setFinalSolution(e.target.value)}
              placeholder="Laat leeg indien nog in te vullen"
              className="w-full rounded-xl border border-[#344552] bg-[#0F151A] p-3.5 text-base text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
            />
          </div>
        </section>

        {/* Section 5: Status & Date */}
        <section className="rounded-2xl border border-[#2B3B47] bg-[#172027] p-4 space-y-3">
          <SectionHeader
            title="Status & Datum"
            icon={<Calendar className="h-4 w-4" />}
          />

          <div className="grid grid-cols-3 gap-2">
            {FAULT_STATUS_OPTIONS.map((opt) => {
              const selected = status === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => setStatus(opt.value)}
                  className={`min-h-[48px] rounded-xl border px-2 py-2 text-xs font-bold transition active:scale-95 ${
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

          <div>
            <label className="mb-1 block text-xs font-semibold text-[#A7B6C3]">
              Datum storing ({formatDisplayDate(faultDateIso)})
            </label>
            <input
              type="date"
              value={faultDateIso}
              onChange={(e) => setFaultDateIso(e.target.value || todayIsoDate())}
              className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 text-base text-[#EAF0F5] focus:border-[#F5B400] focus:outline-none"
            />
          </div>
        </section>

        {/* Save Action */}
        <button
          type="button"
          onClick={attemptSave}
          className="min-h-[56px] w-full inline-flex items-center justify-center gap-2 rounded-2xl bg-[#F5B400] px-5 py-3.5 font-display text-base font-bold text-[#162127] shadow-lg active:scale-[0.99] transition"
        >
          <Check className="h-5 w-5 stroke-[2.5]" />
          <span>
            {isEditing ? 'Wijzigingen opslaan' : 'Storing opslaan in logboek'}
          </span>
        </button>
      </main>

      {/* VIN Overwrite Confirmation Modal */}
      {pendingOverwrite && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4 backdrop-blur-xs">
          <div className="w-full max-w-md rounded-2xl border border-[#344552] bg-[#172027] p-5 shadow-2xl space-y-4">
            <h2 className="font-display text-lg font-bold text-[#EAF0F5]">
              Bestaande invoer overschrijven?
            </h2>
            <p className="text-sm text-[#A7B6C3]">
              De VIN-decoder heeft afwijkende waarden gevonden voor reeds ingevulde velden:
            </p>
            <ul className="space-y-1 rounded-xl border border-[#344552] bg-[#0F151A] p-3 text-xs font-semibold text-[#EAF0F5]">
              {pendingOverwrite.conflicts.map((item) => (
                <li key={item}>• {item}</li>
              ))}
            </ul>
            <p className="text-xs text-[#A7B6C3]">
              Wil je deze velden overschrijven of alleen lege velden aanvullen?
            </p>
            <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
              <button
                type="button"
                onClick={() => setPendingOverwrite(null)}
                className="min-h-[46px] rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 py-2 text-xs font-semibold text-[#A7B6C3]"
              >
                Annuleren
              </button>
              <button
                type="button"
                onClick={() => {
                  applyDecodedToEmptyFieldsOnly(
                    pendingOverwrite.rowIndex,
                    pendingOverwrite.decoded
                  );
                  setPendingOverwrite(null);
                }}
                className="min-h-[46px] rounded-xl border border-[#344552] bg-[#212E37] px-3.5 py-2 text-xs font-semibold text-[#EAF0F5]"
              >
                Alleen lege vullen
              </button>
              <button
                type="button"
                onClick={() => {
                  applyDecodedWithOverwrite(
                    pendingOverwrite.rowIndex,
                    pendingOverwrite.decoded
                  );
                  setPendingOverwrite(null);
                }}
                className="min-h-[46px] rounded-xl bg-[#F5B400] px-4 py-2 text-xs font-bold text-[#162127]"
              >
                Overschrijven
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
