package com.example.data.local

import androidx.room.Embedded
import androidx.room.Relation
import com.example.data.model.DtcCodeItem
import com.example.data.model.FaultRecord
import com.example.data.model.FaultVehicleItem
import com.example.data.vin.VinDecoder
import java.util.UUID

data class FaultWithDtcs(
  @Embedded val entry: FaultEntryEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "faultId",
  )
  val vehicles: List<FaultVehicleEntity> = emptyList(),
  @Relation(
    parentColumn = "id",
    entityColumn = "faultId",
  )
  val dtcCodes: List<DtcCodeEntity> = emptyList(),
) {
  fun toDomain(): FaultRecord {
    val mappedVehicles = if (vehicles.isNotEmpty()) {
      vehicles.sortedBy { it.sortOrder }.map {
        FaultVehicleItem(
          id = it.id,
          make = it.make,
          model = it.model,
          yearOrVariant = it.yearOrVariant,
          licensePlate = it.licensePlate,
          vin = it.vin,
          customerReference = it.customerReference,
        )
      }
    } else if (entry.vehicleMake.isNotBlank() || entry.vehicleModel.isNotBlank() || entry.vin.isNotBlank()) {
      listOf(
        FaultVehicleItem(
          id = UUID.nameUUIDFromBytes("${entry.id}-primary-vehicle".toByteArray()).toString(),
          make = entry.vehicleMake,
          model = entry.vehicleModel,
          yearOrVariant = entry.vehicleYearOrVariant,
          licensePlate = entry.licensePlate,
          vin = entry.vin,
          customerReference = entry.customerReference,
        )
      )
    } else {
      emptyList()
    }

    return FaultRecord(
      id = entry.id,
      vehicles = mappedVehicles,
      systemCategory = entry.systemCategory,
      affectedPart = entry.affectedPart,
      dtcCodes = dtcCodes.sortedBy { it.sortOrder }.map {
        DtcCodeItem(id = it.id, code = it.code, description = it.description)
      },
      symptoms = entry.symptoms,
      suspectedCause = entry.suspectedCause,
      finalSolution = entry.finalSolution,
      status = entry.status,
      faultDateIso = entry.faultDateIso,
      createdAtIso = entry.createdAtIso,
      updatedAtIso = entry.updatedAtIso,
    )
  }
}

data class FaultEntityBundle(
  val entry: FaultEntryEntity,
  val vehicles: List<FaultVehicleEntity>,
  val dtcCodes: List<DtcCodeEntity>,
)

fun FaultRecord.toEntities(): FaultEntityBundle {
  val cleanedVehicles = vehicles
    .filter { it.make.isNotBlank() || it.model.isNotBlank() || it.vin.isNotBlank() }
    .mapIndexed { index, v ->
      FaultVehicleEntity(
        id = v.id,
        faultId = id,
        make = v.make.trim(),
        model = v.model.trim(),
        yearOrVariant = v.yearOrVariant.trim(),
        licensePlate = v.licensePlate.trim().uppercase(),
        vin = VinDecoder.sanitizeInput(v.vin).cleaned,
        customerReference = v.customerReference.trim(),
        sortOrder = index,
      )
    }

  val primary = cleanedVehicles.firstOrNull()

  val entryEntity = FaultEntryEntity(
    id = id,
    vehicleMake = primary?.make.orEmpty(),
    vehicleModel = primary?.model.orEmpty(),
    vehicleYearOrVariant = primary?.yearOrVariant.orEmpty(),
    licensePlate = primary?.licensePlate.orEmpty(),
    vin = primary?.vin.orEmpty(),
    customerReference = primary?.customerReference.orEmpty(),
    systemCategory = systemCategory.trim(),
    affectedPart = affectedPart.trim(),
    symptoms = symptoms.trim(),
    suspectedCause = suspectedCause.trim(),
    finalSolution = finalSolution.trim(),
    status = status,
    faultDateIso = faultDateIso.trim(),
    createdAtIso = createdAtIso,
    updatedAtIso = updatedAtIso,
  )

  val dtcEntities = dtcCodes
    .filter { it.code.isNotBlank() || it.description.isNotBlank() }
    .mapIndexed { index, dtc ->
      DtcCodeEntity(
        id = dtc.id,
        faultId = id,
        code = dtc.code.trim().uppercase(),
        description = dtc.description.trim(),
        sortOrder = index,
      )
    }

  return FaultEntityBundle(
    entry = entryEntity,
    vehicles = cleanedVehicles,
    dtcCodes = dtcEntities,
  )
}
