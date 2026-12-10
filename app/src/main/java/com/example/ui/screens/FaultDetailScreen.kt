package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DateTimeUtils
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.ui.components.DtcCodeBadge
import com.example.ui.components.LicensePlateTag
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.SystemTag
import com.example.ui.components.colors
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FaultDetailScreen(
  record: FaultRecord?,
  onBack: () -> Unit,
  onEdit: (String) -> Unit,
  onChangeStatus: (FaultStatus) -> Unit,
  onDelete: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val clipboardManager = LocalClipboardManager.current
  val context = LocalContext.current
  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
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
              contentDescription = "Terug naar overzicht",
            )
          }
        },
        title = {
          Text(
            text = record?.vehicleTitle ?: "Storingsdetails",
            style = MaterialTheme.typography.titleLarge,
          )
        },
        actions = {
          if (record != null) {
            IconButton(
              onClick = { onEdit(record.id) },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("edit_fault_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Storing bewerken",
              )
            }
            IconButton(
              onClick = { showDeleteDialog = true },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("delete_fault_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Storing verwijderen",
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    if (record == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "Storing niet gevonden.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      return@Scaffold
    }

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
          .navigationBarsPadding()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Vehicle & Quick Status Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                SectionHeader(
                  title = if (record.vehicles.size > 1) {
                    "Gekoppelde modellen (${record.vehicles.size})"
                  } else {
                    "Voertuig"
                  },
                  icon = Icons.Filled.DirectionsCar,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = record.vehicleTitle,
                  style = MaterialTheme.typography.headlineSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (record.vehicles.size == 1 && record.vehicleYearOrVariant.isNotBlank()) {
                  Text(
                    text = record.vehicleYearOrVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (record.vehicles.size == 1 && record.vin.isNotBlank()) {
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = "VIN: ${record.vin}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (record.vehicles.size == 1 && record.customerReference.isNotBlank()) {
                  Text(
                    text = "Klantreferentie: ${record.customerReference}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              StatusBadge(status = record.status)
            }

            if (record.vehicles.size > 1) {
              Spacer(modifier = Modifier.height(12.dp))
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                record.vehicles.forEach { vehicle ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = vehicle.shortLabel,
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (vehicle.yearOrVariant.isNotBlank()) {
                          Text(
                            text = vehicle.yearOrVariant,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (vehicle.vin.isNotBlank()) {
                          Text(
                            text = "VIN: ${vehicle.vin}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (vehicle.customerReference.isNotBlank()) {
                          Text(
                            text = "Klantref.: ${vehicle.customerReference}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                      if (vehicle.licensePlate.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        LicensePlateTag(plate = vehicle.licensePlate)
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (record.vehicles.size <= 1 && record.licensePlate.isNotBlank()) {
                LicensePlateTag(plate = record.licensePlate)
              }
              if (record.systemCategory.isNotBlank()) {
                SystemTag(system = record.systemCategory)
              }
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "Datum: ${DateTimeUtils.formatDisplayDate(record.faultDateIso)}",
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
              text = "Snelle statuswissel",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultStatus.entries.forEach { status ->
                val selected = record.status == status
                val colors = status.colors()
                FilterChip(
                  selected = selected,
                  onClick = { onChangeStatus(status) },
                  label = {
                    Text(
                      text = status.labelNl,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                  },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colors.container,
                    selectedLabelColor = colors.content,
                  ),
                  modifier = Modifier.heightIn(min = 44.dp),
                )
              }
            }
          }
        }

        // System & Part Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SectionHeader(title = "Systeem & Betrokken onderdeel", icon = Icons.Filled.Build)
            DetailFieldBlock(
              label = "Systeem",
              value = record.systemCategory.ifBlank { "Niet opgegeven" },
              muted = record.systemCategory.isBlank(),
            )
            DetailFieldBlock(
              label = "Betrokken onderdeel",
              value = record.affectedPart.ifBlank { "Niet opgegeven" },
              muted = record.affectedPart.isBlank(),
            )
          }
        }

        // DTC Codes Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SectionHeader(title = "DTC-foutcodes (${record.dtcCodes.size})", icon = Icons.Filled.Code)
            if (record.dtcCodes.isEmpty()) {
              Text(
                text = "Geen DTC-codes geregistreerd.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              record.dtcCodes.forEachIndexed { index, dtc ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.background,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    if (dtc.code.isNotBlank()) {
                      DtcCodeBadge(code = dtc.code)
                    }
                    Text(
                      text = dtc.description.ifBlank { "Geen omschrijving ingevuld" },
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (dtc.description.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      } else {
                        MaterialTheme.colorScheme.onSurface
                      },
                    )
                  }
                }
                if (index < record.dtcCodes.lastIndex) {
                  Spacer(modifier = Modifier.height(2.dp))
                }
              }
            }
          }
        }

        // Diagnosis & Solution Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "Diagnose & Oplossing", icon = Icons.Filled.MedicalServices)
            DetailFieldBlock(
              label = "Symptomen",
              value = record.symptoms.ifBlank { "Niet ingevuld" },
              muted = record.symptoms.isBlank(),
            )
            DetailFieldBlock(
              label = "Vermoedelijke oorzaak",
              value = record.suspectedCause.ifBlank { "Nog te onderzoeken" },
              muted = record.suspectedCause.isBlank(),
            )
            DetailFieldBlock(
              label = "Definitieve oplossing / uitgevoerde werkzaamheden",
              value = record.finalSolution.ifBlank { "Nog in te vullen" },
              muted = record.finalSolution.isBlank(),
            )
          }
        }

        // Copyable Summary Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Kopieerbare samenvatting",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = record.toCopyableSummary(),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  clipboardManager.setText(AnnotatedString(record.toCopyableSummary()))
                  scope.launch {
                    snackbarHostState.showSnackbar("Samenvatting gekopieerd naar klembord")
                  }
                },
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("copy_summary_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kopieer samenvatting")
              }
              OutlinedButton(
                onClick = {
                  val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Storing ${record.vehicleTitle}")
                    putExtra(Intent.EXTRA_TEXT, record.toCopyableSummary())
                  }
                  context.startActivity(Intent.createChooser(sendIntent, "Storing delen"))
                },
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = "Delen",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        // Portal Metadata Footer
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = "Beheerportaal record-ID",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = record.id,
              fontFamily = JetBrainsMonoFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Aangemaakt: ${DateTimeUtils.formatDisplayDateTime(record.createdAtIso)} · Bijgewerkt: ${DateTimeUtils.formatDisplayDateTime(record.updatedAtIso)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Bottom Edit Button
        Button(
          onClick = { onEdit(record.id) },
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Storing bewerken")
        }
      }
    }
  }

  if (showDeleteDialog && record != null) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Storing verwijderen?") },
      text = {
        Text("Weet je zeker dat je deze storing voor ${record.vehicleTitle} wilt verwijderen? Dit kan niet ongedaan worden gemaakt.")
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text("Verwijderen")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text("Annuleren")
        }
      },
    )
  }
}

@Composable
private fun DetailFieldBlock(
  label: String,
  value: String,
  muted: Boolean,
) {
  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyLarge,
      color = if (muted) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      } else {
        MaterialTheme.colorScheme.onSurface
      },
    )
  }
}
