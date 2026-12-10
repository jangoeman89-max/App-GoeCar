package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.sp
import com.example.data.json.FaultLogExportDocument
import com.example.data.json.ParsedImportBundle
import com.example.data.model.DateTimeUtils
import com.example.ui.FaultLogViewModel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DiagnosticGold
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WorkshopSlateDark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JsonBackupScreen(
  totalEntriesCount: Int,
  viewModel: FaultLogViewModel,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }
  val clipboardManager = LocalClipboardManager.current

  var omitSensitiveVehicleIdentifiers by remember { mutableStateOf(false) }
  var pendingImportBundle by remember { mutableStateOf<ParsedImportBundle?>(null) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var isErrorStatus by remember { mutableStateOf(false) }

  val schemaPreview = remember(omitSensitiveVehicleIdentifiers) {
    viewModel.getSchemaPreviewJson(omitSensitiveVehicleIdentifiers)
  }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = viewModel.exportJsonToUri(
          context = context,
          uri = uri,
          omitSensitiveVehicleIdentifiers = omitSensitiveVehicleIdentifiers,
        )
        result.fold(
          onSuccess = { count ->
            isErrorStatus = false
            statusMessage = if (omitSensitiveVehicleIdentifiers) {
              "$count storingen geëxporteerd naar kennisbank-JSON (zonder kenteken, VIN en klantreferentie)."
            } else {
              "$count storingen succesvol geëxporteerd naar JSON-back-up."
            }
            snackbarHostState.showSnackbar("JSON-export voltooid ($count storingen)")
          },
          onFailure = { error ->
            isErrorStatus = true
            statusMessage = error.localizedMessage ?: "Exporteren mislukt."
          },
        )
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val result = viewModel.readImportBundleFromUri(context, uri)
        result.fold(
          onSuccess = { bundle ->
            isErrorStatus = false
            pendingImportBundle = bundle
          },
          onFailure = { error ->
            isErrorStatus = true
            statusMessage = error.localizedMessage ?: "JSON-bestand kon niet worden ingelezen."
          },
        )
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.primary,
          titleContentColor = MaterialTheme.colorScheme.onPrimary,
          navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Terug",
            )
          }
        },
        title = {
          Text(
            text = "Back-up & Portaal JSON",
            style = MaterialTheme.typography.titleLarge,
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
          .widthIn(max = 760.dp)
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (statusMessage != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isErrorStatus) {
              MaterialTheme.colorScheme.errorContainer
            } else {
              MaterialTheme.colorScheme.secondaryContainer
            },
            border = BorderStroke(
              1.dp,
              if (isErrorStatus) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
            ),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = statusMessage!!,
              modifier = Modifier.padding(14.dp),
              style = MaterialTheme.typography.bodyMedium,
              color = if (isErrorStatus) {
                MaterialTheme.colorScheme.onErrorContainer
              } else {
                MaterialTheme.colorScheme.onSecondaryContainer
              },
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        // Local Database Overview + Export/Import Actions + Knowledge-Base Privacy Toggle
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SectionHeader(title = "Lokale Room-database & Bestandskiezer", icon = Icons.Filled.Storage)
            Text(
              text = "Alle $totalEntriesCount storingen staan veilig lokaal opgeslagen in SQLite (Room). Exporteer via Android's bestandskiezer naar een gestructureerd JSON-bestand voor back-up of opname in een gedeelde kennisbank / beheerportaal.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Filled.PrivacyTip,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.secondary,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Voertuig-/klantspecifieke gegevens weglaten",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  Text(
                    text = "Laat kenteken, klantreferentie en VIN weg bij export (geschikt voor gedeelde kennisbank).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                  checked = omitSensitiveVehicleIdentifiers,
                  onCheckedChange = { omitSensitiveVehicleIdentifiers = it },
                  modifier = Modifier.testTag("anonymize_export_switch"),
                )
              }
            }

            Button(
              onClick = {
                val prefix = if (omitSensitiveVehicleIdentifiers) "storinglog_kennisbank" else "storinglog_backup"
                val suggestedName = "${prefix}_${DateTimeUtils.fileTimestamp()}.json"
                exportLauncher.launch(suggestedName)
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = DiagnosticGold,
                contentColor = WorkshopSlateDark,
              ),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("export_json_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.FileUpload, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (omitSensitiveVehicleIdentifiers) {
                  "Kennisbank-JSON exporteren ($totalEntriesCount)"
                } else {
                  "Volledige back-up exporteren ($totalEntriesCount)"
                },
                fontWeight = FontWeight.Bold,
              )
            }

            OutlinedButton(
              onClick = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
              },
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("import_json_button"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.FileDownload, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Importeren uit JSON",
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // Schema Spec Preview Card
        ElevatedCard(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SectionHeader(
                title = "JSON-schema (v${FaultLogExportDocument.CURRENT_SCHEMA_VERSION})",
                icon = Icons.Filled.Code,
              )
              OutlinedButton(
                onClick = {
                  clipboardManager.setText(AnnotatedString(schemaPreview))
                  scope.launch {
                    snackbarHostState.showSnackbar("Voorbeeldschema gekopieerd")
                  }
                },
                modifier = Modifier.heightIn(min = 40.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.ContentCopy,
                  contentDescription = "Kopieer JSON-voorbeeld",
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kopieer")
              }
            }

            Text(
              text = "Formaat: ${FaultLogExportDocument.FORMAT_IDENTIFIER} · Inclusief VIN en klantreferentie (of leeg bij kennisbank-export).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.background,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = schemaPreview,
                modifier = Modifier
                  .horizontalScroll(rememberScrollState())
                  .padding(12.dp),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }

  pendingImportBundle?.let { bundle ->
    AlertDialog(
      onDismissRequest = { pendingImportBundle = null },
      title = { Text("JSON-import bevestigen") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${bundle.records.size} storingen gevonden (schema v${bundle.schemaVersion}, ${bundle.format}).",
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Kies hoe je deze gegevens wilt inlezen:\n• Samenvoegen: nieuwe toevoegen en bestaande ID's bijwerken.\n• Alles vervangen: huidige lokale lijst volledig vervangen.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = {
              val target = bundle
              pendingImportBundle = null
              scope.launch {
                val res = viewModel.applyImportBundle(target, replaceExisting = true)
                res.fold(
                  onSuccess = { count ->
                    isErrorStatus = false
                    statusMessage = "Database vervangen door $count geïmporteerde storingen."
                    snackbarHostState.showSnackbar("$count storingen geïmporteerd (vervangen)")
                  },
                  onFailure = { err ->
                    isErrorStatus = true
                    statusMessage = err.localizedMessage ?: "Importeren mislukt."
                  },
                )
              }
            },
          ) {
            Text("Alles vervangen", color = MaterialTheme.colorScheme.error)
          }
          Button(
            onClick = {
              val target = bundle
              pendingImportBundle = null
              scope.launch {
                val res = viewModel.applyImportBundle(target, replaceExisting = false)
                res.fold(
                  onSuccess = { count ->
                    isErrorStatus = false
                    statusMessage = "$count storingen samengevoegd met het lokale logboek."
                    snackbarHostState.showSnackbar("$count storingen samengevoegd")
                  },
                  onFailure = { err ->
                    isErrorStatus = true
                    statusMessage = err.localizedMessage ?: "Importeren mislukt."
                  },
                )
              }
            },
          ) {
            Text("Samenvoegen")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingImportBundle = null }) {
          Text("Annuleren")
        }
      },
    )
  }
}
