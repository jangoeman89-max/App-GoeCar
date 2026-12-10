export type FaultStatus = 'open' | 'in_onderzoek' | 'opgelost';

export interface FaultVehicleItem {
  id: string;
  make: string;
  model: string;
  yearOrVariant: string;
  licensePlate: string;
  vin: string;
  customerReference: string;
}

export interface DtcCodeItem {
  id: string;
  code: string;
  description: string;
}

export interface FaultRecord {
  id: string; // UUID v4 for future central DB sync
  vehicles: FaultVehicleItem[];
  systemCategory: string;
  affectedPart: string;
  dtcCodes: DtcCodeItem[];
  symptoms: string;
  suspectedCause: string;
  finalSolution: string;
  status: FaultStatus;
  faultDateIso: string; // YYYY-MM-DD
  createdAtIso: string; // ISO-8601 UTC
  updatedAtIso: string; // ISO-8601 UTC (used for future sync conflict resolution)
}

export interface FaultFilterState {
  searchQuery: string;
  statusFilter: FaultStatus | null;
  systemFilter: string | null;
  vehicleFilter: string | null;
}

export const FAULT_STATUS_OPTIONS: Array<{
  value: FaultStatus;
  label: string;
}> = [
  { value: 'open', label: 'Open' },
  { value: 'in_onderzoek', label: 'In onderzoek' },
  { value: 'opgelost', label: 'Opgelost' },
];

export function parseFaultStatus(raw?: string | null): FaultStatus {
  const normalized = (raw ?? '')
    .trim()
    .toLowerCase()
    .replace(/\s+/g, '_');

  if (normalized === 'in_onderzoek' || normalized === 'in onderzoek') {
    return 'in_onderzoek';
  }
  if (normalized === 'opgelost' || normalized === 'resolved') {
    return 'opgelost';
  }
  return 'open';
}

export function getStatusLabel(status: FaultStatus): string {
  switch (status) {
    case 'open':
      return 'Open';
    case 'in_onderzoek':
      return 'In onderzoek';
    case 'opgelost':
      return 'Opgelost';
  }
}
