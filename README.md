# GoeCar — StoringLog (PWA)

Mobielvriendelijke Progressive Web App (React, TypeScript, Tailwind CSS) voor het vastleggen en doorzoeken van voertuigstoringen in de werkplaats, geschikt voor Android en iPhone (iOS Safari) in standalone fullscreen-modus.

## Functies

- **Storingslogboek (CRUD):** Storingen toevoegen, bekijken, bewerken en verwijderen met status (`Open`, `In onderzoek`, `Opgelost`), datum, symptomen, oorzaak en uitgevoerde oplossing.
- **Voertuigpresets & VIN-decoder:** Snelle presets voor Renault (Master, Trafic, Kangoo, Clio, Mégane, Captur, Scénic, Kadjar), Dacia en andere merken + vrij invoerveld, meerdere gekoppelde modellen per storing, NL-kenteken en offline/online VIN-decoder (ISO 3779 & Renault WMI/VDS).
- **Systeem-categorieën:** Snelle keuzeknoppen voor Airbag/SRS, Motor, Injectie, AdBlue, Elektriciteit, Remmen, Carrosserie, Transmissie, Airco/HVAC en Overig.
- **Werkplaats-zoeken & filteren:** Real-time zoeken op DTC-code, kenteken, VIN, model, onderdeel of symptoom, combineerbaar met model-, systeem- en statusfilters.
- **Offline opslag & synchronisatie-klaar:** Persistente opslag in IndexedDB (via Dexie.js) waarbij elk record een unieke UUID en `updatedAtIso`-timestamp heeft, plus een JSON export/import (`storinglog-portal-v3`), `manifest.json` en een offline Service Worker (`public/sw.js`).

## Starten & Bouwen

```bash
npm install
npm run dev     # Start dev server op http://0.0.0.0:3000
npm run build   # Bouwt productie-PWA in dist/
```
