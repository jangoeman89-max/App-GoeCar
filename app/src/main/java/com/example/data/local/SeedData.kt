package com.example.data.local

import com.example.data.model.DateTimeUtils
import com.example.data.model.DtcCodeItem
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.data.model.FaultVehicleItem
import java.util.UUID

object SeedData {
  fun starterRecords(): List<FaultRecord> {
    val now = DateTimeUtils.nowIsoUtc()
    val today = DateTimeUtils.todayIsoDate()
    return listOf(
      FaultRecord(
        id = UUID.nameUUIDFromBytes("seed-renault-master-airbag".toByteArray()).toString(),
        vehicles = listOf(
          FaultVehicleItem(
            id = UUID.nameUUIDFromBytes("seed-veh-master-1".toByteArray()).toString(),
            make = "Renault",
            model = "Master",
            yearOrVariant = "2019 · III 2.3 dCi 135",
            licensePlate = "V-482-RN",
          ),
        ),
        systemCategory = "Airbag/SRS",
        affectedPart = "Airbagmodule",
        dtcCodes = listOf(
          DtcCodeItem(
            id = UUID.nameUUIDFromBytes("seed-dtc-df001".toByteArray()).toString(),
            code = "DF001",
            description = "Rekeneenheid airbag — interne fout / voedingsspanning",
          ),
          DtcCodeItem(
            id = UUID.nameUUIDFromBytes("seed-dtc-b1001".toByteArray()).toString(),
            code = "B1001",
            description = "Storing in stuurmodule passieve veiligheid",
          ),
        ),
        symptoms = "Lampje airbag brandt continu op dashboard",
        suspectedCause = "Mogelijke waterinsijpeling bij cabinevloer / stekkerverbinding",
        finalSolution = "",
        status = FaultStatus.OPEN,
        faultDateIso = today,
        createdAtIso = now,
        updatedAtIso = now,
      ),
      FaultRecord(
        id = UUID.nameUUIDFromBytes("seed-renault-trafic-adblue".toByteArray()).toString(),
        vehicles = listOf(
          FaultVehicleItem(
            id = UUID.nameUUIDFromBytes("seed-veh-trafic-1".toByteArray()).toString(),
            make = "Renault",
            model = "Trafic",
            yearOrVariant = "2020 · 2.0 Blue dCi 145",
            licensePlate = "VGN-19-B",
          ),
          FaultVehicleItem(
            id = UUID.nameUUIDFromBytes("seed-veh-master-2".toByteArray()).toString(),
            make = "Renault",
            model = "Master",
            yearOrVariant = "2020+ · 2.3 Blue dCi",
            licensePlate = "",
          ),
        ),
        systemCategory = "AdBlue",
        affectedPart = "NOx-sensor",
        dtcCodes = listOf(
          DtcCodeItem(
            id = UUID.nameUUIDFromBytes("seed-dtc-p20ee".toByteArray()).toString(),
            code = "P20EE",
            description = "SCR NOx-katalysator rendement onder drempelwaarde",
          ),
        ),
        symptoms = "AdBlue-waarschuwing 'Starten niet mogelijk over 800 km'",
        suspectedCause = "Verontreinigde AdBlue-injector of defecte achterste NOx-sensor",
        finalSolution = "AdBlue-injector gereinigd en systeemdruk getest; proefrit in uitvoering",
        status = FaultStatus.IN_ONDERZOEK,
        faultDateIso = today,
        createdAtIso = now,
        updatedAtIso = now,
      ),
      FaultRecord(
        id = UUID.nameUUIDFromBytes("seed-renault-kangoo-injectie".toByteArray()).toString(),
        vehicles = listOf(
          FaultVehicleItem(
            id = UUID.nameUUIDFromBytes("seed-veh-kangoo-1".toByteArray()).toString(),
            make = "Renault",
            model = "Kangoo",
            yearOrVariant = "2018 · 1.5 dCi 90",
            licensePlate = "V-914-KD",
          ),
        ),
        systemCategory = "Injectie",
        affectedPart = "Injector",
        dtcCodes = listOf(
          DtcCodeItem(
            id = UUID.nameUUIDFromBytes("seed-dtc-df053".toByteArray()).toString(),
            code = "DF053",
            description = "Raildrukregeling — gemeten druk buiten tolerantie",
          ),
        ),
        symptoms = "Motor valt in noodloop bij accelereren en start moeizaam warm",
        suspectedCause = "Te hoge retourlek op injector cilinder 2",
        finalSolution = "Retourtest uitgevoerd, injector cilinder 2 vervangen en ingeleerd, foutgeheugen gewist",
        status = FaultStatus.OPGELOST,
        faultDateIso = today,
        createdAtIso = now,
        updatedAtIso = now,
      ),
    )
  }
}
