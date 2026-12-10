package com.example.data.vin

enum class VinValidationStatus(val labelNl: String) {
  EMPTY("Optioneel chassisnummer (17 tekens)"),
  INCOMPLETE("Onvolledig VIN"),
  VALID_LENGTH_ISO_CHECK_PASSED("Geldig VIN (ISO 3779 controlecijfer klopt)"),
  VALID_LENGTH_EU_FORMAT("Volledig VIN (17 tekens · Europees/fabrieksformaat)"),
}

data class SanitizedVinInput(
  val cleaned: String,
  val strippedForbiddenChars: Boolean,
)

data class VinDecodeResult(
  val cleanedVin: String,
  val validationStatus: VinValidationStatus,
  val region: String = "",
  val countryHint: String = "",
  val make: String = "",
  val modelHint: String = "",
  val modelYearHint: String = "",
  val bodyOrEngineHint: String = "",
  val plantHint: String = "",
  val sourceLabel: String = "Lokaal (offline)",
) {
  val length: Int get() = cleanedVin.length

  val isComplete17: Boolean
    get() = cleanedVin.length == 17

  val hasAnyDecodedData: Boolean
    get() = make.isNotBlank() ||
      modelHint.isNotBlank() ||
      modelYearHint.isNotBlank() ||
      region.isNotBlank() ||
      bodyOrEngineHint.isNotBlank() ||
      plantHint.isNotBlank()

  val suggestedYearOrVariant: String
    get() = listOf(modelYearHint, bodyOrEngineHint)
      .filter { it.isNotBlank() }
      .joinToString(" · ")
}

object VinDecoder {
  private val validVinCharRegex = Regex("[A-HJ-NPR-Z0-9]")
  private val forbiddenLetters = setOf('I', 'O', 'Q')

  private val isoWeights = intArrayOf(8, 7, 6, 5, 4, 3, 2, 10, 0, 9, 8, 7, 6, 5, 4, 3, 2)

  private val isoTransliteration = mapOf(
    'A' to 1, 'B' to 2, 'C' to 3, 'D' to 4, 'E' to 5, 'F' to 6, 'G' to 7, 'H' to 8,
    'J' to 1, 'K' to 2, 'L' to 3, 'M' to 4, 'N' to 5, 'P' to 7, 'R' to 9,
    'S' to 2, 'T' to 3, 'U' to 4, 'V' to 5, 'W' to 6, 'X' to 7, 'Y' to 8, 'Z' to 9,
  )

  private data class WmiInfo(
    val make: String,
    val country: String,
    val defaultBodyHint: String = "",
  )

  private val wmiTable: Map<String, WmiInfo> = mapOf(
    // Renault & Alliance
    "VF1" to WmiInfo("Renault", "Frankrijk"),
    "VF2" to WmiInfo("Renault", "Frankrijk", "Speciale carrosserie"),
    "VF6" to WmiInfo("Renault", "Frankrijk", "Bedrijfswagen / Truck"),
    "VSY" to WmiInfo("Renault", "Spanje"),
    "VN1" to WmiInfo("Renault", "Frankrijk (Batilly)", "Bestelwagen"),
    "UU1" to WmiInfo("Dacia", "Roemenië"),
    "VNV" to WmiInfo("Nissan", "Europa"),
    "VSK" to WmiInfo("Nissan", "Spanje", "Bedrijfswagen"),
    "SJN" to WmiInfo("Nissan", "Verenigd Koninkrijk"),
    "JN1" to WmiInfo("Nissan", "Japan"),
    // French / Stellantis / Euro peers
    "VF3" to WmiInfo("Peugeot", "Frankrijk"),
    "VR3" to WmiInfo("Peugeot", "Frankrijk"),
    "VF7" to WmiInfo("Citroën", "Frankrijk"),
    "VR7" to WmiInfo("Citroën", "Frankrijk"),
    "VR1" to WmiInfo("DS Automobiles", "Frankrijk"),
    "W0L" to WmiInfo("Opel", "Duitsland"),
    "W0V" to WmiInfo("Opel", "Duitsland"),
    "VXK" to WmiInfo("Opel", "Frankrijk / Stellantis"),
    // German
    "WVW" to WmiInfo("Volkswagen", "Duitsland", "Personenauto"),
    "WV1" to WmiInfo("Volkswagen", "Duitsland", "Bedrijfswagen"),
    "WV2" to WmiInfo("Volkswagen", "Duitsland", "Transporter / Bus"),
    "WVG" to WmiInfo("Volkswagen", "Duitsland", "SUV / MPV"),
    "WAU" to WmiInfo("Audi", "Duitsland"),
    "WBA" to WmiInfo("BMW", "Duitsland"),
    "WBS" to WmiInfo("BMW", "Duitsland", "M-serie"),
    "WDB" to WmiInfo("Mercedes-Benz", "Duitsland"),
    "WDF" to WmiInfo("Mercedes-Benz", "Duitsland", "Bestelwagen"),
    "W1V" to WmiInfo("Mercedes-Benz", "Duitsland", "Bestelwagen / Sprinter / Vito"),
    "W1W" to WmiInfo("Mercedes-Benz", "Duitsland", "Combi / Tourer"),
    "W1N" to WmiInfo("Mercedes-Benz", "Duitsland", "SUV"),
    "WF0" to WmiInfo("Ford", "Duitsland / Europa"),
    "SFA" to WmiInfo("Ford", "Verenigd Koninkrijk"),
    // Other European & Asian & US
    "YV1" to WmiInfo("Volvo", "Zweden"),
    "YV4" to WmiInfo("Volvo", "Zweden", "SUV"),
    "TMB" to WmiInfo("Škoda", "Tsjechië"),
    "VSS" to WmiInfo("SEAT", "Spanje"),
    "ZFA" to WmiInfo("Fiat", "Italië"),
    "ZFF" to WmiInfo("Ferrari", "Italië"),
    "KMH" to WmiInfo("Hyundai", "Zuid-Korea"),
    "TMA" to WmiInfo("Hyundai", "Tsjechië"),
    "KNA" to WmiInfo("Kia", "Zuid-Korea"),
    "KNE" to WmiInfo("Kia", "Zuid-Korea"),
    "U5Y" to WmiInfo("Kia", "Slowakije"),
    "SB1" to WmiInfo("Toyota", "Verenigd Koninkrijk"),
    "JTD" to WmiInfo("Toyota", "Japan"),
    "YAR" to WmiInfo("Toyota", "Europa / België"),
    "1FA" to WmiInfo("Ford", "Verenigde Staten"),
    "1FT" to WmiInfo("Ford", "Verenigde Staten", "Bedrijfswagen / Pick-up"),
    "5YJ" to WmiInfo("Tesla", "Verenigde Staten", "Elektrisch"),
    "7SA" to WmiInfo("Tesla", "Verenigde Staten", "Elektrisch"),
    "XP7" to WmiInfo("Tesla", "Duitsland (Berlijn)", "Elektrisch"),
    "LRW" to WmiInfo("Tesla", "China", "Elektrisch"),
  )

  private val modernYearMap = mapOf(
    'Y' to "2000",
    '1' to "2001", '2' to "2002", '3' to "2003", '4' to "2004", '5' to "2005",
    '6' to "2006", '7' to "2007", '8' to "2008", '9' to "2009",
    'A' to "2010", 'B' to "2011", 'C' to "2012", 'D' to "2013", 'E' to "2014",
    'F' to "2015", 'G' to "2016", 'H' to "2017", 'J' to "2018", 'K' to "2019",
    'L' to "2020", 'M' to "2021", 'N' to "2022", 'P' to "2023", 'R' to "2024",
    'S' to "2025", 'T' to "2026", 'V' to "2027", 'W' to "2028", 'X' to "2029",
  )

  private val renaultPlants = mapOf(
    'B' to "Batilly (SOVAB, Frankrijk)",
    '6' to "Batilly (SOVAB, Frankrijk)",
    'S' to "Sandouville (Frankrijk)",
    '4' to "Sandouville (Frankrijk)",
    'M' to "Maubeuge (MCA, Frankrijk)",
    'Y' to "Maubeuge (MCA, Frankrijk)",
    'F' to "Flins (Frankrijk)",
    'D' to "Douai (Frankrijk)",
    'P' to "Palencia (Spanje)",
    'V' to "Valladolid (Spanje)",
    'T' to "Bursa (Oyak-Renault)",
    'U' to "Novo Mesto (Revoz, Slovenië)",
  )

  fun sanitizeInput(raw: String): SanitizedVinInput {
    var strippedForbidden = false
    val builder = StringBuilder(17)
    for (ch in raw.uppercase()) {
      if (ch.isWhitespace() || ch == '-') continue
      if (ch in forbiddenLetters) {
        strippedForbidden = true
        continue
      }
      if (validVinCharRegex.matches(ch.toString())) {
        if (builder.length < 17) {
          builder.append(ch)
        }
      }
    }
    return SanitizedVinInput(
      cleaned = builder.toString(),
      strippedForbiddenChars = strippedForbidden,
    )
  }

  fun decodeLocal(rawVin: String): VinDecodeResult {
    val vin = sanitizeInput(rawVin).cleaned
    if (vin.isEmpty()) {
      return VinDecodeResult(
        cleanedVin = "",
        validationStatus = VinValidationStatus.EMPTY,
      )
    }

    val validationStatus = when {
      vin.length < 17 -> VinValidationStatus.INCOMPLETE
      isIsoCheckDigitValid(vin) -> VinValidationStatus.VALID_LENGTH_ISO_CHECK_PASSED
      else -> VinValidationStatus.VALID_LENGTH_EU_FORMAT
    }

    val region = decodeRegion(vin[0])
    var countryHint = decodeCountryHint(vin)
    var make = ""
    var bodyHint = ""

    if (vin.length >= 3) {
      val wmi = vin.substring(0, 3)
      val wmiInfo = wmiTable[wmi]
      if (wmiInfo != null) {
        make = wmiInfo.make
        countryHint = wmiInfo.country
        bodyHint = wmiInfo.defaultBodyHint
      }
    }

    var modelHint = ""
    if (vin.length >= 5 && (make == "Renault" || vin.startsWith("VF1") || vin.startsWith("VN1"))) {
      val vds = vin.substring(3)
      val renaultHint = decodeRenaultVds(vds, vin.substring(0, 3))
      if (renaultHint.first.isNotBlank()) modelHint = renaultHint.first
      if (renaultHint.second.isNotBlank()) bodyHint = renaultHint.second
    }

    val modelYearHint = if (vin.length >= 10) {
      modernYearMap[vin[9]].orEmpty()
    } else {
      ""
    }

    val plantHint = if (vin.length >= 11 && (make == "Renault" || vin.startsWith("VF1") || vin.startsWith("VN1"))) {
      renaultPlants[vin[10]].orEmpty()
    } else {
      ""
    }

    return VinDecodeResult(
      cleanedVin = vin,
      validationStatus = validationStatus,
      region = region,
      countryHint = countryHint,
      make = make,
      modelHint = modelHint,
      modelYearHint = modelYearHint,
      bodyOrEngineHint = bodyHint,
      plantHint = plantHint,
      sourceLabel = "Lokaal (offline WMI / ISO 3779)",
    )
  }

  private fun decodeRenaultVds(vds: String, wmi: String): Pair<String, String> {
    if (wmi == "VN1") {
      return when {
        vds.startsWith("MA") -> "Master" to "Bestelwagen / Chassis"
        vds.startsWith("FL") || vds.startsWith("JL") -> "Trafic" to "Bestelwagen / Combi"
        else -> "" to "Bedrijfswagen (Batilly)"
      }
    }
    return when {
      vds.startsWith("MA") || vds.startsWith("MB") || vds.startsWith("MC") ->
        "Master" to "Bestelwagen / Chassis"
      vds.startsWith("FL") || vds.startsWith("JL") || vds.startsWith("EL") ->
        "Trafic" to "Bestelwagen / Combi"
      vds.startsWith("FW") || vds.startsWith("KW") || vds.startsWith("FC") || vds.startsWith("KC") ->
        "Kangoo" to "Bestelwagen / MPV"
      vds.startsWith("RFB") || vds.startsWith("RJA") || vds.startsWith("5R") || vds.startsWith("BH") ->
        "Clio" to "Hatchback"
      vds.startsWith("RJB") || vds.startsWith("2R") ->
        "Captur" to "Crossover / SUV"
      vds.startsWith("RF") || vds.startsWith("KZ") || vds.startsWith("BZ") || vds.startsWith("DZ") ->
        "Mégane" to "Hatchback / Estate"
      vds.startsWith("JZ") || vds.startsWith("RFA") ->
        "Scénic" to "MPV"
      vds.startsWith("HL") ->
        "Kadjar" to "SUV"
      vds.startsWith("AG") ->
        "Zoé" to "Elektrisch"
      else -> "" to ""
    }
  }

  fun isIsoCheckDigitValid(vin: String): Boolean {
    if (vin.length != 17) return false
    var sum = 0
    for (i in 0 until 17) {
      val ch = vin[i]
      val value = when {
        ch.isDigit() -> ch - '0'
        else -> isoTransliteration[ch] ?: return false
      }
      sum += value * isoWeights[i]
    }
    val remainder = sum % 11
    val expected = if (remainder == 10) 'X' else ('0' + remainder)
    return vin[8] == expected
  }

  private fun decodeRegion(firstChar: Char): String = when (firstChar) {
    in 'A'..'H' -> "Afrika"
    in 'J'..'R' -> "Azië"
    in 'S'..'Z' -> "Europa"
    '1', '4', '5' -> "Noord-Amerika (VS)"
    '2' -> "Noord-Amerika (Canada)"
    '3' -> "Noord-Amerika (Mexico)"
    '6', '7' -> "Oceanië"
    '8', '9' -> "Zuid-Amerika"
    else -> ""
  }

  private fun decodeCountryHint(vin: String): String {
    if (vin.length < 2) return ""
    val prefix2 = vin.substring(0, 2)
    return when {
      prefix2 in listOf("VF", "VG", "VH", "VJ", "VK", "VL", "VM", "VN", "VP", "VR") -> "Frankrijk"
      prefix2 in listOf("VS", "VT", "VU", "VV", "VW") -> "Spanje"
      prefix2.startsWith("W") -> "Duitsland"
      prefix2 in listOf("UU", "UV", "UW", "UX") -> "Roemenië"
      prefix2 in listOf("SA", "SB", "SC", "SD", "SE", "SF", "SG", "SH", "SJ", "SK", "SL", "SM") -> "Verenigd Koninkrijk"
      prefix2 in listOf("YS", "YT", "YU", "YV", "YW") -> "Zweden"
      prefix2 in listOf("ZA", "ZB", "ZC", "ZD", "ZE", "ZF", "ZG", "ZH", "ZJ", "ZK", "ZL", "ZM", "ZN", "ZP", "ZR") -> "Italië"
      prefix2 in listOf("TM", "TN", "TP", "TR") -> "Tsjechië"
      prefix2 in listOf("XL", "XM", "XN", "XP", "XR") -> "Nederland"
      prefix2 in listOf("YA", "YB", "YC", "YD", "YE") -> "België"
      prefix2.startsWith("J") -> "Japan"
      prefix2.startsWith("K") -> "Zuid-Korea"
      prefix2.startsWith("1") || prefix2.startsWith("4") || prefix2.startsWith("5") -> "Verenigde Staten"
      else -> ""
    }
  }
}
