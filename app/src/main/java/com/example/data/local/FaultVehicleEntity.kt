package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "fault_vehicles",
  foreignKeys = [
    ForeignKey(
      entity = FaultEntryEntity::class,
      parentColumns = ["id"],
      childColumns = ["faultId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [
    Index(value = ["faultId"]),
    Index(value = ["model"]),
  ],
)
data class FaultVehicleEntity(
  @PrimaryKey val id: String,
  val faultId: String,
  val make: String,
  val model: String,
  val yearOrVariant: String,
  val licensePlate: String,
  val vin: String = "",
  val customerReference: String = "",
  val sortOrder: Int,
)
