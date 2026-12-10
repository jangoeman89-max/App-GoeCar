import Dexie, { type Table } from 'dexie';
import { FaultRecord, FaultStatus } from '../types/fault';
import { nowIsoUtc } from '../utils/dateTime';
import { getStarterSeedRecords } from './seedData';

interface MetaEntry {
  key: string;
  value: string;
}

class GoeCarDatabase extends Dexie {
  faults!: Table<FaultRecord, string>;
  meta!: Table<MetaEntry, string>;

  constructor() {
    super('GoeCarStoringLogDB');
    // Indexed by id (UUID), updatedAtIso (for future sync), faultDateIso, status, systemCategory
    this.version(1).stores({
      faults: 'id, updatedAtIso, faultDateIso, status, systemCategory',
      meta: 'key',
    });
  }
}

export const db = new GoeCarDatabase();

const SEED_FLAG_KEY = 'initial_seed_v1_done';

export async function ensureInitialSeedIfNeeded(): Promise<void> {
  await db.transaction('rw', db.faults, db.meta, async () => {
    const flag = await db.meta.get(SEED_FLAG_KEY);
    if (flag?.value === 'true') return;

    const count = await db.faults.count();
    if (count === 0) {
      await db.faults.bulkPut(getStarterSeedRecords());
    }
    await db.meta.put({ key: SEED_FLAG_KEY, value: 'true' });
  });
}

export async function saveFaultRecord(record: FaultRecord): Promise<void> {
  const now = nowIsoUtc();
  await db.faults.put({
    ...record,
    createdAtIso: record.createdAtIso || now,
    updatedAtIso: now,
  });
}

export async function updateFaultStatusById(id: string, status: FaultStatus): Promise<void> {
  await db.faults.update(id, {
    status,
    updatedAtIso: nowIsoUtc(),
  });
}

export async function deleteFaultById(id: string): Promise<void> {
  await db.faults.delete(id);
}

export async function getAllFaultsSorted(): Promise<FaultRecord[]> {
  const all = await db.faults.toArray();
  return all.sort((a, b) => {
    const dateCmp = b.faultDateIso.localeCompare(a.faultDateIso);
    if (dateCmp !== 0) return dateCmp;
    return b.updatedAtIso.localeCompare(a.updatedAtIso);
  });
}

export async function applyImportedFaults(
  records: FaultRecord[],
  replaceExisting: boolean
): Promise<void> {
  await db.transaction('rw', db.faults, db.meta, async () => {
    if (replaceExisting) {
      await db.faults.clear();
    }
    if (records.length > 0) {
      await db.faults.bulkPut(records);
    }
    await db.meta.put({ key: SEED_FLAG_KEY, value: 'true' });
  });
}
