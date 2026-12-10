import { FaultRecord, parseFaultStatus } from '../types/fault';
import { generateUuid, nowIsoUtc, todayIsoDate } from '../utils/dateTime';
import { sanitizeVinInput } from './vinDecoder';

export const CURRENT_SCHEMA_VERSION = 3;
export const FORMAT_IDENTIFIER = 'storinglog-portal-v3';

export interface VehicleJson {
  make: string;
  model: string;
  yearOrVariant: string;
  licensePlate: string;
  vin: string;
  customerReference: string;
}

export interface DtcCodeJson {
  code: string;
  description: string;
}

export interface FaultEntryJson {
  id: string;
  vehicle: VehicleJson;
  vehicles: VehicleJson[];
  systemCategory: string;
  affectedPart: string;
  dtcCodes: DtcCodeJson[];
  symptoms: string;
  suspectedCause: string;
  finalSolution: string;
  status: string;
  faultDate: string;
  createdAt: string;
  updatedAt: string;
}

export interface FaultLogExportDocument {
  schemaVersion: number;
  format: string;
  appName: string;
  exportedAt: string;
  anonymizedForKnowledgeBase: boolean;
  entriesCount: number;
  entries: FaultEntryJson[];
}

export interface ParsedImportBundle {
  schemaVersion: number;
  format: string;
  exportedAt: string;
  anonymizedForKnowledgeBase: boolean;
  records: FaultRecord[];
}

export function serializeFaultsToJson(
  records: FaultRecord[],
  omitSensitiveVehicleIdentifiers = false,
  exportedAt = nowIsoUtc()
): string {
  const entries: FaultEntryJson[] = records.map((record) => {
    const vehicleJsonList: VehicleJson[] = record.vehicles.map((v) => ({
      make: v.make,
      model: v.model,
      yearOrVariant: v.yearOrVariant,
      licensePlate: omitSensitiveVehicleIdentifiers ? '' : v.licensePlate,
      vin: omitSensitiveVehicleIdentifiers ? '' : v.vin,
      customerReference: omitSensitiveVehicleIdentifiers ? '' : v.customerReference,
    }));

    const primaryVehicle: VehicleJson = vehicleJsonList[0] ?? {
      make: '',
      model: '',
      yearOrVariant: '',
      licensePlate: '',
      vin: '',
      customerReference: '',
    };

    return {
      id: record.id,
      vehicle: primaryVehicle,
      vehicles: vehicleJsonList,
      systemCategory: record.systemCategory,
      affectedPart: record.affectedPart,
      dtcCodes: record.dtcCodes.map((dtc) => ({
        code: dtc.code,
        description: dtc.description,
      })),
      symptoms: record.symptoms,
      suspectedCause: record.suspectedCause,
      finalSolution: record.finalSolution,
      status: record.status,
      faultDate: record.faultDateIso,
      createdAt: record.createdAtIso,
      updatedAt: record.updatedAtIso,
    };
  });

  const document: FaultLogExportDocument = {
    schemaVersion: CURRENT_SCHEMA_VERSION,
    format: FORMAT_IDENTIFIER,
    appName: 'GoeCar StoringLog',
    exportedAt,
    anonymizedForKnowledgeBase: omitSensitiveVehicleIdentifiers,
    entriesCount: entries.length,
    entries,
  };

  return JSON.stringify(document, null, 2);
}

export function parseAndValidateImportJson(
  rawJson: string
): { ok: true; bundle: ParsedImportBundle } | { ok: false; error: string } {
  if (!rawJson.trim()) {
    return { ok: false, error: 'Het gekozen JSON-bestand is leeg.' };
  }

  try {
    const parsed = JSON.parse(rawJson) as Partial<FaultLogExportDocument> | FaultEntryJson[];

    let docSchemaVersion = CURRENT_SCHEMA_VERSION;
    let docFormat = FORMAT_IDENTIFIER;
    let docExportedAt = '';
    let docAnonymized = false;
    let rawEntries: Partial<FaultEntryJson>[] = [];

    if (Array.isArray(parsed)) {
      rawEntries = parsed;
    } else if (parsed && typeof parsed === 'object') {
      if (parsed.schemaVersion !== undefined && parsed.schemaVersion < 1) {
        return {
          ok: false,
          error: `Ongeldig schemaVersion (${parsed.schemaVersion}) in JSON.`,
        };
      }
      docSchemaVersion = parsed.schemaVersion ?? CURRENT_SCHEMA_VERSION;
      docFormat = parsed.format ?? FORMAT_IDENTIFIER;
      docExportedAt = parsed.exportedAt ?? '';
      docAnonymized = Boolean(parsed.anonymizedForKnowledgeBase);
      rawEntries = Array.isArray(parsed.entries) ? parsed.entries : [];
    } else {
      return { ok: false, error: 'Kon het JSON-document niet uitlezen.' };
    }

    if (rawEntries.length === 0) {
      return {
        ok: false,
        error: 'Het JSON-bestand bevat geen storingen (entries is leeg).',
      };
    }

    const now = nowIsoUtc();
    const today = todayIsoDate();

    const records: FaultRecord[] = rawEntries.map((entry) => {
      const faultId = (entry.id ?? '').trim() || generateUuid();

      const candidateVehicles: Partial<VehicleJson>[] =
        Array.isArray(entry.vehicles) && entry.vehicles.length > 0
          ? entry.vehicles
          : entry.vehicle &&
              (entry.vehicle.make || entry.vehicle.model || entry.vehicle.vin)
            ? [entry.vehicle]
            : [];

      const vehicles = candidateVehicles
        .filter((v) => Boolean(v.make?.trim() || v.model?.trim() || v.vin?.trim()))
        .map((v) => ({
          id: generateUuid(),
          make: (v.make ?? '').trim(),
          model: (v.model ?? '').trim(),
          yearOrVariant: (v.yearOrVariant ?? '').trim(),
          licensePlate: (v.licensePlate ?? '').trim().toUpperCase(),
          vin: sanitizeVinInput(v.vin ?? '').cleaned,
          customerReference: (v.customerReference ?? '').trim(),
        }));

      const dtcCodes = (Array.isArray(entry.dtcCodes) ? entry.dtcCodes : [])
        .filter((d) => Boolean(d.code?.trim() || d.description?.trim()))
        .map((d) => ({
          id: generateUuid(),
          code: (d.code ?? '').trim().toUpperCase(),
          description: (d.description ?? '').trim(),
        }));

      return {
        id: faultId,
        vehicles,
        systemCategory: (entry.systemCategory ?? '').trim(),
        affectedPart: (entry.affectedPart ?? '').trim(),
        dtcCodes,
        symptoms: (entry.symptoms ?? '').trim(),
        suspectedCause: (entry.suspectedCause ?? '').trim(),
        finalSolution: (entry.finalSolution ?? '').trim(),
        status: parseFaultStatus(entry.status),
        faultDateIso: (entry.faultDate ?? '').trim() || today,
        createdAtIso: (entry.createdAt ?? '').trim() || now,
        updatedAtIso: (entry.updatedAt ?? '').trim() || now,
      };
    });

    return {
      ok: true,
      bundle: {
        schemaVersion: docSchemaVersion,
        format: docFormat,
        exportedAt: docExportedAt,
        anonymizedForKnowledgeBase: docAnonymized,
        records,
      },
    };
  } catch (err) {
    const msg = err instanceof Error ? err.message : 'onbekende fout';
    return {
      ok: false,
      error: `Ongeldig JSON-formaat voor StoringLog: ${msg}`,
    };
  }
}

export function getSampleSchemaPreview(omitSensitiveVehicleIdentifiers = false): string {
  const example: FaultRecord = {
    id: 'a4f8c1d0-72b4-4e1a-9a51-000000000001',
    vehicles: [
      {
        id: 'veh-1',
        make: 'Renault',
        model: 'Master',
        yearOrVariant: '2019 · III 2.3 dCi',
        licensePlate: 'V-482-RN',
        vin: 'VF1MA000161234567',
        customerReference: 'Werkbon #412',
      },
    ],
    systemCategory: 'Airbag/SRS',
    affectedPart: 'Airbagmodule',
    dtcCodes: [
      {
        id: 'dtc-1',
        code: 'DF001',
        description: 'Rekeneenheid airbag — interne fout',
      },
    ],
    symptoms: 'Lampje airbag brandt',
    suspectedCause: 'Mogelijke waterinsijpeling',
    finalSolution: '',
    status: 'open',
    faultDateIso: todayIsoDate(),
    createdAtIso: nowIsoUtc(),
    updatedAtIso: nowIsoUtc(),
  };

  return serializeFaultsToJson([example], omitSensitiveVehicleIdentifiers);
}
