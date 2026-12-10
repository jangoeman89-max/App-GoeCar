package com.example.data.json

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FaultLogExportDocument(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val format: String = FORMAT_IDENTIFIER,
  val appName: String = "StoringLog",
  val exportedAt: String,
  val anonymizedForKnowledgeBase: Boolean = false,
  val entriesCount: Int,
  val entries: List<FaultEntryJson>,
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 3
    const val FORMAT_IDENTIFIER = "storinglog-portal-v3"
  }
}

@JsonClass(generateAdapter = true)
data class FaultEntryJson(
  val id: String = "",
  val vehicle: VehicleJson = VehicleJson(),
  val vehicles: List<VehicleJson> = emptyList(),
  val systemCategory: String = "",
  val affectedPart: String = "",
  val dtcCodes: List<DtcCodeJson> = emptyList(),
  val symptoms: String = "",
  val suspectedCause: String = "",
  val finalSolution: String = "",
  val status: String = "open",
  val faultDate: String = "",
  val createdAt: String = "",
  val updatedAt: String = "",
)

@JsonClass(generateAdapter = true)
data class VehicleJson(
  val make: String = "",
  val model: String = "",
  val yearOrVariant: String = "",
  val licensePlate: String = "",
  val vin: String = "",
  val customerReference: String = "",
)

@JsonClass(generateAdapter = true)
data class DtcCodeJson(
  val code: String = "",
  val description: String = "",
)
