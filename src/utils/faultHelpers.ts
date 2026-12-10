import { FaultRecord, FaultVehicleItem, getStatusLabel } from '../types/fault';
import { formatDisplayDate } from './dateTime';

export function getVehicleShortLabel(v: FaultVehicleItem): string {
  const combined = [v.make.trim(), v.model.trim()].filter(Boolean).join(' ');
  return combined || 'Onbekend voertuig';
}

export function getVehicleFullLabel(v: FaultVehicleItem): string {
  let out = getVehicleShortLabel(v);
  if (v.yearOrVariant.trim()) {
    out += ` (${v.yearOrVariant.trim()})`;
  }
  if (v.licensePlate.trim()) {
    out += ` · ${v.licensePlate.trim().toUpperCase()}`;
  }
  if (v.vin.trim()) {
    out += ` · VIN ${v.vin.trim().toUpperCase()}`;
  }
  return out;
}

export function getFaultVehicleTitle(record: FaultRecord): string {
  if (record.vehicles.length === 0) return 'Onbekend voertuig';
  if (record.vehicles.length === 1) return getVehicleShortLabel(record.vehicles[0]);

  const distinctMakes = Array.from(
    new Set(record.vehicles.map((v) => v.make.trim()).filter(Boolean))
  );
  if (distinctMakes.length === 1) {
    const make = distinctMakes[0];
    const models = Array.from(
      new Set(record.vehicles.map((v) => v.model.trim()).filter(Boolean))
    );
    return models.length > 0 ? `${make} ${models.join(' / ')}` : make;
  }
  return Array.from(new Set(record.vehicles.map(getVehicleShortLabel))).join(' · ');
}

export function getFaultVehicleFullTitle(record: FaultRecord): string {
  if (record.vehicles.length <= 1) {
    return record.vehicles[0] ? getVehicleFullLabel(record.vehicles[0]) : 'Onbekend voertuig';
  }
  return record.vehicles.map(getVehicleFullLabel).join('; ');
}

export function matchesFaultQuery(record: FaultRecord, query: string): boolean {
  const q = query.trim().toLowerCase();
  if (!q) return true;
  const tokens = q.split(/\s+/).filter(Boolean);

  const blobParts: string[] = [];
  for (const v of record.vehicles) {
    blobParts.push(
      v.make,
      v.model,
      v.yearOrVariant,
      v.licensePlate,
      v.vin,
      v.customerReference
    );
  }
  blobParts.push(
    record.systemCategory,
    record.affectedPart,
    record.symptoms,
    record.suspectedCause,
    record.finalSolution,
    getStatusLabel(record.status),
    record.faultDateIso
  );
  for (const dtc of record.dtcCodes) {
    blobParts.push(dtc.code, dtc.description);
  }

  const searchableBlob = blobParts.join(' ').toLowerCase();
  return tokens.every((token) => searchableBlob.includes(token));
}

export function matchesFaultVehicleKeyword(record: FaultRecord, keyword: string): boolean {
  const kw = keyword.toLowerCase();
  return record.vehicles.some(
    (v) => v.make.toLowerCase().includes(kw) || v.model.toLowerCase().includes(kw)
  );
}

export function toCopyableSummary(record: FaultRecord): string {
  const lines: string[] = [];
  const primary = record.vehicles[0];
  if (record.vehicles.length <= 1) {
    lines.push(getFaultVehicleFullTitle(record));
    if (primary?.customerReference?.trim()) {
      lines.push(`Klantreferentie: ${primary.customerReference.trim()}`);
    }
  } else {
    lines.push(
      `Voertuigen (${record.vehicles.length}): ${record.vehicles.map(getVehicleFullLabel).join('; ')}`
    );
  }

  lines.push(
    `Datum: ${formatDisplayDate(record.faultDateIso)} | Status: ${getStatusLabel(record.status)}`
  );
  if (record.systemCategory.trim()) lines.push(`Systeem: ${record.systemCategory.trim()}`);
  if (record.affectedPart.trim()) lines.push(`Onderdeel: ${record.affectedPart.trim()}`);

  if (record.dtcCodes.length > 0) {
    const dtcText = record.dtcCodes
      .map((dtc) =>
        dtc.description.trim() ? `${dtc.code} (${dtc.description.trim()})` : dtc.code
      )
      .join('; ');
    lines.push(`DTC: ${dtcText}`);
  } else {
    lines.push('DTC: Geen code geregistreerd');
  }

  lines.push(`Symptoom: ${record.symptoms.trim() || 'Niet ingevuld'}`);
  lines.push(`Vermoedelijke oorzaak: ${record.suspectedCause.trim() || 'Nog te onderzoeken'}`);
  lines.push(`Oplossing: ${record.finalSolution.trim() || 'Nog in te vullen'}`);

  return lines.join('\n');
}
