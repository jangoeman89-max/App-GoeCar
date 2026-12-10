package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.json.ParsedImportBundle
import com.example.data.local.StoringLogDatabase
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import com.example.data.repository.FaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FaultFilterState(
  val searchQuery: String = "",
  val statusFilter: FaultStatus? = null,
  val systemFilter: String? = null,
  val vehicleFilter: String? = null,
) {
  val hasActiveFilters: Boolean
    get() = searchQuery.isNotBlank() ||
      statusFilter != null ||
      systemFilter != null ||
      vehicleFilter != null
}

data class FaultListUiState(
  val allFaults: List<FaultRecord> = emptyList(),
  val filteredFaults: List<FaultRecord> = emptyList(),
  val filter: FaultFilterState = FaultFilterState(),
  val openCount: Int = 0,
  val investigatingCount: Int = 0,
  val resolvedCount: Int = 0,
  val isLoaded: Boolean = false,
)

class FaultLogViewModel(
  private val repository: FaultRepository,
  appContext: Context,
) : ViewModel() {

  private val filterState = MutableStateFlow(FaultFilterState())

  init {
    viewModelScope.launch(Dispatchers.IO) {
      repository.ensureInitialSeedIfNeeded(appContext)
    }
  }

  val uiState: StateFlow<FaultListUiState> = combine(
    repository.allFaults,
    filterState,
  ) { all, filter ->
    val filtered = all.filter { record ->
      val matchesStatus = filter.statusFilter == null || record.status == filter.statusFilter
      val matchesSystem = filter.systemFilter == null ||
        record.systemCategory.equals(filter.systemFilter, ignoreCase = true)
      val matchesVehicle = filter.vehicleFilter == null ||
        record.matchesVehicleKeyword(filter.vehicleFilter)
      val matchesQuery = record.matchesQuery(filter.searchQuery)
      matchesStatus && matchesSystem && matchesVehicle && matchesQuery
    }

    FaultListUiState(
      allFaults = all,
      filteredFaults = filtered,
      filter = filter,
      openCount = all.count { it.status == FaultStatus.OPEN },
      investigatingCount = all.count { it.status == FaultStatus.IN_ONDERZOEK },
      resolvedCount = all.count { it.status == FaultStatus.OPGELOST },
      isLoaded = true,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = FaultListUiState(),
  )

  fun observeFault(id: String): Flow<FaultRecord?> = repository.observeFault(id)

  fun updateSearchQuery(query: String) {
    filterState.value = filterState.value.copy(searchQuery = query)
  }

  fun toggleStatusFilter(status: FaultStatus?) {
    val current = filterState.value.statusFilter
    filterState.value = filterState.value.copy(
      statusFilter = if (current == status) null else status
    )
  }

  fun toggleSystemFilter(system: String?) {
    val current = filterState.value.systemFilter
    filterState.value = filterState.value.copy(
      systemFilter = if (current == system) null else system
    )
  }

  fun toggleVehicleFilter(vehicleKeyword: String?) {
    val current = filterState.value.vehicleFilter
    filterState.value = filterState.value.copy(
      vehicleFilter = if (current == vehicleKeyword) null else vehicleKeyword
    )
  }

  fun clearAllFilters() {
    filterState.value = FaultFilterState()
  }

  fun saveFault(record: FaultRecord, onSaved: () -> Unit = {}) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.saveFault(record)
      withContext(Dispatchers.Main) {
        onSaved()
      }
    }
  }

  fun updateStatus(id: String, status: FaultStatus) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.updateStatus(id, status)
    }
  }

  fun deleteFault(id: String, onDeleted: () -> Unit = {}) {
    viewModelScope.launch(Dispatchers.IO) {
      repository.deleteFault(id)
      withContext(Dispatchers.Main) {
        onDeleted()
      }
    }
  }

  suspend fun exportJsonToUri(
    context: Context,
    uri: Uri,
    omitSensitiveVehicleIdentifiers: Boolean = false,
  ): Result<Int> = withContext(Dispatchers.IO) {
    try {
      val jsonText = repository.exportAllToJson(omitSensitiveVehicleIdentifiers)
      val count = uiState.value.allFaults.size
      val output = context.contentResolver.openOutputStream(uri)
        ?: return@withContext Result.failure(IllegalStateException("Kan gekozen bestand niet openen voor schrijven."))
      output.use { stream ->
        stream.write(jsonText.toByteArray(Charsets.UTF_8))
        stream.flush()
      }
      Result.success(count)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun readImportBundleFromUri(context: Context, uri: Uri): Result<ParsedImportBundle> = withContext(Dispatchers.IO) {
    try {
      val input = context.contentResolver.openInputStream(uri)
        ?: return@withContext Result.failure(IllegalStateException("Kan gekozen JSON-bestand niet lezen."))
      val rawText = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
      repository.parseImportJson(rawText)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun applyImportBundle(bundle: ParsedImportBundle, replaceExisting: Boolean): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        repository.applyImport(bundle.records, replaceExisting)
        Result.success(bundle.records.size)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  fun getSchemaPreviewJson(omitSensitiveVehicleIdentifiers: Boolean = false): String =
    repository.getSchemaPreviewJson(omitSensitiveVehicleIdentifiers)

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val db = StoringLogDatabase.getInstance(context)
      val repository = FaultRepository(db.faultDao())
      return FaultLogViewModel(repository, context.applicationContext) as T
    }
  }
}
