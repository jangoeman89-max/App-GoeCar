package com.example.data.repository

import android.content.Context
import com.example.data.json.FaultJsonSerializer
import com.example.data.json.ParsedImportBundle
import com.example.data.local.FaultDao
import com.example.data.local.SeedData
import com.example.data.local.toEntities
import com.example.data.model.DateTimeUtils
import com.example.data.model.FaultRecord
import com.example.data.model.FaultStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FaultRepository(
  private val faultDao: FaultDao,
  private val jsonSerializer: FaultJsonSerializer = FaultJsonSerializer(),
) {
  val allFaults: Flow<List<FaultRecord>> = faultDao.observeAllFaultsWithDtcs()
    .map { list -> list.map { it.toDomain() } }

  fun observeFault(id: String): Flow<FaultRecord?> = faultDao.observeFaultById(id)
    .map { it?.toDomain() }

  suspend fun ensureInitialSeedIfNeeded(context: Context) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return

    if (faultDao.getFaultCount() == 0) {
      val bundles = SeedData.starterRecords().map { it.toEntities() }
      faultDao.mergeFaultBundles(bundles)
    }
    prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
  }

  suspend fun saveFault(record: FaultRecord) {
    faultDao.upsertFaultBundle(record.toEntities())
  }

  suspend fun updateStatus(id: String, newStatus: FaultStatus) {
    faultDao.updateStatus(
      id = id,
      status = newStatus,
      updatedAtIso = DateTimeUtils.nowIsoUtc(),
    )
  }

  suspend fun deleteFault(id: String) {
    faultDao.deleteFaultById(id)
  }

  suspend fun exportAllToJson(omitSensitiveVehicleIdentifiers: Boolean = false): String {
    val records = faultDao.getAllFaultsWithDtcsOnce().map { it.toDomain() }
    return jsonSerializer.serialize(
      records = records,
      omitSensitiveVehicleIdentifiers = omitSensitiveVehicleIdentifiers,
    )
  }

  fun parseImportJson(rawJson: String): Result<ParsedImportBundle> {
    return jsonSerializer.parseAndValidate(rawJson)
  }

  suspend fun applyImport(records: List<FaultRecord>, replaceExisting: Boolean) {
    val bundles = records.map { it.toEntities() }
    if (replaceExisting) {
      faultDao.replaceAllFaultBundles(bundles)
    } else {
      faultDao.mergeFaultBundles(bundles)
    }
  }

  fun getSchemaPreviewJson(omitSensitiveVehicleIdentifiers: Boolean = false): String =
    jsonSerializer.sampleSchemaPreview(omitSensitiveVehicleIdentifiers)

  companion object {
    private const val PREFS_NAME = "storinglog_prefs"
    private const val KEY_INITIAL_SEED_DONE = "initial_seed_v1_done"
  }
}
