package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "dtc_codes",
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
    Index(value = ["code"]),
  ],
)
data class DtcCodeEntity(
  @PrimaryKey val id: String,
  val faultId: String,
  val code: String,
  val description: String,
  val sortOrder: Int,
)
