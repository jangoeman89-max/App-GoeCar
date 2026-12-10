package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.FaultStatus

@Entity(tableName = "fault_entries")
data class FaultEntryEntity(
  @PrimaryKey val id: String,
  val vehicleMake: String,
  val vehicleModel: String,
  val vehicleYearOrVariant: String,
  val licensePlate: String,
  val vin: String = "",
  val customerReference: String = "",
  val systemCategory: String,
  val affectedPart: String,
  val symptoms: String,
  val suspectedCause: String,
  val finalSolution: String,
  val status: FaultStatus,
  val faultDateIso: String,
  val createdAtIso: String,
  val updatedAtIso: String,
)
