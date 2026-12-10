package com.example.data.model

object FaultPresets {
  val makes = listOf(
    "Renault",
    "Dacia",
    "Nissan",
    "Peugeot",
    "Opel",
    "Volkswagen",
    "Ford",
    "Mercedes-Benz",
  )

  val modelsByMake = mapOf(
    "Renault" to listOf("Master", "Trafic", "Kangoo", "Clio", "Mégane", "Captur", "Scénic", "Kadjar"),
    "Dacia" to listOf("Dokker", "Duster", "Sandero", "Jogger", "Lodgy"),
    "Nissan" to listOf("NV400", "NV300", "Primastar", "Qashqai", "Townstar"),
    "Peugeot" to listOf("Boxer", "Expert", "Partner", "208", "308"),
    "Opel" to listOf("Movano", "Vivaro", "Combo", "Corsa", "Astra"),
    "Volkswagen" to listOf("Crafter", "Transporter", "Caddy", "Golf", "Passat"),
    "Ford" to listOf("Transit", "Transit Custom", "Connect", "Focus"),
    "Mercedes-Benz" to listOf("Sprinter", "Vito", "Citan", "A-Klasse"),
  )

  val systems = listOf(
    "Airbag/SRS",
    "Motor",
    "Injectie",
    "AdBlue",
    "Elektriciteit",
    "Remmen",
    "Carrosserie",
    "Transmissie",
    "Airco/HVAC",
  )

  val commonParts = listOf(
    "Airbagmodule",
    "Stekker",
    "Sensor",
    "Kabelboom",
    "ECU / Rekeneenheid",
    "Injector",
    "AdBlue-pomp",
    "NOx-sensor",
    "ABS-sensor",
    "Gloeibougie",
    "Massakabel",
  )

  val commonSymptoms = listOf(
    "Lampje airbag brandt",
    "Motorstoringslampje brandt",
    "AdBlue-waarschuwing",
    "Noodloop / vermogensverlies",
    "Start slecht of niet",
    "Elektrische storing / uitval",
  )

  val commonCauses = listOf(
    "Mogelijke waterinsijpeling",
    "Corrosie / slecht contact stekker",
    "Kabelbreuk",
    "Defecte sensor",
    "Massaprobleem",
    "Vervuiling / verstopping",
  )

  val dtcPrefixes = listOf("DF", "P0", "P2", "B1", "C1", "U0")

  val filterVehicleShortcuts = listOf("Renault", "Master", "Trafic", "Kangoo", "Clio", "Mégane")

  fun modelsForMake(make: String): List<String> {
    val matched = modelsByMake.entries.firstOrNull { it.key.equals(make.trim(), ignoreCase = true) }?.value
    return matched ?: modelsByMake["Renault"].orEmpty()
  }
}
