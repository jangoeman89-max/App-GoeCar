package com.example

import com.example.data.json.FaultJsonSerializer
import com.example.data.local.SeedData
import com.example.data.model.DateTimeUtils
import com.example.data.model.DtcCodeItem
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.data.model.FaultVehicleItem
import com.example.data.vin.VinDecoder
import com.example.data.vin.VinValidationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun vinSanitizer_uppercasesStripsIOQAndLimitsTo17Chars() {
    val sanitized = VinDecoder.sanitizeInput("vf1-ma0ioq1k6123456789")
    assertTrue(sanitized.strippedForbiddenChars)
    assertEquals(17, sanitized.cleaned.length)
    assertEquals("VF1MA01K612345678", sanitized.cleaned)
    assertFalse(sanitized.cleaned.contains('I'))
    assertFalse(sanitized.cleaned.contains('O'))
    assertFalse(sanitized.cleaned.contains('Q'))
  }

  @Test
  fun vinDecoder_decodesRenaultMasterLocallyOffline() {
    val decoded = VinDecoder.decodeLocal("VF1MA0001K6123456")
    assertEquals(17, decoded.length)
    assertTrue(decoded.isComplete17)
    assertEquals("Renault", decoded.make)
    assertEquals("Master", decoded.modelHint)
    assertEquals("2019", decoded.modelYearHint)
    assertEquals("Frankrijk", decoded.countryHint)
    assertEquals("Europa", decoded.region)
    assertTrue(decoded.plantHint.contains("Batilly"))
  }

  @Test
  fun vinDecoder_validatesIso3779CheckDigitAndIncompleteLength() {
    val partial = VinDecoder.decodeLocal("VF1MA")
    assertEquals(VinValidationStatus.INCOMPLETE, partial.validationStatus)
    assertEquals("Renault", partial.make)
    assertEquals("Master", partial.modelHint)

    // Known valid ISO 3779 check digit VIN (1M8GDM9AXKP042788 -> pos 9 is 'X')
    val isoValid = VinDecoder.decodeLocal("1M8GDM9AXKP042788")
    assertEquals(VinValidationStatus.VALID_LENGTH_ISO_CHECK_PASSED, isoValid.validationStatus)
  }

  @Test
  fun jsonSerializer_roundTripPreservesVinAndSupportsKnowledgeBaseAnonymization() {
    val serializer = FaultJsonSerializer()
    val record = FaultRecord(
      id = "id-vin-1",
      vehicles = listOf(
        FaultVehicleItem(
          id = "v1",
          make = "Renault",
          model = "Master",
          yearOrVariant = "2019 · 2.3 dCi",
          licensePlate = "V-482-RN",
          vin = "VF1MA0001K6123456",
          customerReference = "Klant Jansen / Werkbon 412",
        ),
      ),
      systemCategory = "Airbag/SRS",
      affectedPart = "Airbagmodule",
      dtcCodes = listOf(DtcCodeItem("d1", "DF001", "Interne fout")),
      symptoms = "Lampje airbag brandt",
      suspectedCause = "Mogelijke waterinsijpeling",
      finalSolution = "",
      status = FaultStatus.OPEN,
      faultDateIso = "2026-12-09",
      createdAtIso = "2026-12-09T10:00:00Z",
      updatedAtIso = "2026-12-09T10:00:00Z",
    )

    // 1. Full backup keeps VIN, plate, and customerReference
    val fullJson = serializer.serialize(listOf(record), omitSensitiveVehicleIdentifiers = false)
    assertTrue(fullJson.contains("\"schemaVersion\": 3"))
    assertTrue(fullJson.contains("\"anonymizedForKnowledgeBase\": false"))
    assertTrue(fullJson.contains("\"VF1MA0001K6123456\""))
    assertTrue(fullJson.contains("\"V-482-RN\""))
    assertTrue(fullJson.contains("\"Klant Jansen / Werkbon 412\""))

    val parsedFull = serializer.parseAndValidate(fullJson).getOrThrow()
    val restoredVehicle = parsedFull.records.single().vehicles.single()
    assertEquals("VF1MA0001K6123456", restoredVehicle.vin)
    assertEquals("V-482-RN", restoredVehicle.licensePlate)
    assertEquals("Klant Jansen / Werkbon 412", restoredVehicle.customerReference)

    // 2. Knowledge-base export omits VIN, plate, and customerReference
    val anonJson = serializer.serialize(listOf(record), omitSensitiveVehicleIdentifiers = true)
    assertTrue(anonJson.contains("\"anonymizedForKnowledgeBase\": true"))
    assertFalse(anonJson.contains("VF1MA0001K6123456"))
    assertFalse(anonJson.contains("V-482-RN"))
    assertFalse(anonJson.contains("Klant Jansen / Werkbon 412"))

    val parsedAnon = serializer.parseAndValidate(anonJson).getOrThrow()
    assertTrue(parsedAnon.anonymizedForKnowledgeBase)
    val anonVehicle = parsedAnon.records.single().vehicles.single()
    assertEquals("Renault", anonVehicle.make)
    assertEquals("Master", anonVehicle.model)
    assertEquals("", anonVehicle.vin)
    assertEquals("", anonVehicle.licensePlate)
    assertEquals("", anonVehicle.customerReference)
  }

  @Test
  fun jsonSerializer_supportsLegacyV1SingleVehicleSchema() {
    val serializer = FaultJsonSerializer()
    val legacyJson = """
      {
        "schemaVersion": 1,
        "format": "storinglog-portal-v1",
        "exportedAt": "2026-12-09T10:00:00Z",
        "entriesCount": 1,
        "entries": [
          {
            "id": "legacy-1",
            "vehicle": {
              "make": "Renault",
              "model": "Clio",
              "yearOrVariant": "2021 · 1.0 TCe",
              "licensePlate": "K-123-AB"
            },
            "systemCategory": "Motor",
            "affectedPart": "Sensor",
            "dtcCodes": [{"code": "P0340", "description": "Nokkenassensor"}],
            "symptoms": "Start slecht",
            "suspectedCause": "Defecte sensor",
            "finalSolution": "",
            "status": "open",
            "faultDate": "2026-12-09"
          }
        ]
      }
    """.trimIndent()

    val parsed = serializer.parseAndValidate(legacyJson)
    assertTrue(parsed.isSuccess)
    val record = parsed.getOrThrow().records.single()
    assertEquals(1, record.vehicles.size)
    assertEquals("Renault", record.vehicleMake)
    assertEquals("Clio", record.vehicleModel)
    assertEquals("P0340", record.dtcCodes.single().code)
  }

  @Test
  fun faultSearch_matchesVinAndLinkedModels() {
    val base = SeedData.starterRecords()[1]
    val withVin = base.copy(
      vehicles = base.vehicles.mapIndexed { idx, v ->
        if (idx == 0) v.copy(vin = "VF1FL0002L4998877", customerReference = "Werkbon-77") else v
      }
    )
    assertTrue(withVin.matchesQuery("VF1FL0002L4998877"))
    assertTrue(withVin.matchesQuery("Werkbon-77"))
    assertTrue(withVin.matchesVehicleKeyword("Master"))
  }

  @Test
  fun dateTimeUtils_convertsIsoDateAndEpochRoundTrip() {
    val millis = DateTimeUtils.isoDateToUtcMidnightMillis("2026-12-09")!!
    assertEquals("2026-12-09", DateTimeUtils.epochMillisToIsoDate(millis))
  }
}
