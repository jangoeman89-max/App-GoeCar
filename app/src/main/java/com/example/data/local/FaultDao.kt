package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.FaultStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface FaultDao {
  @Transaction
  @Query("SELECT * FROM fault_entries ORDER BY faultDateIso DESC, updatedAtIso DESC")
  fun observeAllFaultsWithDtcs(): Flow<List<FaultWithDtcs>>

  @Transaction
  @Query("SELECT * FROM fault_entries WHERE id = :id LIMIT 1")
  fun observeFaultById(id: String): Flow<FaultWithDtcs?>

  @Transaction
  @Query("SELECT * FROM fault_entries ORDER BY faultDateIso DESC, updatedAtIso DESC")
  suspend fun getAllFaultsWithDtcsOnce(): List<FaultWithDtcs>

  @Query("SELECT COUNT(*) FROM fault_entries")
  suspend fun getFaultCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFaultEntry(entry: FaultEntryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVehicles(vehicles: List<FaultVehicleEntity>)

  @Query("DELETE FROM fault_vehicles WHERE faultId = :faultId")
  suspend fun deleteVehiclesForFault(faultId: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDtcCodes(codes: List<DtcCodeEntity>)

  @Query("DELETE FROM dtc_codes WHERE faultId = :faultId")
  suspend fun deleteDtcCodesForFault(faultId: String)

  @Query("UPDATE fault_entries SET status = :status, updatedAtIso = :updatedAtIso WHERE id = :id")
  suspend fun updateStatus(id: String, status: FaultStatus, updatedAtIso: String)

  @Query("DELETE FROM fault_entries WHERE id = :id")
  suspend fun deleteFaultById(id: String)

  @Query("DELETE FROM fault_entries")
  suspend fun deleteAllFaults()

  @Transaction
  suspend fun upsertFaultBundle(bundle: FaultEntityBundle) {
    insertFaultEntry(bundle.entry)
    deleteVehiclesForFault(bundle.entry.id)
    if (bundle.vehicles.isNotEmpty()) {
      insertVehicles(bundle.vehicles)
    }
    deleteDtcCodesForFault(bundle.entry.id)
    if (bundle.dtcCodes.isNotEmpty()) {
      insertDtcCodes(bundle.dtcCodes)
    }
  }

  @Transaction
  suspend fun replaceAllFaultBundles(items: List<FaultEntityBundle>) {
    deleteAllFaults()
    items.forEach { bundle ->
      insertFaultEntry(bundle.entry)
      if (bundle.vehicles.isNotEmpty()) {
        insertVehicles(bundle.vehicles)
      }
      if (bundle.dtcCodes.isNotEmpty()) {
        insertDtcCodes(bundle.dtcCodes)
      }
    }
  }

  @Transaction
  suspend fun mergeFaultBundles(items: List<FaultEntityBundle>) {
    items.forEach { bundle ->
      upsertFaultBundle(bundle)
    }
  }
}
