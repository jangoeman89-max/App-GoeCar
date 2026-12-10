package com.example.data.model

data class FaultVehicleItem(
  val id: String,
  val make: String,
  val model: String,
  val yearOrVariant: String = "",
  val licensePlate: String = "",
  val vin: String = "",
  val customerReference: String = "",
) {
  val shortLabel: String
    get() = listOf(make.trim(), model.trim()).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Onbekend voertuig" }

  val fullLabel: String
    get() = buildString {
      append(shortLabel)
      if (yearOrVariant.isNotBlank()) {
        append(" (")
        append(yearOrVariant)
        append(")")
      }
      if (licensePlate.isNotBlank()) {
        append(" · ")
        append(licensePlate.uppercase())
      }
      if (vin.isNotBlank()) {
        append(" · VIN ")
        append(vin.uppercase())
      }
    }
}

data class DtcCodeItem(
  val id: String,
  val code: String,
  val description: String,
)

data class FaultRecord(
  val id: String,
  val vehicles: List<FaultVehicleItem>,
  val systemCategory: String,
  val affectedPart: String,
  val dtcCodes: List<DtcCodeItem>,
  val symptoms: String,
  val suspectedCause: String,
  val finalSolution: String,
  val status: FaultStatus,
  val faultDateIso: String,
  val createdAtIso: String,
  val updatedAtIso: String,
) {
  val primaryVehicle: FaultVehicleItem?
    get() = vehicles.firstOrNull()

  val vehicleMake: String
    get() = primaryVehicle?.make.orEmpty()

  val vehicleModel: String
    get() = primaryVehicle?.model.orEmpty()

  val vehicleYearOrVariant: String
    get() = primaryVehicle?.yearOrVariant.orEmpty()

  val licensePlate: String
    get() = primaryVehicle?.licensePlate.orEmpty()

  val vin: String
    get() = primaryVehicle?.vin.orEmpty()

  val customerReference: String
    get() = primaryVehicle?.customerReference.orEmpty()

  val vehicleTitle: String
    get() {
      if (vehicles.isEmpty()) return "Onbekend voertuig"
      if (vehicles.size == 1) return vehicles.first().shortLabel

      val distinctMakes = vehicles.map { it.make.trim() }.filter { it.isNotBlank() }.distinct()
      return if (distinctMakes.size == 1) {
        val make = distinctMakes.first()
        val models = vehicles.map { it.model.trim() }.filter { it.isNotBlank() }.distinct()
        if (models.isNotEmpty()) {
          "$make ${models.joinToString(" / ")}"
        } else {
          make
        }
      } else {
        vehicles.map { it.shortLabel }.distinct().joinToString(" · ")
      }
    }

  val vehicleFullTitle: String
    get() = if (vehicles.size <= 1) {
      primaryVehicle?.fullLabel ?: "Onbekend voertuig"
    } else {
      vehicles.joinToString("; ") { it.fullLabel }
    }

  fun matchesQuery(query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    val tokens = q.split(Regex("\\s+")).filter { it.isNotBlank() }
    val searchableBlob = buildString {
      vehicles.forEach { v ->
        append(v.make).append(' ')
        append(v.model).append(' ')
        append(v.yearOrVariant).append(' ')
        append(v.licensePlate).append(' ')
        append(v.vin).append(' ')
        append(v.customerReference).append(' ')
      }
      append(systemCategory).append(' ')
      append(affectedPart).append(' ')
      append(symptoms).append(' ')
      append(suspectedCause).append(' ')
      append(finalSolution).append(' ')
      append(status.labelNl).append(' ')
      append(faultDateIso).append(' ')
      dtcCodes.forEach {
        append(it.code).append(' ').append(it.description).append(' ')
      }
    }.lowercase()
    return tokens.all { token -> searchableBlob.contains(token) }
  }

  fun matchesVehicleKeyword(keyword: String): Boolean {
    return vehicles.any { v ->
      v.make.contains(keyword, ignoreCase = true) ||
        v.model.contains(keyword, ignoreCase = true)
    }
  }

  fun toCopyableSummary(): String = buildString {
    if (vehicles.size <= 1) {
      appendLine(vehicleFullTitle)
      if (customerReference.isNotBlank()) {
        appendLine("Klantreferentie: $customerReference")
      }
    } else {
      appendLine("Voertuigen (${vehicles.size}): ${vehicles.joinToString("; ") { it.fullLabel }}")
    }
    appendLine("Datum: ${DateTimeUtils.formatDisplayDate(faultDateIso)} | Status: ${status.labelNl}")
    if (systemCategory.isNotBlank()) appendLine("Systeem: $systemCategory")
    if (affectedPart.isNotBlank()) appendLine("Onderdeel: $affectedPart")
    if (dtcCodes.isNotEmpty()) {
      val dtcText = dtcCodes.joinToString("; ") { dtc ->
        if (dtc.description.isNotBlank()) "${dtc.code} (${dtc.description})" else dtc.code
      }
      appendLine("DTC: $dtcText")
    } else {
      appendLine("DTC: Geen code geregistreerd")
    }
    appendLine("Symptoom: ${symptoms.ifBlank { "Niet ingevuld" }}")
    appendLine("Vermoedelijke oorzaak: ${suspectedCause.ifBlank { "Nog te onderzoeken" }}")
    append("Oplossing: ${finalSolution.ifBlank { "Nog in te vullen" }}")
  }
}
