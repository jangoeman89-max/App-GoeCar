package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.FaultStatus

class FaultStatusConverter {
  @TypeConverter
  fun fromStatus(status: FaultStatus): String = status.jsonKey

  @TypeConverter
  fun toStatus(value: String): FaultStatus = FaultStatus.fromString(value)
}
