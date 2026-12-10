package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DateTimeUtils
import com.example.data.model.DtcCodeItem
import com.example.data.model.FaultPresets
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.data.model.FaultVehicleItem
import com.example.data.vin.OnlineVinLookupClient
import com.example.data.vin.VinDecodeResult
import com.example.data.vin.VinDecoder
import com.example.data.vin.VinValidationStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.colors
import com.example.ui.theme.DiagnosticGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.StatusInvestigatingContainer
import com.example.ui.theme.StatusInvestigatingContent
import com.example.ui.theme.StatusResolvedContainer
import com.example.ui.theme.StatusResolvedContent
import com.example.ui.theme.WorkshopSlateDark
import kotlinx.coroutines.launch
import java.util.UUID

private data class EditableVehicleRow(
  val id: String = UUID.randomUUID().toString(),
  val make: String = "Renault",
  val model: String = "",
  val yearOrVariant: String = "",
  val licensePlate: String = "",
  val vin: String = "",
  val customerReference: String = "",
  val makeWasManuallyEdited: Boolean = false,
  val forbiddenVinCharWarning: Boolean = false,
  val onlineDecodeResult: VinDecodeResult? = null,
  val onlineLookupNotice: String? = null,
  val isLookingUpOnline: Boolean = false,
)

private data class PendingVinOverwriteDialog(
  val rowIndex: Int,
  val decoded: VinDecodeResult,
  val conflicts: List<String>,
)

private data class EditableDtcRow(
  val id: String = UUID.randomUUID().toString(),
  val code: String = "",
  val description: String = "",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FaultEditScreen(
  existingRecord: FaultRecord?,
  onBack: () -> Unit,
  onSave: (FaultRecord) -> Unit,
) {
  val isEditing = existingRecord != null
  val scope = rememberCoroutineScope()

  val vehicleRows = remember(existingRecord?.id) {
    mutableStateListOf<EditableVehicleRow>().apply {
      val existingVehicles = existingRecord?.vehicles.orEmpty()
      if (existingVehicles.isEmpty()) {
        add(EditableVehicleRow())
      } else {
        addAll(
          existingVehicles.map {
            EditableVehicleRow(
              id = it.id,
              make = it.make,
              model = it.model,
              yearOrVariant = it.yearOrVariant,
              licensePlate = it.licensePlate,
              vin = it.vin,
              customerReference = it.customerReference,
              makeWasManuallyEdited = true,
            )
          }
        )
      }
    }
  }

  var systemCategory by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.systemCategory ?: "Airbag/SRS")
  }
  var affectedPart by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.affectedPart ?: "")
  }
  var symptoms by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.symptoms ?: "")
  }
  var suspectedCause by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.suspectedCause ?: "")
  }
  var finalSolution by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.finalSolution ?: "")
  }
  var status by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.status ?: FaultStatus.OPEN)
  }
  var faultDateIso by remember(existingRecord?.id) {
    mutableStateOf(existingRecord?.faultDateIso ?: DateTimeUtils.todayIsoDate())
  }

  val dtcRows = remember(existingRecord?.id) {
    mutableStateListOf<EditableDtcRow>().apply {
      val existingDtcs = existingRecord?.dtcCodes.orEmpty()
      if (existingDtcs.isEmpty()) {
        add(EditableDtcRow())
      } else {
        addAll(existingDtcs.map { EditableDtcRow(id = it.id, code = it.code, description = it.description) })
      }
    }
  }

  var validationError by remember { mutableStateOf<String?>(null) }
  var showDatePicker by remember { mutableStateOf(false) }
  var pendingOverwriteDialog by remember { mutableStateOf<PendingVinOverwriteDialog?>(null) }

  fun buildConflicts(row: EditableVehicleRow, decoded: VinDecodeResult): List<String> {
    val conflicts = mutableListOf<String>()
    val canAutoReplaceDefaultMake = !row.makeWasManuallyEdited && row.model.isBlank()
    if (
      decoded.make.isNotBlank() &&
      row.make.isNotBlank() &&
      !row.make.equals(decoded.make, ignoreCase = true) &&
      !canAutoReplaceDefaultMake
    ) {
      conflicts.add("Merk: \"${row.make}\" → \"${decoded.make}\"")
    }
    if (
      decoded.modelHint.isNotBlank() &&
      row.model.isNotBlank() &&
      !row.model.equals(decoded.modelHint, ignoreCase = true)
    ) {
      conflicts.add("Model: \"${row.model}\" → \"${decoded.modelHint}\"")
    }
    val suggestedVariant = decoded.suggestedYearOrVariant
    if (
      suggestedVariant.isNotBlank() &&
      row.yearOrVariant.isNotBlank() &&
      !row.yearOrVariant.equals(suggestedVariant, ignoreCase = true)
    ) {
      conflicts.add("Bouwjaar/variant: \"${row.yearOrVariant}\" → \"$suggestedVariant\"")
    }
    return conflicts
  }

  fun applyDecodedToEmptyFieldsOnly(index: Int, decoded: VinDecodeResult) {
    val current = vehicleRows.getOrNull(index) ?: return
    val canFillDefaultMake = current.make.isBlank() || (!current.makeWasManuallyEdited && current.model.isBlank())
    val updatedMake = if (decoded.make.isNotBlank() && canFillDefaultMake) {
      decoded.make
    } else {
      current.make
    }
    val updatedModel = if (decoded.modelHint.isNotBlank() && current.model.isBlank()) {
      decoded.modelHint
    } else {
      current.model
    }
    val updatedYearOrVariant = if (decoded.suggestedYearOrVariant.isNotBlank() && current.yearOrVariant.isBlank()) {
      decoded.suggestedYearOrVariant
    } else {
      current.yearOrVariant
    }
    vehicleRows[index] = current.copy(
      make = updatedMake,
      model = updatedModel,
      yearOrVariant = updatedYearOrVariant,
    )
  }

  fun applyDecodedWithOverwrite(index: Int, decoded: VinDecodeResult) {
    val current = vehicleRows.getOrNull(index) ?: return
    vehicleRows[index] = current.copy(
      make = decoded.make.ifBlank { current.make },
      model = decoded.modelHint.ifBlank { current.model },
      yearOrVariant = decoded.suggestedYearOrVariant.ifBlank { current.yearOrVariant },
    )
  }

  fun handleApplyVinClick(index: Int, decoded: VinDecodeResult) {
    val current = vehicleRows.getOrNull(index) ?: return
    val conflicts = buildConflicts(current, decoded)
    if (conflicts.isEmpty()) {
      applyDecodedToEmptyFieldsOnly(index, decoded)
    } else {
      pendingOverwriteDialog = PendingVinOverwriteDialog(
        rowIndex = index,
        decoded = decoded,
        conflicts = conflicts,
      )
    }
  }

  fun toggleQuickRenaultModel(modelName: String) {
    val existingIndex = vehicleRows.indexOfFirst {
      it.make.equals("Renault", ignoreCase = true) && it.model.equals(modelName, ignoreCase = true)
    }
    if (existingIndex >= 0) {
      if (vehicleRows.size > 1) {
        vehicleRows.removeAt(existingIndex)
      }
    } else {
      val blankIndex = vehicleRows.indexOfFirst {
        it.make.equals("Renault", ignoreCase = true) && it.model.isBlank()
      }
      if (blankIndex >= 0) {
        vehicleRows[blankIndex] = vehicleRows[blankIndex].copy(model = modelName)
      } else {
        vehicleRows.add(EditableVehicleRow(make = "Renault", model = modelName))
      }
    }
    validationError = null
  }

  fun attemptSave() {
    val validVehicles = vehicleRows.filter {
      it.make.isNotBlank() || it.model.isNotBlank() || it.vin.isNotBlank()
    }
    if (validVehicles.isEmpty()) {
      validationError = "Vul ten minste het merk, model of VIN van één voertuig in."
      return
    }
    if (symptoms.isBlank() && affectedPart.isBlank() && dtcRows.all { it.code.isBlank() }) {
      validationError = "Vul een symptoom, onderdeel of DTC-code in om de storing op te slaan."
      return
    }

    val now = DateTimeUtils.nowIsoUtc()
    val record = FaultRecord(
      id = existingRecord?.id ?: UUID.randomUUID().toString(),
      vehicles = validVehicles.map { v ->
        FaultVehicleItem(
          id = v.id,
          make = v.make.trim(),
          model = v.model.trim(),
          yearOrVariant = v.yearOrVariant.trim(),
          licensePlate = v.licensePlate.trim().uppercase(),
          vin = VinDecoder.sanitizeInput(v.vin).cleaned,
          customerReference = v.customerReference.trim(),
        )
      },
      systemCategory = systemCategory.trim(),
      affectedPart = affectedPart.trim(),
      dtcCodes = dtcRows
        .filter { it.code.isNotBlank() || it.description.isNotBlank() }
        .map { DtcCodeItem(id = it.id, code = it.code.trim().uppercase(), description = it.description.trim()) },
      symptoms = symptoms.trim(),
      suspectedCause = suspectedCause.trim(),
      finalSolution = finalSolution.trim(),
      status = status,
      faultDateIso = faultDateIso,
      createdAtIso = existingRecord?.createdAtIso ?: now,
      updatedAtIso = now,
    )
    onSave(record)
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = MaterialTheme.colorScheme.onPrimary,
          navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
          actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Annuleren en terug",
            )
          }
        },
        title = {
          Text(
            text = if (isEditing) "Storing bewerken" else "Nieuwe storing",
            style = MaterialTheme.typography.titleLarge,
          )
        },
        actions = {
          TextButton(
            onClick = ::attemptSave,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Filled.Check,
              contentDescription = null,
              tint = DiagnosticGold,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Opslaan",
              color = DiagnosticGold,
              fontWeight = FontWeight.Bold,
            )
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 760.dp)
          .verticalScroll(rememberScrollState())
          .imePadding()
          .navigationBarsPadding()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (validationError != null) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = validationError!!,
              modifier = Modifier.padding(14.dp),
              color = MaterialTheme.colorScheme.onErrorContainer,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        // Section 1: Vehicles, VIN Decoder & Multi-model linking
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(
              title = "Voertuigen, VIN & modellen (${vehicleRows.size})",
              icon = Icons.Filled.DirectionsCar,
            )
            Text(
              text = "Voer optioneel een VIN in om merk, bouwjaar en model vooraf in te vullen, of koppel snel meerdere modellen.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
              text = "Snel meerdere Renault-modellen koppelen",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.modelsForMake("Renault").forEach { model ->
                val isLinked = vehicleRows.any {
                  it.make.equals("Renault", ignoreCase = true) && it.model.equals(model, ignoreCase = true)
                }
                FilterChip(
                  selected = isLinked,
                  onClick = { toggleQuickRenaultModel(model) },
                  label = {
                    Text(
                      text = model,
                      fontWeight = if (isLinked) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  leadingIcon = if (isLinked) {
                    {
                      Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else null,
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = DiagnosticGold,
                  ),
                  modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("quick_model_chip_$model"),
                )
              }
            }

            vehicleRows.forEachIndexed { index, row ->
              val localDecoded = remember(row.vin) { VinDecoder.decodeLocal(row.vin) }
              val activeDecoded = row.onlineDecodeResult?.takeIf { it.cleanedVin == localDecoded.cleanedVin } ?: localDecoded

              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = if (vehicleRows.size == 1) "Voertuiggegevens" else "Voertuig / model #${index + 1}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    if (vehicleRows.size > 1) {
                      IconButton(
                        onClick = { vehicleRows.removeAt(index) },
                        modifier = Modifier
                          .minimumInteractiveComponentSize()
                          .testTag("remove_vehicle_$index"),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "Voertuig verwijderen",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }

                  // VIN Input + Live Decoder Box
                  VinDecoderSection(
                    vin = row.vin,
                    decoded = activeDecoded,
                    forbiddenCharWarning = row.forbiddenVinCharWarning,
                    isLookingUpOnline = row.isLookingUpOnline,
                    onlineNotice = row.onlineLookupNotice,
                    rowIndex = index,
                    onVinChange = { rawInput ->
                      val sanitized = VinDecoder.sanitizeInput(rawInput)
                      val prevRow = vehicleRows[index]
                      val updatedRow = prevRow.copy(
                        vin = sanitized.cleaned,
                        forbiddenVinCharWarning = sanitized.strippedForbiddenChars,
                        onlineDecodeResult = null,
                        onlineLookupNotice = null,
                      )
                      vehicleRows[index] = updatedRow
                      val decodedNow = VinDecoder.decodeLocal(sanitized.cleaned)
                      if (decodedNow.hasAnyDecodedData && sanitized.cleaned.length >= 3) {
                        // Only auto-prefill blank/untouched fields; never overwrite manual input!
                        applyDecodedToEmptyFieldsOnly(index, decodedNow)
                      }
                      validationError = null
                    },
                    onClearVin = {
                      vehicleRows[index] = vehicleRows[index].copy(
                        vin = "",
                        forbiddenVinCharWarning = false,
                        onlineDecodeResult = null,
                        onlineLookupNotice = null,
                      )
                    },
                    onApplyDecoded = {
                      handleApplyVinClick(index, activeDecoded)
                    },
                    onLookupOnline = {
                      val currentVin = vehicleRows[index].vin
                      vehicleRows[index] = vehicleRows[index].copy(
                        isLookingUpOnline = true,
                        onlineLookupNotice = null,
                      )
                      scope.launch {
                        val (result, notice) = OnlineVinLookupClient.lookupWithFallback(currentVin)
                        val latest = vehicleRows.getOrNull(index) ?: return@launch
                        if (latest.vin == result.cleanedVin) {
                          vehicleRows[index] = latest.copy(
                            isLookingUpOnline = false,
                            onlineDecodeResult = result,
                            onlineLookupNotice = notice,
                          )
                          if (result.hasAnyDecodedData) {
                            applyDecodedToEmptyFieldsOnly(index, result)
                          }
                        }
                      }
                    },
                  )

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FaultPresets.makes.forEach { make ->
                      FilterChip(
                        selected = row.make.equals(make, ignoreCase = true),
                        onClick = {
                          vehicleRows[index] = row.copy(make = make, makeWasManuallyEdited = true)
                        },
                        label = { Text(make) },
                        modifier = Modifier.heightIn(min = 40.dp),
                      )
                    }
                  }

                  OutlinedTextField(
                    value = row.make,
                    onValueChange = { newVal ->
                      vehicleRows[index] = row.copy(make = newVal, makeWasManuallyEdited = true)
                      validationError = null
                    },
                    label = { Text("Merk") },
                    placeholder = { Text("bv. Renault") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                      capitalization = KeyboardCapitalization.Words,
                      imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("make_input_$index"),
                    shape = RoundedCornerShape(12.dp),
                  )

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    FaultPresets.modelsForMake(row.make).forEach { model ->
                      FilterChip(
                        selected = row.model.equals(model, ignoreCase = true),
                        onClick = {
                          vehicleRows[index] = row.copy(model = model)
                          validationError = null
                        },
                        label = { Text(model) },
                        modifier = Modifier.heightIn(min = 40.dp),
                      )
                    }
                  }

                  OutlinedTextField(
                    value = row.model,
                    onValueChange = { newVal ->
                      vehicleRows[index] = row.copy(model = newVal)
                      validationError = null
                    },
                    label = { Text("Model") },
                    placeholder = { Text("bv. Master, Trafic, Kangoo, Clio, Mégane") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                      capitalization = KeyboardCapitalization.Words,
                      imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("model_input_$index"),
                    shape = RoundedCornerShape(12.dp),
                  )

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    OutlinedTextField(
                      value = row.yearOrVariant,
                      onValueChange = { newVal ->
                        vehicleRows[index] = row.copy(yearOrVariant = newVal)
                      },
                      label = { Text("Bouwjaar / variant") },
                      placeholder = { Text("bv. 2019 · 2.3 dCi") },
                      singleLine = true,
                      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                      modifier = Modifier.weight(1.4f),
                      shape = RoundedCornerShape(12.dp),
                    )
                    OutlinedTextField(
                      value = row.licensePlate,
                      onValueChange = { newVal ->
                        vehicleRows[index] = row.copy(licensePlate = newVal.uppercase())
                      },
                      label = { Text("Kenteken (opt.)") },
                      placeholder = { Text("V-482-RN") },
                      singleLine = true,
                      textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                      ),
                      keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next,
                      ),
                      modifier = Modifier.weight(1f),
                      shape = RoundedCornerShape(12.dp),
                    )
                  }

                  OutlinedTextField(
                    value = row.customerReference,
                    onValueChange = { newVal ->
                      vehicleRows[index] = row.copy(customerReference = newVal)
                    },
                    label = { Text("Klantreferentie / werkbon (optioneel)") },
                    placeholder = { Text("bv. Werkbon #412 of klantnaam") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                      capitalization = KeyboardCapitalization.Sentences,
                      imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("customer_ref_input_$index"),
                    shape = RoundedCornerShape(12.dp),
                  )
                }
              }
            }

            OutlinedButton(
              onClick = { vehicleRows.add(EditableVehicleRow()) },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("add_vehicle_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Extra voertuig / model toevoegen")
            }
          }
        }

        // Section 2: System & Affected Part
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "Systeem & Betrokken onderdeel", icon = Icons.Filled.Build)

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.systems.forEach { system ->
                FilterChip(
                  selected = systemCategory.equals(system, ignoreCase = true),
                  onClick = { systemCategory = system },
                  label = { Text(system) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                  modifier = Modifier.heightIn(min = 44.dp),
                )
              }
            }

            OutlinedTextField(
              value = systemCategory,
              onValueChange = { systemCategory = it },
              label = { Text("Systeem (of eigen keuze)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
            )

            Text(
              text = "Veelvoorkomende onderdelen",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.commonParts.forEach { part ->
                SuggestionChip(
                  onClick = {
                    affectedPart = if (affectedPart.isBlank()) {
                      part
                    } else if (!affectedPart.contains(part, ignoreCase = true)) {
                      "$affectedPart, $part"
                    } else {
                      affectedPart
                    }
                    validationError = null
                  },
                  label = { Text(part) },
                  modifier = Modifier.heightIn(min = 42.dp),
                )
              }
            }

            OutlinedTextField(
              value = affectedPart,
              onValueChange = {
                affectedPart = it
                validationError = null
              },
              label = { Text("Betrokken onderdeel") },
              placeholder = { Text("bv. Airbagmodule, stekker, sensor, kabelboom") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("affected_part_input"),
              shape = RoundedCornerShape(12.dp),
            )
          }
        }

        // Section 3: DTC Codes (Separate structured list)
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "DTC-foutcode(s) & Omschrijving", icon = Icons.Filled.Code)
            Text(
              text = "Elke code wordt apart opgeslagen voor snel zoeken en overzichtelijke JSON-export.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            dtcRows.forEachIndexed { index, row ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "DTC #${index + 1}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    if (dtcRows.size > 1) {
                      IconButton(
                        onClick = { dtcRows.removeAt(index) },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.DeleteOutline,
                          contentDescription = "DTC-code verwijderen",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }

                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    FaultPresets.dtcPrefixes.forEach { prefix ->
                      SuggestionChip(
                        onClick = {
                          val current = row.code
                          val updated = if (current.isBlank()) prefix else current
                          dtcRows[index] = row.copy(code = updated)
                        },
                        label = {
                          Text(
                            text = prefix,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                          )
                        },
                        modifier = Modifier.heightIn(min = 38.dp),
                      )
                    }
                  }

                  OutlinedTextField(
                    value = row.code,
                    onValueChange = { newVal ->
                      dtcRows[index] = row.copy(code = newVal.uppercase())
                      validationError = null
                    },
                    label = { Text("DTC-code") },
                    placeholder = { Text("bv. DF001, P20EE, B1001") },
                    singleLine = true,
                    textStyle = TextStyle(
                      fontFamily = JetBrainsMonoFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 16.sp,
                    ),
                    keyboardOptions = KeyboardOptions(
                      capitalization = KeyboardCapitalization.Characters,
                      imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("dtc_code_input_$index"),
                    shape = RoundedCornerShape(12.dp),
                  )

                  OutlinedTextField(
                    value = row.description,
                    onValueChange = { newVal ->
                      dtcRows[index] = row.copy(description = newVal)
                    },
                    label = { Text("Omschrijving DTC-code") },
                    placeholder = { Text("bv. Rekeneenheid airbag — interne fout") },
                    minLines = 2,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(
                      capitalization = KeyboardCapitalization.Sentences,
                    ),
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("dtc_desc_input_$index"),
                    shape = RoundedCornerShape(12.dp),
                  )
                }
              }
            }

            OutlinedButton(
              onClick = { dtcRows.add(EditableDtcRow()) },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Extra DTC-code toevoegen")
            }
          }
        }

        // Section 4: Symptoms, Suspected Cause, Solution
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "Diagnose & Werkzaamheden", icon = Icons.Filled.MedicalServices)

            Text(
              text = "Snelle symptomen",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.commonSymptoms.forEach { preset ->
                SuggestionChip(
                  onClick = {
                    symptoms = if (symptoms.isBlank()) preset else "$symptoms; $preset"
                    validationError = null
                  },
                  label = { Text(preset) },
                  modifier = Modifier.heightIn(min = 42.dp),
                )
              }
            }

            OutlinedTextField(
              value = symptoms,
              onValueChange = {
                symptoms = it
                validationError = null
              },
              label = { Text("Symptomen") },
              placeholder = { Text("bv. Lampje airbag brandt continu op dashboard") },
              minLines = 2,
              maxLines = 5,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("symptoms_input"),
              shape = RoundedCornerShape(12.dp),
            )

            Text(
              text = "Snelle vermoedelijke oorzaken",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.commonCauses.forEach { preset ->
                SuggestionChip(
                  onClick = {
                    suspectedCause = if (suspectedCause.isBlank()) preset else "$suspectedCause; $preset"
                  },
                  label = { Text(preset) },
                  modifier = Modifier.heightIn(min = 42.dp),
                )
              }
            }

            OutlinedTextField(
              value = suspectedCause,
              onValueChange = { suspectedCause = it },
              label = { Text("Vermoedelijke oorzaak") },
              placeholder = { Text("bv. Mogelijke waterinsijpeling bij stekkerverbinding") },
              minLines = 2,
              maxLines = 5,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("cause_input"),
              shape = RoundedCornerShape(12.dp),
            )

            OutlinedTextField(
              value = finalSolution,
              onValueChange = { finalSolution = it },
              label = { Text("Definitieve oplossing / uitgevoerde werkzaamheden") },
              placeholder = { Text("Laat leeg indien nog in te vullen") },
              minLines = 3,
              maxLines = 6,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("solution_input"),
              shape = RoundedCornerShape(12.dp),
            )
          }
        }

        // Section 5: Status & Date
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "Status & Datum", icon = Icons.Filled.CalendarToday)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultStatus.entries.forEach { option ->
                val selected = status == option
                val colors = option.colors()
                FilterChip(
                  selected = selected,
                  onClick = { status = option },
                  label = {
                    Text(
                      text = option.labelNl,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.container,
                    selectedLabelColor = colors.content,
                  ),
                  modifier = Modifier.heightIn(min = 48.dp),
                )
              }
            }

            OutlinedButton(
              onClick = { showDatePicker = true },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.CalendarToday, contentDescription = null)
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "Datum storing: ${DateTimeUtils.formatDisplayDate(faultDateIso)} ($faultDateIso)",
                style = MaterialTheme.typography.bodyMedium,
              )
            }
          }
        }

        // Save Action Button
        Button(
          onClick = ::attemptSave,
          colors = ButtonDefaults.buttonColors(
            containerColor = DiagnosticGold,
            contentColor = WorkshopSlateDark,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("save_fault_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(Icons.Filled.Check, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isEditing) "Wijzigingen opslaan" else "Storing opslaan in logboek",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  pendingOverwriteDialog?.let { dialog ->
    AlertDialog(
      onDismissRequest = { pendingOverwriteDialog = null },
      title = { Text("Bestaande invoer overschrijven?") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("De VIN-decoder heeft afwijkende waarden gevonden voor reeds ingevulde velden:")
          dialog.conflicts.forEach { item ->
            Text(
              text = "• $item",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "Wil je deze velden overschrijven of alleen lege velden aanvullen?",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              applyDecodedToEmptyFieldsOnly(dialog.rowIndex, dialog.decoded)
              pendingOverwriteDialog = null
            },
          ) {
            Text("Alleen lege vullen")
          }
          Button(
            onClick = {
              applyDecodedWithOverwrite(dialog.rowIndex, dialog.decoded)
              pendingOverwriteDialog = null
            },
          ) {
            Text("Overschrijven")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingOverwriteDialog = null }) {
          Text("Annuleren")
        }
      },
    )
  }

  if (showDatePicker) {
    val initialMillis = remember(faultDateIso) {
      DateTimeUtils.isoDateToUtcMidnightMillis(faultDateIso)
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              faultDateIso = DateTimeUtils.epochMillisToIsoDate(millis)
            }
            showDatePicker = false
          },
        ) {
          Text("Kiezen")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Annuleren")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@Composable
private fun VinDecoderSection(
  vin: String,
  decoded: VinDecodeResult,
  forbiddenCharWarning: Boolean,
  isLookingUpOnline: Boolean,
  onlineNotice: String?,
  rowIndex: Int,
  onVinChange: (String) -> Unit,
  onClearVin: () -> Unit,
  onApplyDecoded: () -> Unit,
  onLookupOnline: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Filled.QrCode2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "VIN-decoder (chassisnummer)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = when (decoded.validationStatus) {
            VinValidationStatus.VALID_LENGTH_ISO_CHECK_PASSED,
            VinValidationStatus.VALID_LENGTH_EU_FORMAT -> StatusResolvedContainer
            VinValidationStatus.INCOMPLETE -> StatusInvestigatingContainer
            VinValidationStatus.EMPTY -> MaterialTheme.colorScheme.surfaceVariant
          },
        ) {
          Text(
            text = "${vin.length} / 17",
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = when (decoded.validationStatus) {
              VinValidationStatus.VALID_LENGTH_ISO_CHECK_PASSED,
              VinValidationStatus.VALID_LENGTH_EU_FORMAT -> StatusResolvedContent
              VinValidationStatus.INCOMPLETE -> StatusInvestigatingContent
              VinValidationStatus.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }

      OutlinedTextField(
        value = vin,
        onValueChange = onVinChange,
        label = { Text("VIN (17 tekens, zonder I, O, Q)") },
        placeholder = { Text("bv. VF1MA000161234567") },
        singleLine = true,
        textStyle = TextStyle(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp,
          letterSpacing = 0.8.sp,
        ),
        trailingIcon = {
          if (vin.isNotEmpty()) {
            IconButton(
              onClick = onClearVin,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = "VIN wissen",
              )
            }
          }
        },
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Characters,
          imeAction = ImeAction.Next,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("vin_input_$rowIndex"),
        shape = RoundedCornerShape(10.dp),
      )

      // Length / Validity / Forbidden char status
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        val statusIcon = if (decoded.isComplete17) Icons.Filled.CheckCircle else Icons.Filled.Info
        val statusTint = if (decoded.isComplete17) {
          StatusResolvedContent
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        }
        Icon(
          imageVector = statusIcon,
          contentDescription = null,
          tint = statusTint,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = when {
            forbiddenCharWarning -> "Letters I, O en Q komen niet voor in een VIN en zijn automatisch overgeslagen."
            decoded.validationStatus == VinValidationStatus.INCOMPLETE ->
              "Nog ${17 - vin.length} tekens voor volledig VIN (WMI-herkenning vanaf 3 tekens)."
            else -> decoded.validationStatus.labelNl
          },
          style = MaterialTheme.typography.bodySmall,
          color = if (forbiddenCharWarning) MaterialTheme.colorScheme.error else statusTint,
        )
      }

      AnimatedVisibility(visible = decoded.hasAnyDecodedData) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Herkend uit VIN · ${decoded.sourceLabel}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
              fontWeight = FontWeight.Bold,
            )
            val summaryLines = buildList {
              if (decoded.make.isNotBlank()) add("Merk: ${decoded.make}")
              if (decoded.modelHint.isNotBlank()) add("Model: ${decoded.modelHint}")
              if (decoded.modelYearHint.isNotBlank()) add("Modeljaar (pos. 10): ${decoded.modelYearHint}")
              if (decoded.region.isNotBlank() || decoded.countryHint.isNotBlank()) {
                val loc = listOf(decoded.countryHint, decoded.region).filter { it.isNotBlank() }.joinToString(" · ")
                add("Regio: $loc")
              }
              if (decoded.plantHint.isNotBlank()) add("Fabriek (pos. 11): ${decoded.plantHint}")
              if (decoded.bodyOrEngineHint.isNotBlank()) add("Type/carrosserie: ${decoded.bodyOrEngineHint}")
            }
            Text(
              text = summaryLines.joinToString("\n"),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onApplyDecoded,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp)
                  .testTag("apply_vin_button_$rowIndex"),
              ) {
                Icon(
                  imageVector = Icons.Filled.AutoFixHigh,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Velden invullen", style = MaterialTheme.typography.labelMedium)
              }

              OutlinedButton(
                onClick = onLookupOnline,
                enabled = decoded.isComplete17 && !isLookingUpOnline,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp)
                  .testTag("online_vin_button_$rowIndex"),
              ) {
                if (isLookingUpOnline) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Filled.CloudSync,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isLookingUpOnline) "Zoeken…" else "Online aanvullen",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }
      }

      if (onlineNotice != null) {
        Text(
          text = onlineNotice,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
