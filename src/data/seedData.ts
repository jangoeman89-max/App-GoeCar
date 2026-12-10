import { FaultRecord } from '../types/fault';
import { nowIsoUtc, todayIsoDate } from '../utils/dateTime';

export function getStarterSeedRecords(): FaultRecord[] {
  const now = nowIsoUtc();
  const today = todayIsoDate();

  return [
    {
      id: '3c4f6e20-6c1b-4d4a-8c3e-111111111001',
      vehicles: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-222222222001',
          make: 'Renault',
          model: 'Master',
          yearOrVariant: '2019 · III 2.3 dCi 135',
          licensePlate: 'V-482-RN',
          vin: '',
          customerReference: '',
        },
      ],
      systemCategory: 'Airbag/SRS',
      affectedPart: 'Airbagmodule',
      dtcCodes: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-333333333001',
          code: 'DF001',
          description: 'Rekeneenheid airbag — interne fout / voedingsspanning',
        },
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-333333333002',
          code: 'B1001',
          description: 'Storing in stuurmodule passieve veiligheid',
        },
      ],
      symptoms: 'Lampje airbag brandt continu op dashboard',
      suspectedCause: 'Mogelijke waterinsijpeling bij cabinevloer / stekkerverbinding',
      finalSolution: '',
      status: 'open',
      faultDateIso: today,
      createdAtIso: now,
      updatedAtIso: now,
    },
    {
      id: '3c4f6e20-6c1b-4d4a-8c3e-111111111002',
      vehicles: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-222222222002',
          make: 'Renault',
          model: 'Trafic',
          yearOrVariant: '2020 · 2.0 Blue dCi 145',
          licensePlate: 'VGN-19-B',
          vin: '',
          customerReference: '',
        },
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-222222222003',
          make: 'Renault',
          model: 'Master',
          yearOrVariant: '2020+ · 2.3 Blue dCi',
          licensePlate: '',
          vin: '',
          customerReference: '',
        },
      ],
      systemCategory: 'AdBlue',
      affectedPart: 'NOx-sensor',
      dtcCodes: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-333333333003',
          code: 'P20EE',
          description: 'SCR NOx-katalysator rendement onder drempelwaarde',
        },
      ],
      symptoms: "AdBlue-waarschuwing 'Starten niet mogelijk over 800 km'",
      suspectedCause: 'Verontreinigde AdBlue-injector of defecte achterste NOx-sensor',
      finalSolution: 'AdBlue-injector gereinigd en systeemdruk getest; proefrit in uitvoering',
      status: 'in_onderzoek',
      faultDateIso: today,
      createdAtIso: now,
      updatedAtIso: now,
    },
    {
      id: '3c4f6e20-6c1b-4d4a-8c3e-111111111003',
      vehicles: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-222222222004',
          make: 'Renault',
          model: 'Kangoo',
          yearOrVariant: '2018 · 1.5 dCi 90',
          licensePlate: 'V-914-KD',
          vin: '',
          customerReference: '',
        },
      ],
      systemCategory: 'Injectie',
      affectedPart: 'Injector',
      dtcCodes: [
        {
          id: '3c4f6e20-6c1b-4d4a-8c3e-333333333004',
          code: 'DF053',
          description: 'Raildrukregeling — gemeten druk buiten tolerantie',
        },
      ],
      symptoms: 'Motor valt in noodloop bij accelereren en start moeizaam warm',
      suspectedCause: 'Te hoge retourlek op injector cilinder 2',
      finalSolution: 'Retourtest uitgevoerd, injector cilinder 2 vervangen en ingeleerd, foutgeheugen gewist',
      status: 'opgelost',
      faultDateIso: today,
      createdAtIso: now,
      updatedAtIso: now,
    },
  ];
}
