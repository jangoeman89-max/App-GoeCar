package com.example.data.json

import com.example.data.model.DateTimeUtils
import com.example.data.model.DtcCodeItem
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.data.model.FaultVehicleItem
import com.example.data.vin.VinDecoder
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID

data class ParsedImportBundle(
  val schemaVersion: Int,
  val format: String,
  val exportedAt: String,
  val anonymizedForKnowledgeBase: Boolean,
  val records: List<FaultRecord>,
)

class FaultJsonSerializer {
  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val documentAdapter = moshi.adapter(FaultLogExportDocument::class.java).indent("  ")

  fun serialize(
    records: List<FaultRecord>,
    exportedAt: String = DateTimeUtils.nowIsoUtc(),
    omitSensitiveVehicleIdentifiers: Boolean = false,
  ): String {
    val entries = records.map { record ->
      val vehicleJsonList = record.vehicles.map { v ->
        VehicleJson(
          make = v.make,
          model = v.model,
          yearOrVariant = v.yearOrVariant,
          licensePlate = if (omitSensitiveVehicleIdentifiers) "" else v.licensePlate,
          vin = if (omitSensitiveVehicleIdentifiers) "" else v.vin,
          customerReference = if (omitSensitiveVehicleIdentifiers) "" else v.customerReference,
        )
      }
      val primaryVehicleJson = vehicleJsonList.firstOrNull() ?: VehicleJson()

      FaultEntryJson(
        id = record.id,
        vehicle = primaryVehicleJson,
        vehicles = vehicleJsonList,
        systemCategory = record.systemCategory,
        affectedPart = record.affectedPart,
        dtcCodes = record.dtcCodes.map { dtc ->
          DtcCodeJson(
            code = dtc.code,
            description = dtc.description,
          )
        },
        symptoms = record.symptoms,
        suspectedCause = record.suspectedCause,
        finalSolution = record.finalSolution,
        status = record.status.jsonKey,
        faultDate = record.faultDateIso,
        createdAt = record.createdAtIso,
        updatedAt = record.updatedAtIso,
      )
    }

    val document = FaultLogExportDocument(
      schemaVersion = FaultLogExportDocument.CURRENT_SCHEMA_VERSION,
      format = FaultLogExportDocument.FORMAT_IDENTIFIER,
      appName = "StoringLog",
      exportedAt = exportedAt,
      anonymizedForKnowledgeBase = omitSensitiveVehicleIdentifiers,
      entriesCount = entries.size,
      entries = entries,
    )
    return documentAdapter.toJson(document)
  }

  fun parseAndValidate(rawJson: String): Result<ParsedImportBundle> {
    if (rawJson.isBlank()) {
      return Result.failure(IllegalArgumentException("Het gekozen JSON-bestand is leeg."))
    }

    return try {
      val doc = documentAdapter.fromJson(rawJson)
        ?: return Result.failure(IllegalArgumentException("Kon het JSON-document niet uitlezen."))

      if (doc.schemaVersion < 1) {
        return Result.failure(IllegalArgumentException("Ongeldig schemaVersion (${doc.schemaVersion}) in JSON."))
      }

      if (doc.entries.isEmpty()) {
        return Result.failure(IllegalArgumentException("Het JSON-bestand bevat geen storingen (entries is leeg)."))
      }

      val now = DateTimeUtils.nowIsoUtc()
      val today = DateTimeUtils.todayIsoDate()

      val records = doc.entries.map { entry ->
        val faultId = entry.id.trim().ifBlank { UUID.randomUUID().toString() }

        val rawVehicles = if (entry.vehicles.isNotEmpty()) {
          entry.vehicles
        } else if (
          entry.vehicle.make.isNotBlank() ||
          entry.vehicle.model.isNotBlank() ||
          entry.vehicle.vin.isNotBlank()
        ) {
          listOf(entry.vehicle)
        } else {
          emptyList()
        }

        val vehicles = rawVehicles
          .filter { it.make.isNotBlank() || it.model.isNotBlank() || it.vin.isNotBlank() }
          .map { v ->
            FaultVehicleItem(
              id = UUID.randomUUID().toString(),
              make = v.make.trim(),
              model = v.model.trim(),
              yearOrVariant = v.yearOrVariant.trim(),
              licensePlate = v.licensePlate.trim().uppercase(),
              vin = VinDecoder.sanitizeInput(v.vin).cleaned,
              customerReference = v.customerReference.trim(),
            )
          }

        val dtcList = entry.dtcCodes
          .filter { it.code.isNotBlank() || it.description.isNotBlank() }
          .map { dtc ->
            DtcCodeItem(
              id = UUID.randomUUID().toString(),
              code = dtc.code.trim().uppercase(),
              description = dtc.description.trim(),
            )
          }

        FaultRecord(
          id = faultId,
          vehicles = vehicles,
          systemCategory = entry.systemCategory.trim(),
          affectedPart = entry.affectedPart.trim(),
          dtcCodes = dtcList,
          symptoms = entry.symptoms.trim(),
          suspectedCause = entry.suspectedCause.trim(),
          finalSolution = entry.finalSolution.trim(),
          status = FaultStatus.fromString(entry.status),
          faultDateIso = entry.faultDate.trim().ifBlank { today },
          createdAtIso = entry.createdAt.trim().ifBlank { now },
          updatedAtIso = entry.updatedAt.trim().ifBlank { now },
        )
      }

      Result.success(
        ParsedImportBundle(
          schemaVersion = doc.schemaVersion,
          format = doc.format,
          exportedAt = doc.exportedAt,
          anonymizedForKnowledgeBase = doc.anonymizedForKnowledgeBase,
          records = records,
        )
      )
    } catch (e: Exception) {
      Result.failure(
        IllegalArgumentException(
          "Ongeldig JSON-formaat voor StoringLog: ${e.localizedMessage ?: "onbekende fout"}"
        )
      )
    }
  }

  fun sampleSchemaPreview(omitSensitiveVehicleIdentifiers: Boolean = false): String {
    val example = FaultRecord(
      id = "a4f8c1d0-...",
      vehicles = listOf(
        FaultVehicleItem(
          id = "veh-1",
          make = "Renault",
          model = "Master",
          yearOrVariant = "2019 · III 2.3 dCi",
          licensePlate = "V-482-RN",
          vin = "VF1MA000161234567",
          customerReference = "Werkbon #412",
        ),
      ),
      systemCategory = "Airbag/SRS",
      affectedPart = "Airbagmodule",
      dtcCodes = listOf(
        DtcCodeItem(
          id = "dtc-1",
          code = "DF001",
          description = "Rekeneenheid airbag — interne fout",
        )
      ),
      symptoms = "Lampje airbag brandt",
      suspectedCause = "Mogelijke waterinsijpeling",
      finalSolution = "",
      status = FaultStatus.OPEN,
      faultDateIso = DateTimeUtils.todayIsoDate(),
      createdAtIso = DateTimeUtils.nowIsoUtc(),
      updatedAtIso = DateTimeUtils.nowIsoUtc(),
    )
    return serialize(
      records = listOf(example),
      omitSensitiveVehicleIdentifiers = omitSensitiveVehicleIdentifiers,
    )
  }
}
