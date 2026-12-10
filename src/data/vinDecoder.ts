export type VinValidationStatus =
  | 'EMPTY'
  | 'INCOMPLETE'
  | 'VALID_LENGTH_ISO_CHECK_PASSED'
  | 'VALID_LENGTH_EU_FORMAT';

export const VIN_VALIDATION_LABELS: Record<VinValidationStatus, string> = {
  EMPTY: 'Optioneel chassisnummer (17 tekens)',
  INCOMPLETE: 'Onvolledig VIN',
  VALID_LENGTH_ISO_CHECK_PASSED: 'Geldig VIN (ISO 3779 controlecijfer klopt)',
  VALID_LENGTH_EU_FORMAT: 'Volledig VIN (17 tekens · Europees/fabrieksformaat)',
};

export interface SanitizedVinInput {
  cleaned: string;
  strippedForbiddenChars: boolean;
}

export interface VinDecodeResult {
  cleanedVin: string;
  validationStatus: VinValidationStatus;
  region: string;
  countryHint: string;
  make: string;
  modelHint: string;
  modelYearHint: string;
  bodyOrEngineHint: string;
  plantHint: string;
  sourceLabel: string;
}

const VALID_VIN_CHAR_REGEX = /^[A-HJ-NPR-Z0-9]$/;
const FORBIDDEN_LETTERS = new Set(['I', 'O', 'Q']);
const ISO_WEIGHTS = [8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2];

const ISO_TRANSLITERATION: Record<string, number> = {
  A: 1, B: 2, C: 3, D: 4, E: 5, F: 6, G: 7, H: 8,
  J: 1, K: 2, L: 3, M: 4, N: 5, P: 7, R: 9,
  S: 2, T: 3, U: 4, V: 5, W: 6, X: 7, Y: 8, Z: 9,
};

interface WmiInfo {
  make: string;
  country: string;
  defaultBodyHint?: string;
}

const WMI_TABLE: Record<string, WmiInfo> = {
  VF1: { make: 'Renault', country: 'Frankrijk' },
  VF2: { make: 'Renault', country: 'Frankrijk', defaultBodyHint: 'Speciale carrosserie' },
  VF6: { make: 'Renault', country: 'Frankrijk', defaultBodyHint: 'Bedrijfswagen / Truck' },
  VSY: { make: 'Renault', country: 'Spanje' },
  VN1: { make: 'Renault', country: 'Frankrijk (Batilly)', defaultBodyHint: 'Bestelwagen' },
  UU1: { make: 'Dacia', country: 'Roemenië' },
  VNV: { make: 'Nissan', country: 'Europa' },
  VSK: { make: 'Nissan', country: 'Spanje', defaultBodyHint: 'Bedrijfswagen' },
  SJN: { make: 'Nissan', country: 'Verenigd Koninkrijk' },
  JN1: { make: 'Nissan', country: 'Japan' },
  VF3: { make: 'Peugeot', country: 'Frankrijk' },
  VR3: { make: 'Peugeot', country: 'Frankrijk' },
  VF7: { make: 'Citroën', country: 'Frankrijk' },
  VR7: { make: 'Citroën', country: 'Frankrijk' },
  VR1: { make: 'DS Automobiles', country: 'Frankrijk' },
  W0L: { make: 'Opel', country: 'Duitsland' },
  W0V: { make: 'Opel', country: 'Duitsland' },
  VXK: { make: 'Opel', country: 'Frankrijk / Stellantis' },
  WVW: { make: 'Volkswagen', country: 'Duitsland', defaultBodyHint: 'Personenauto' },
  WV1: { make: 'Volkswagen', country: 'Duitsland', defaultBodyHint: 'Bedrijfswagen' },
  WV2: { make: 'Volkswagen', country: 'Duitsland', defaultBodyHint: 'Transporter / Bus' },
  WVG: { make: 'Volkswagen', country: 'Duitsland', defaultBodyHint: 'SUV / MPV' },
  WAU: { make: 'Audi', country: 'Duitsland' },
  WBA: { make: 'BMW', country: 'Duitsland' },
  WBS: { make: 'BMW', country: 'Duitsland', defaultBodyHint: 'M-serie' },
  WDB: { make: 'Mercedes-Benz', country: 'Duitsland' },
  WDF: { make: 'Mercedes-Benz', country: 'Duitsland', defaultBodyHint: 'Bestelwagen' },
  W1V: { make: 'Mercedes-Benz', country: 'Duitsland', defaultBodyHint: 'Bestelwagen / Sprinter / Vito' },
  W1W: { make: 'Mercedes-Benz', country: 'Duitsland', defaultBodyHint: 'Combi / Tourer' },
  W1N: { make: 'Mercedes-Benz', country: 'Duitsland', defaultBodyHint: 'SUV' },
  WF0: { make: 'Ford', country: 'Duitsland / Europa' },
  SFA: { make: 'Ford', country: 'Verenigd Koninkrijk' },
  YV1: { make: 'Volvo', country: 'Zweden' },
  YV4: { make: 'Volvo', country: 'Zweden', defaultBodyHint: 'SUV' },
  TMB: { make: 'Škoda', country: 'Tsjechië' },
  VSS: { make: 'SEAT', country: 'Spanje' },
  ZFA: { make: 'Fiat', country: 'Italië' },
  ZFF: { make: 'Ferrari', country: 'Italië' },
  KMH: { make: 'Hyundai', country: 'Zuid-Korea' },
  TMA: { make: 'Hyundai', country: 'Tsjechië' },
  KNA: { make: 'Kia', country: 'Zuid-Korea' },
  KNE: { make: 'Kia', country: 'Zuid-Korea' },
  U5Y: { make: 'Kia', country: 'Slowakije' },
  SB1: { make: 'Toyota', country: 'Verenigd Koninkrijk' },
  JTD: { make: 'Toyota', country: 'Japan' },
  YAR: { make: 'Toyota', country: 'Europa / België' },
  '1FA': { make: 'Ford', country: 'Verenigde Staten' },
  '1FT': { make: 'Ford', country: 'Verenigde Staten', defaultBodyHint: 'Bedrijfswagen / Pick-up' },
  '5YJ': { make: 'Tesla', country: 'Verenigde Staten', defaultBodyHint: 'Elektrisch' },
  '7SA': { make: 'Tesla', country: 'Verenigde Staten', defaultBodyHint: 'Elektrisch' },
  XP7: { make: 'Tesla', country: 'Duitsland (Berlijn)', defaultBodyHint: 'Elektrisch' },
  LRW: { make: 'Tesla', country: 'China', defaultBodyHint: 'Elektrisch' },
};

const MODERN_YEAR_MAP: Record<string, string> = {
  Y: '2000',
  '1': '2001', '2': '2002', '3': '2003', '4': '2004', '5': '2005',
  '6': '2006', '7': '2007', '8': '2008', '9': '2009',
  A: '2010', B: '2011', C: '2012', D: '2013', E: '2014',
  F: '2015', G: '2016', H: '2017', J: '2018', K: '2019',
  L: '2020', M: '2021', N: '2022', P: '2023', R: '2024',
  S: '2025', T: '2026', V: '2027', W: '2028', X: '2029',
};

const RENAULT_PLANTS: Record<string, string> = {
  B: 'Batilly (SOVAB, Frankrijk)',
  '6': 'Batilly (SOVAB, Frankrijk)',
  S: 'Sandouville (Frankrijk)',
  '4': 'Sandouville (Frankrijk)',
  M: 'Maubeuge (MCA, Frankrijk)',
  Y: 'Maubeuge (MCA, Frankrijk)',
  F: 'Flins (Frankrijk)',
  D: 'Douai (Frankrijk)',
  P: 'Palencia (Spanje)',
  V: 'Valladolid (Spanje)',
  T: 'Bursa (Oyak-Renault)',
  U: 'Novo Mesto (Revoz, Slovenië)',
};

export function sanitizeVinInput(raw: string): SanitizedVinInput {
  let strippedForbiddenChars = false;
  let cleaned = '';
  for (const ch of raw.toUpperCase()) {
    if (/\s/.test(ch) || ch === '-') continue;
    if (FORBIDDEN_LETTERS.has(ch)) {
      strippedForbiddenChars = true;
      continue;
    }
    if (VALID_VIN_CHAR_REGEX.test(ch) && cleaned.length < 17) {
      cleaned += ch;
    }
  }
  return { cleaned, strippedForbiddenChars };
}

export function isIsoCheckDigitValid(vin: string): boolean {
  if (vin.length !== 17) return false;
  let sum = 0;
  for (let i = 0; i < 17; i++) {
    const ch = vin[i];
    let val: number | undefined;
    if (ch >= '0' && ch <= '9') {
      val = Number(ch);
    } else {
      val = ISO_TRANSLITERATION[ch];
    }
    if (val === undefined) return false;
    sum += val * ISO_WEIGHTS[i];
  }
  const remainder = sum % 11;
  const expected = remainder === 10 ? 'X' : String(remainder);
  return vin[8] === expected;
}

function decodeRegion(firstChar: string): string {
  if (firstChar >= 'A' && firstChar <= 'H') return 'Afrika';
  if (firstChar >= 'J' && firstChar <= 'R') return 'Azië';
  if (firstChar >= 'S' && firstChar <= 'Z') return 'Europa';
  if (firstChar === '1' || firstChar === '4' || firstChar === '5') return 'Noord-Amerika (VS)';
  if (firstChar === '2') return 'Noord-Amerika (Canada)';
  if (firstChar === '3') return 'Noord-Amerika (Mexico)';
  if (firstChar === '6' || firstChar === '7') return 'Oceanië';
  if (firstChar === '8' || firstChar === '9') return 'Zuid-Amerika';
  return '';
}

function decodeCountryHint(vin: string): string {
  if (vin.length < 2) return '';
  const p = vin.slice(0, 2);
  if (['VF', 'VG', 'VH', 'VJ', 'VK', 'VL', 'VM', 'VN', 'VP', 'VR'].includes(p)) return 'Frankrijk';
  if (['VS', 'VT', 'VU', 'VV', 'VW'].includes(p)) return 'Spanje';
  if (p.startsWith('W')) return 'Duitsland';
  if (['UU', 'UV', 'UW', 'UX'].includes(p)) return 'Roemenië';
  if (['SA', 'SB', 'SC', 'SD', 'SE', 'SF', 'SG', 'SH', 'SJ', 'SK', 'SL', 'SM'].includes(p)) return 'Verenigd Koninkrijk';
  if (['YS', 'YT', 'YU', 'YV', 'YW'].includes(p)) return 'Zweden';
  if (['ZA', 'ZB', 'ZC', 'ZD', 'ZE', 'ZF', 'ZG', 'ZH', 'ZJ', 'ZK', 'ZL', 'ZM', 'ZN', 'ZP', 'ZR'].includes(p)) return 'Italië';
  if (['TM', 'TN', 'TP', 'TR'].includes(p)) return 'Tsjechië';
  if (['XL', 'XM', 'XN', 'XP', 'XR'].includes(p)) return 'Nederland';
  if (['YA', 'YB', 'YC', 'YD', 'YE'].includes(p)) return 'België';
  if (p.startsWith('J')) return 'Japan';
  if (p.startsWith('K')) return 'Zuid-Korea';
  if (p.startsWith('1') || p.startsWith('4') || p.startsWith('5')) return 'Verenigde Staten';
  return '';
}

function decodeRenaultVds(vds: string, wmi: string): [string, string] {
  if (wmi === 'VN1') {
    if (vds.startsWith('MA')) return ['Master', 'Bestelwagen / Chassis'];
    if (vds.startsWith('FL') || vds.startsWith('JL')) return ['Trafic', 'Bestelwagen / Combi'];
    return ['', 'Bedrijfswagen (Batilly)'];
  }
  if (vds.startsWith('MA') || vds.startsWith('MB') || vds.startsWith('MC')) {
    return ['Master', 'Bestelwagen / Chassis'];
  }
  if (vds.startsWith('FL') || vds.startsWith('JL') || vds.startsWith('EL')) {
    return ['Trafic', 'Bestelwagen / Combi'];
  }
  if (vds.startsWith('FW') || vds.startsWith('KW') || vds.startsWith('FC') || vds.startsWith('KC')) {
    return ['Kangoo', 'Bestelwagen / MPV'];
  }
  if (vds.startsWith('RFB') || vds.startsWith('RJA') || vds.startsWith('5R') || vds.startsWith('BH')) {
    return ['Clio', 'Hatchback'];
  }
  if (vds.startsWith('RJB') || vds.startsWith('2R')) {
    return ['Captur', 'Crossover / SUV'];
  }
  if (vds.startsWith('RF') || vds.startsWith('KZ') || vds.startsWith('BZ') || vds.startsWith('DZ')) {
    return ['Mégane', 'Hatchback / Estate'];
  }
  if (vds.startsWith('JZ') || vds.startsWith('RFA')) {
    return ['Scénic', 'MPV'];
  }
  if (vds.startsWith('HL')) {
    return ['Kadjar', 'SUV'];
  }
  if (vds.startsWith('AG')) {
    return ['Zoé', 'Elektrisch'];
  }
  return ['', ''];
}

export function decodeVinLocal(rawVin: string): VinDecodeResult {
  const vin = sanitizeVinInput(rawVin).cleaned;
  if (!vin) {
    return {
      cleanedVin: '',
      validationStatus: 'EMPTY',
      region: '',
      countryHint: '',
      make: '',
      modelHint: '',
      modelYearHint: '',
      bodyOrEngineHint: '',
      plantHint: '',
      sourceLabel: 'Lokaal (offline)',
    };
  }

  const validationStatus: VinValidationStatus =
    vin.length < 17
      ? 'INCOMPLETE'
      : isIsoCheckDigitValid(vin)
        ? 'VALID_LENGTH_ISO_CHECK_PASSED'
        : 'VALID_LENGTH_EU_FORMAT';

  const region = decodeRegion(vin[0]);
  let countryHint = decodeCountryHint(vin);
  let make = '';
  let bodyHint = '';

  if (vin.length >= 3) {
    const wmi = vin.slice(0, 3);
    const info = WMI_TABLE[wmi];
    if (info) {
      make = info.make;
      countryHint = info.country;
      bodyHint = info.defaultBodyHint ?? '';
    }
  }

  let modelHint = '';
  if (vin.length >= 5 && (make === 'Renault' || vin.startsWith('VF1') || vin.startsWith('VN1'))) {
    const [mHint, bHint] = decodeRenaultVds(vin.slice(3), vin.slice(0, 3));
    if (mHint) modelHint = mHint;
    if (bHint) bodyHint = bHint;
  }

  const modelYearHint = vin.length >= 10 ? MODERN_YEAR_MAP[vin[9]] ?? '' : '';
  const plantHint =
    vin.length >= 11 && (make === 'Renault' || vin.startsWith('VF1') || vin.startsWith('VN1'))
      ? RENAULT_PLANTS[vin[10]] ?? ''
      : '';

  return {
    cleanedVin: vin,
    validationStatus,
    region,
    countryHint,
    make,
    modelHint,
    modelYearHint,
    bodyOrEngineHint: bodyHint,
    plantHint,
    sourceLabel: 'Lokaal (offline WMI / ISO 3779)',
  };
}

export function hasAnyDecodedData(res: VinDecodeResult): boolean {
  return Boolean(
    res.make ||
      res.modelHint ||
      res.modelYearHint ||
      res.region ||
      res.bodyOrEngineHint ||
      res.plantHint
  );
}

export function getSuggestedYearOrVariant(res: VinDecodeResult): string {
  return [res.modelYearHint, res.bodyOrEngineHint].filter(Boolean).join(' · ');
}

function cleanApiField(value: unknown): string {
  if (typeof value !== 'string') return '';
  const trimmed = value.trim();
  if (!trimmed || trimmed.toLowerCase() === 'null' || trimmed.toLowerCase() === 'not applicable') {
    return '';
  }
  return trimmed;
}

function normalizeMakeName(raw: string): string {
  if (!raw) return '';
  const upper = raw.toUpperCase();
  if (upper === 'RENAULT') return 'Renault';
  if (upper === 'DACIA') return 'Dacia';
  if (upper === 'VOLKSWAGEN') return 'Volkswagen';
  if (upper === 'MERCEDES-BENZ') return 'Mercedes-Benz';
  if (upper === 'BMW') return 'BMW';
  return raw.charAt(0).toUpperCase() + raw.slice(1).toLowerCase();
}

export async function lookupVinOnlineWithFallback(
  rawVin: string
): Promise<{ result: VinDecodeResult; notice: string | null }> {
  const local = decodeVinLocal(rawVin);
  if (local.cleanedVin.length !== 17) {
    return {
      result: local,
      notice: 'Vul eerst alle 17 tekens in voor online opzoeken.',
    };
  }

  if (typeof navigator !== 'undefined' && !navigator.onLine) {
    return {
      result: local,
      notice: 'App is offline — lokale WMI/ISO-decodering gebruikt.',
    };
  }

  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), 5000);

  try {
    const response = await fetch(
      `https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues/${local.cleanedVin}?format=json`,
      {
        headers: { Accept: 'application/json' },
        signal: controller.signal,
      }
    );

    if (!response.ok) {
      return {
        result: local,
        notice: `Online VIN-service tijdelijk niet bereikbaar (HTTP ${response.status}). Lokale decodering gebruikt.`,
      };
    }

    const json = (await response.json()) as { Results?: Array<Record<string, unknown>> };
    const item = json.Results?.[0];
    if (!item) {
      return {
        result: local,
        notice: 'Geen online voertuiggegevens gevonden. Lokale decodering gebruikt.',
      };
    }

    const apiMake = cleanApiField(item.Make);
    const apiModel = cleanApiField(item.Model);
    const apiYear = cleanApiField(item.ModelYear);
    const apiBody = cleanApiField(item.BodyClass);
    const apiFuel = cleanApiField(item.FuelTypePrimary);
    const apiDisplacement = cleanApiField(item.DisplacementL);
    const apiPlantCity = cleanApiField(item.PlantCity);
    const apiPlantCountry = cleanApiField(item.PlantCountry);

    const engineSummary = [
      apiDisplacement ? `${apiDisplacement}L` : '',
      apiFuel,
      apiBody,
    ]
      .filter(Boolean)
      .join(' · ');

    const mergedPlant =
      [apiPlantCity, apiPlantCountry].filter(Boolean).join(', ') || local.plantHint;

    const hasOnlineValues = Boolean(apiMake || apiModel || apiYear);

    const merged: VinDecodeResult = {
      ...local,
      make: normalizeMakeName(apiMake) || local.make,
      modelHint: apiModel || local.modelHint,
      modelYearHint: apiYear || local.modelYearHint,
      bodyOrEngineHint: engineSummary || local.bodyOrEngineHint,
      plantHint: mergedPlant,
      sourceLabel: hasOnlineValues
        ? 'Online (vPIC) + Lokaal'
        : 'Lokaal (geen extra online match)',
    };

    return {
      result: merged,
      notice: hasOnlineValues
        ? null
        : 'Online database had geen extra match voor dit Europese/fabrieks-VIN; lokale decodering gebruikt.',
    };
  } catch {
    return {
      result: local,
      notice: 'Geen internetverbinding of time-out — offline VIN-decodering gebruikt.',
    };
  } finally {
    window.clearTimeout(timeoutId);
  }
}
