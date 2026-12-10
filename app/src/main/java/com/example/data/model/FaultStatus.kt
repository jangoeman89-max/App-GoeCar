package com.example.data.model

enum class FaultStatus(
  val jsonKey: String,
  val labelNl: String,
) {
  OPEN(jsonKey = "open", labelNl = "Open"),
  IN_ONDERZOEK(jsonKey = "in_onderzoek", labelNl = "In onderzoek"),
  OPGELOST(jsonKey = "opgelost", labelNl = "Opgelost");

  companion object {
    fun fromString(raw: String?): FaultStatus {
      val normalized = raw?.trim()?.lowercase()?.replace(" ", "_") ?: return OPEN
      return entries.firstOrNull {
        it.jsonKey == normalized || it.name.lowercase() == normalized || it.labelNl.lowercase().replace(" ", "_") == normalized
      } ?: OPEN
    }
  }
}
