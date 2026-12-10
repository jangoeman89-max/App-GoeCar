package com.example.data.vin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object OnlineVinLookupClient {
  private const val VPIC_BASE_URL = "https://vpic.nhtsa.dot.gov/api/vehicles/DecodeVinValues"

  suspend fun lookupWithFallback(rawVin: String): Pair<VinDecodeResult, String?> =
    withContext(Dispatchers.IO) {
      val local = VinDecoder.decodeLocal(rawVin)
      if (!local.isComplete17) {
        return@withContext local to "Vul eerst alle 17 tekens in voor online opzoeken."
      }

      var connection: HttpURLConnection? = null
      try {
        val url = URL("$VPIC_BASE_URL/${local.cleanedVin}?format=json")
        connection = (url.openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 5000
          readTimeout = 5000
          setRequestProperty("Accept", "application/json")
        }

        val statusCode = connection.responseCode
        if (statusCode !in 200..299) {
          return@withContext local to "Online VIN-service tijdelijk niet bereikbaar (HTTP $statusCode). Lokale decodering gebruikt."
        }

        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(body)
        val results = json.optJSONArray("Results")
        if (results == null || results.length() == 0) {
          return@withContext local to "Geen online voertuiggegevens gevonden. Lokale decodering gebruikt."
        }

        val item = results.getJSONObject(0)
        val apiMake = cleanApiField(item.optString("Make"))
        val apiModel = cleanApiField(item.optString("Model"))
        val apiYear = cleanApiField(item.optString("ModelYear"))
        val apiBody = cleanApiField(item.optString("BodyClass"))
        val apiFuel = cleanApiField(item.optString("FuelTypePrimary"))
        val apiDisplacement = cleanApiField(item.optString("DisplacementL"))
        val apiPlantCity = cleanApiField(item.optString("PlantCity"))
        val apiPlantCountry = cleanApiField(item.optString("PlantCountry"))

        val mergedMake = normalizeMakeName(apiMake).ifBlank { local.make }
        val mergedModel = apiModel.ifBlank { local.modelHint }
        val mergedYear = apiYear.ifBlank { local.modelYearHint }

        val engineSummary = buildList {
          if (apiDisplacement.isNotBlank()) add("${apiDisplacement}L")
          if (apiFuel.isNotBlank()) add(apiFuel)
          if (apiBody.isNotBlank()) add(apiBody)
        }.joinToString(" · ")

        val mergedBodyOrEngine = engineSummary.ifBlank { local.bodyOrEngineHint }
        val mergedPlant = listOf(apiPlantCity, apiPlantCountry)
          .filter { it.isNotBlank() }
          .joinToString(", ")
          .ifBlank { local.plantHint }

        val hasOnlineValues = apiMake.isNotBlank() || apiModel.isNotBlank() || apiYear.isNotBlank()
        val merged = local.copy(
          make = mergedMake,
          modelHint = mergedModel,
          modelYearHint = mergedYear,
          bodyOrEngineHint = mergedBodyOrEngine,
          plantHint = mergedPlant,
          sourceLabel = if (hasOnlineValues) {
            "Online (vPIC) + Lokaal"
          } else {
            "Lokaal (geen extra online match)"
          },
        )

        val notice = if (hasOnlineValues) {
          null
        } else {
          "Online database had geen extra match voor dit Europese/fabrieks-VIN; lokale decodering gebruikt."
        }
        merged to notice
      } catch (_: Exception) {
        local to "Geen internetverbinding of time-out — offline VIN-decodering gebruikt."
      } finally {
        connection?.disconnect()
      }
    }

  private fun cleanApiField(value: String?): String {
    if (value == null) return ""
    val trimmed = value.trim()
    return if (trimmed.equals("null", ignoreCase = true) || trimmed.equals("Not Applicable", ignoreCase = true)) {
      ""
    } else {
      trimmed
    }
  }

  private fun normalizeMakeName(raw: String): String {
    if (raw.isBlank()) return ""
    return when {
      raw.equals("RENAULT", ignoreCase = true) -> "Renault"
      raw.equals("VOLKSWAGEN", ignoreCase = true) -> "Volkswagen"
      raw.equals("MERCEDES-BENZ", ignoreCase = true) -> "Mercedes-Benz"
      raw.equals("BMW", ignoreCase = true) -> "BMW"
      else -> raw.lowercase().replaceFirstChar { it.titlecase() }
    }
  }
}
