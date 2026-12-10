package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateTimeUtils
import com.example.data.model.FaultPresets
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.ui.FaultListUiState
import com.example.ui.components.DtcCodeBadge
import com.example.ui.components.LicensePlateTag
import com.example.ui.components.StatusBadge
import com.example.ui.components.SystemTag
import com.example.ui.components.colors
import com.example.ui.theme.DiagnosticGold
import com.example.ui.theme.WorkshopSlateDark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FaultListScreen(
  uiState: FaultListUiState,
  onSearchQueryChange: (String) -> Unit,
  onToggleStatusFilter: (FaultStatus?) -> Unit,
  onToggleSystemFilter: (String?) -> Unit,
  onToggleVehicleFilter: (String?) -> Unit,
  onClearAllFilters: () -> Unit,
  onOpenDetail: (String) -> Unit,
  onCreateNew: () -> Unit,
  onOpenBackupPortal: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = MaterialTheme.colorScheme.onPrimary,
          actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        title = {
          Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "StoringLog",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = DiagnosticGold,
              ) {
                Text(
                  text = "RENAULT+",
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  style = MaterialTheme.typography.labelSmall,
                  color = WorkshopSlateDark,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            Text(
              text = "${uiState.allFaults.size} storingen · ${uiState.openCount} open",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
            )
          }
        },
        actions = {
          IconButton(
            onClick = onOpenBackupPortal,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("backup_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.CloudDownload,
              contentDescription = "JSON Back-up en Portaal Export/Import",
            )
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = onCreateNew,
        containerColor = DiagnosticGold,
        contentColor = WorkshopSlateDark,
        modifier = Modifier.testTag("new_fault_fab"),
        icon = {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
          )
        },
        text = {
          Text(
            text = "Nieuwe storing",
            fontWeight = FontWeight.Bold,
          )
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
          .widthIn(max = 760.dp),
      ) {
        // Search + Quick Filters Header
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          shadowElevation = 2.dp,
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
          ) {
            OutlinedTextField(
              value = uiState.filter.searchQuery,
              onValueChange = onSearchQueryChange,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input"),
              placeholder = {
                Text("Zoek op DTC, VIN, model, onderdeel, symptoom…")
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                )
              },
              trailingIcon = {
                if (uiState.filter.searchQuery.isNotEmpty()) {
                  IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Clear,
                      contentDescription = "Zoekopdracht wissen",
                    )
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.background,
                unfocusedContainerColor = MaterialTheme.colorScheme.background,
              ),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Status summary & filter chips
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusFilterChip(
                label = "Alle (${uiState.allFaults.size})",
                selected = uiState.filter.statusFilter == null,
                onClick = { onToggleStatusFilter(null) },
                testTag = "filter_status_all",
              )
              StatusFilterChip(
                label = "Open (${uiState.openCount})",
                selected = uiState.filter.statusFilter == FaultStatus.OPEN,
                onClick = { onToggleStatusFilter(FaultStatus.OPEN) },
                testTag = "filter_status_open",
              )
              StatusFilterChip(
                label = "In onderzoek (${uiState.investigatingCount})",
                selected = uiState.filter.statusFilter == FaultStatus.IN_ONDERZOEK,
                onClick = { onToggleStatusFilter(FaultStatus.IN_ONDERZOEK) },
                testTag = "filter_status_investigating",
              )
              StatusFilterChip(
                label = "Opgelost (${uiState.resolvedCount})",
                selected = uiState.filter.statusFilter == FaultStatus.OPGELOST,
                onClick = { onToggleStatusFilter(FaultStatus.OPGELOST) },
                testTag = "filter_status_resolved",
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Vehicle & System quick chips row
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FaultPresets.filterVehicleShortcuts.forEach { vehicleKey ->
                FilterChip(
                  selected = uiState.filter.vehicleFilter == vehicleKey,
                  onClick = { onToggleVehicleFilter(vehicleKey) },
                  label = { Text(vehicleKey) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.DirectionsCar,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  modifier = Modifier.heightIn(min = 40.dp),
                )
              }
              FaultPresets.systems.forEach { system ->
                FilterChip(
                  selected = uiState.filter.systemFilter == system,
                  onClick = { onToggleSystemFilter(system) },
                  label = { Text(system) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Filled.Build,
                      contentDescription = null,
                      modifier = Modifier.size(15.dp),
                    )
                  },
                  modifier = Modifier.heightIn(min = 40.dp),
                )
              }
            }

            AnimatedVisibility(visible = uiState.filter.hasActiveFilters) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${uiState.filteredFaults.size} van ${uiState.allFaults.size} getoond",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = onClearAllFilters,
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 40.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.FilterListOff,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Filters wissen")
                }
              }
            }
          }
        }

        // Faults List or Empty State
        if (uiState.isLoaded && uiState.filteredFaults.isEmpty()) {
          EmptyFaultsView(
            hasActiveFilters = uiState.filter.hasActiveFilters,
            onClearFilters = onClearAllFilters,
            onCreateNew = onCreateNew,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
              start = 16.dp,
              end = 16.dp,
              top = 14.dp,
              bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(
              items = uiState.filteredFaults,
              key = { it.id },
            ) { record ->
              FaultLogCard(
                record = record,
                onClick = { onOpenDetail(record.id) },
                onCopySummary = {
                  clipboardManager.setText(AnnotatedString(record.toCopyableSummary()))
                  scope.launch {
                    snackbarHostState.showSnackbar("Samenvatting gekopieerd naar klembord")
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatusFilterChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      )
    },
    colors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = MaterialTheme.colorScheme.primary,
      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    ),
    modifier = Modifier
      .heightIn(min = 40.dp)
      .testTag(testTag),
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaultLogCard(
  record: FaultRecord,
  onClick: () -> Unit,
  onCopySummary: () -> Unit,
) {
  val statusColors = record.status.colors()

  ElevatedCard(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag("fault_card_${record.id}"),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.elevatedCardColors(
      containerColor = MaterialTheme.colorScheme.surface,
    ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      // Left status accent stripe
      Box(
        modifier = Modifier
          .width(6.dp)
          .heightIn(min = 140.dp)
          .background(statusColors.accent),
      )

      Column(
        modifier = Modifier
          .weight(1f)
          .padding(14.dp),
      ) {
        // Top row: Vehicle title + Status badge
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = record.vehicleTitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val subtitleText = if (record.vehicles.size > 1) {
              "${record.vehicles.size} modellen gekoppeld"
            } else {
              record.vehicleYearOrVariant
            }
            if (subtitleText.isNotBlank()) {
              Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          StatusBadge(status = record.status)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tags Row: Linked models (if >1) + Plates + System + DTC codes
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (record.vehicles.size > 1) {
            record.vehicles.forEach { vehicle ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = vehicle.shortLabel,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
          record.vehicles
            .map { it.licensePlate.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { plate ->
              LicensePlateTag(plate = plate)
            }
          record.vehicles
            .map { it.vin.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { vinValue ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "VIN ${vinValue.takeLast(6)}",
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          if (record.systemCategory.isNotBlank()) {
            SystemTag(system = record.systemCategory)
          }
          record.dtcCodes.forEach { dtc ->
            if (dtc.code.isNotBlank()) {
              DtcCodeBadge(code = dtc.code)
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Key diagnostic lines
        if (record.affectedPart.isNotBlank()) {
          DiagnosticInfoLine(
            label = "Onderdeel",
            value = record.affectedPart,
          )
        }
        if (record.symptoms.isNotBlank()) {
          DiagnosticInfoLine(
            label = "Symptoom",
            value = record.symptoms,
          )
        }
        if (record.suspectedCause.isNotBlank()) {
          DiagnosticInfoLine(
            label = "Oorzaak",
            value = record.suspectedCause,
          )
        }
        DiagnosticInfoLine(
          label = "Oplossing",
          value = record.finalSolution.ifBlank { "Nog in te vullen" },
          muted = record.finalSolution.isBlank(),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom metadata & copy action
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = DateTimeUtils.formatDisplayDate(record.faultDateIso),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            onClick = onCopySummary,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = Modifier.heightIn(min = 38.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Kopieer samenvatting",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Kopieer",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DiagnosticInfoLine(
  label: String,
  value: String,
  muted: Boolean = false,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = "$label: ",
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = if (muted) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
      } else {
        MaterialTheme.colorScheme.onSurface
      },
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun EmptyFaultsView(
  hasActiveFilters: Boolean,
  onClearFilters: () -> Unit,
  onCreateNew: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(32.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      modifier = Modifier.size(72.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null,
          modifier = Modifier.size(36.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = if (hasActiveFilters) "Geen storingen gevonden" else "Nog geen storingen vastgelegd",
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = if (hasActiveFilters) {
        "Pas de zoekterm (bv. DTC-code of onderdeel) of filters aan om alle meldingen te zien."
      } else {
        "Voeg een eerste voertuigstoring toe met DTC-code, symptomen en oorzaak."
      },
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(20.dp))
    if (hasActiveFilters) {
      OutlinedButton(
        onClick = onClearFilters,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Alle filters wissen")
      }
    } else {
      Button(
        onClick = onCreateNew,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Icon(Icons.Filled.Add, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Eerste storing toevoegen")
      }
    }
  }
}
