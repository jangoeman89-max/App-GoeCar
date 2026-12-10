import { CheckCircle2, Cloud, Info, Loader2, QrCode, Wand2, X } from 'lucide-react';
import {
  VIN_VALIDATION_LABELS,
  VinDecodeResult,
  hasAnyDecodedData,
} from '../data/vinDecoder';

interface VinDecoderBoxProps {
  vin: string;
  decoded: VinDecodeResult;
  forbiddenCharWarning: boolean;
  isLookingUpOnline: boolean;
  onlineNotice: string | null;
  onVinChange: (raw: string) => void;
  onClearVin: () => void;
  onApplyDecoded: () => void;
  onLookupOnline: () => void;
}

export function VinDecoderBox({
  vin,
  decoded,
  forbiddenCharWarning,
  isLookingUpOnline,
  onlineNotice,
  onVinChange,
  onClearVin,
  onApplyDecoded,
  onLookupOnline,
}: VinDecoderBoxProps) {
  const isComplete = decoded.cleanedVin.length === 17;
  const hasData = hasAnyDecodedData(decoded);

  const counterBadgeClass =
    decoded.validationStatus === 'VALID_LENGTH_ISO_CHECK_PASSED' ||
    decoded.validationStatus === 'VALID_LENGTH_EU_FORMAT'
      ? 'bg-emerald-950/80 text-emerald-300 border-emerald-500/40'
      : decoded.validationStatus === 'INCOMPLETE'
        ? 'bg-amber-950/80 text-amber-300 border-amber-500/40'
        : 'bg-[#212E37] text-[#A7B6C3] border-[#344552]';

  const summaryLines: string[] = [];
  if (decoded.make) summaryLines.push(`Merk: ${decoded.make}`);
  if (decoded.modelHint) summaryLines.push(`Model: ${decoded.modelHint}`);
  if (decoded.modelYearHint) summaryLines.push(`Modeljaar (pos. 10): ${decoded.modelYearHint}`);
  if (decoded.region || decoded.countryHint) {
    const loc = [decoded.countryHint, decoded.region].filter(Boolean).join(' · ');
    summaryLines.push(`Regio: ${loc}`);
  }
  if (decoded.plantHint) summaryLines.push(`Fabriek (pos. 11): ${decoded.plantHint}`);
  if (decoded.bodyOrEngineHint) summaryLines.push(`Type/carrosserie: ${decoded.bodyOrEngineHint}`);

  return (
    <div className="rounded-xl border border-[#344552] bg-[#172027] p-3 space-y-2.5">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <QrCode className="h-4 w-4 text-[#8BB7FF]" />
          <span className="text-sm font-semibold text-[#EAF0F5]">
            VIN-decoder (chassisnummer)
          </span>
        </div>
        <span
          className={`rounded-full border px-2.5 py-0.5 font-mono text-[11px] font-bold ${counterBadgeClass}`}
        >
          {vin.length} / 17
        </span>
      </div>

      <div className="relative">
        <input
          type="text"
          value={vin}
          onChange={(e) => onVinChange(e.target.value)}
          placeholder="bv. VF1MA000161234567"
          autoCapitalize="characters"
          autoComplete="off"
          spellCheck={false}
          maxLength={24}
          aria-label="VIN chassisnummer"
          className="min-h-[48px] w-full rounded-xl border border-[#344552] bg-[#0F151A] px-3.5 pr-11 font-mono text-base font-bold tracking-wider text-[#EAF0F5] placeholder-[#6E8090] focus:border-[#F5B400] focus:outline-none"
        />
        {vin.length > 0 && (
          <button
            type="button"
            onClick={onClearVin}
            aria-label="VIN wissen"
            className="absolute right-1.5 top-1/2 -translate-y-1/2 flex h-10 w-10 items-center justify-center rounded-lg text-[#A7B6C3] hover:bg-[#212E37] hover:text-[#EAF0F5]"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      <div className="flex items-start gap-2 text-xs">
        {isComplete ? (
          <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-400" />
        ) : (
          <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#A7B6C3]" />
        )}
        <span
          className={
            forbiddenCharWarning
              ? 'text-red-300'
              : isComplete
                ? 'text-emerald-300'
                : 'text-[#A7B6C3]'
          }
        >
          {forbiddenCharWarning
            ? 'Letters I, O en Q komen niet voor in een VIN en zijn automatisch overgeslagen.'
            : decoded.validationStatus === 'INCOMPLETE'
              ? `Nog ${17 - vin.length} tekens voor volledig VIN (WMI-herkenning vanaf 3 tekens).`
              : VIN_VALIDATION_LABELS[decoded.validationStatus]}
        </span>
      </div>

      {hasData && (
        <div className="rounded-xl border border-[#3B6BB8]/40 bg-[#1A345B]/40 p-3 space-y-2.5">
          <div className="text-[11px] font-bold uppercase tracking-wide text-[#8BB7FF]">
            Herkend uit VIN · {decoded.sourceLabel}
          </div>
          <div className="space-y-0.5 text-xs leading-relaxed text-[#EAF0F5]">
            {summaryLines.map((line) => (
              <div key={line}>{line}</div>
            ))}
          </div>

          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <button
              type="button"
              onClick={onApplyDecoded}
              className="min-h-[48px] flex items-center justify-center gap-2 rounded-xl border border-[#8BB7FF]/45 bg-[#212E37] px-3 py-2 text-sm font-semibold text-[#EAF0F5] active:scale-[0.99] transition"
            >
              <Wand2 className="h-4 w-4 text-[#F5B400]" />
              <span>Velden invullen</span>
            </button>
            <button
              type="button"
              onClick={onLookupOnline}
              disabled={!isComplete || isLookingUpOnline}
              className="min-h-[48px] flex items-center justify-center gap-2 rounded-xl border border-[#344552] bg-[#0F151A] px-3 py-2 text-sm font-semibold text-[#EAF0F5] disabled:opacity-45 active:scale-[0.99] transition"
            >
              {isLookingUpOnline ? (
                <Loader2 className="h-4 w-4 animate-spin text-[#8BB7FF]" />
              ) : (
                <Cloud className="h-4 w-4 text-[#8BB7FF]" />
              )}
              <span>{isLookingUpOnline ? 'Zoeken…' : 'Online aanvullen'}</span>
            </button>
          </div>
        </div>
      )}

      {onlineNotice && (
        <p className="text-xs text-[#A7B6C3]">{onlineNotice}</p>
      )}
    </div>
  );
}
