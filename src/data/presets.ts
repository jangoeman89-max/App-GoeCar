export const FAULT_PRESETS = {
  makes: [
    'Renault',
    'Dacia',
    'Nissan',
    'Peugeot',
    'Opel',
    'Volkswagen',
    'Ford',
    'Mercedes-Benz',
  ],
  modelsByMake: {
    Renault: ['Master', 'Trafic', 'Kangoo', 'Clio', 'Mégane', 'Captur', 'Scénic', 'Kadjar'],
    Dacia: ['Dokker', 'Duster', 'Sandero', 'Jogger', 'Lodgy'],
    Nissan: ['NV400', 'NV300', 'Primastar', 'Qashqai', 'Townstar'],
    Peugeot: ['Boxer', 'Expert', 'Partner', '208', '308'],
    Opel: ['Movano', 'Vivaro', 'Combo', 'Corsa', 'Astra'],
    Volkswagen: ['Crafter', 'Transporter', 'Caddy', 'Golf', 'Passat'],
    Ford: ['Transit', 'Transit Custom', 'Connect', 'Focus'],
    'Mercedes-Benz': ['Sprinter', 'Vito', 'Citan', 'A-Klasse'],
  } as Record<string, string[]>,
  systems: [
    'Airbag/SRS',
    'Motor',
    'Injectie',
    'AdBlue',
    'Elektriciteit',
    'Remmen',
    'Carrosserie',
    'Transmissie',
    'Airco/HVAC',
    'Overig',
  ],
  commonParts: [
    'Airbagmodule',
    'Stekker',
    'Sensor',
    'Kabelboom',
    'ECU / Rekeneenheid',
    'Injector',
    'AdBlue-pomp',
    'NOx-sensor',
    'ABS-sensor',
    'Gloeibougie',
    'Massakabel',
  ],
  commonSymptoms: [
    'Lampje airbag brandt',
    'Motorstoringslampje brandt',
    'AdBlue-waarschuwing',
    'Noodloop / vermogensverlies',
    'Start slecht of niet',
    'Elektrische storing / uitval',
  ],
  commonCauses: [
    'Mogelijke waterinsijpeling',
    'Corrosie / slecht contact stekker',
    'Kabelbreuk',
    'Defecte sensor',
    'Massaprobleem',
    'Vervuiling / verstopping',
  ],
  dtcPrefixes: ['DF', 'P0', 'P2', 'B1', 'C1', 'U0'],
  filterVehicleShortcuts: ['Renault', 'Master', 'Trafic', 'Kangoo', 'Clio', 'Mégane', 'Dacia'],
};

export function getModelsForMake(make: string): string[] {
  const trimmed = make.trim().toLowerCase();
  const entry = Object.entries(FAULT_PRESETS.modelsByMake).find(
    ([key]) => key.toLowerCase() === trimmed
  );
  return entry ? entry[1] : FAULT_PRESETS.modelsByMake.Renault;
}
