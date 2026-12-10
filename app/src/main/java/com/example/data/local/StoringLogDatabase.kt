package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [FaultEntryEntity::class, FaultVehicleEntity::class, DtcCodeEntity::class],
  version = 3,
  exportSchema = false,
)
@TypeConverters(FaultStatusConverter::class)
abstract class StoringLogDatabase : RoomDatabase() {
  abstract fun faultDao(): FaultDao

  companion object {
    @Volatile
    private var INSTANCE: StoringLogDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `fault_vehicles` (
            `id` TEXT NOT NULL,
            `faultId` TEXT NOT NULL,
            `make` TEXT NOT NULL,
            `model` TEXT NOT NULL,
            `yearOrVariant` TEXT NOT NULL,
            `licensePlate` TEXT NOT NULL,
            `sortOrder` INTEGER NOT NULL,
            PRIMARY KEY(`id`),
            FOREIGN KEY(`faultId`) REFERENCES `fault_entries`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fault_vehicles_faultId` ON `fault_vehicles` (`faultId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fault_vehicles_model` ON `fault_vehicles` (`model`)")
        db.execSQL(
          """
          INSERT INTO `fault_vehicles` (`id`, `faultId`, `make`, `model`, `yearOrVariant`, `licensePlate`, `sortOrder`)
          SELECT `id` || '-v0', `id`, `vehicleMake`, `vehicleModel`, `vehicleYearOrVariant`, `licensePlate`, 0
          FROM `fault_entries`
          WHERE `vehicleMake` != '' OR `vehicleModel` != ''
          """.trimIndent()
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `fault_entries` ADD COLUMN `vin` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `fault_entries` ADD COLUMN `customerReference` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `fault_vehicles` ADD COLUMN `vin` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `fault_vehicles` ADD COLUMN `customerReference` TEXT NOT NULL DEFAULT ''")
      }
    }

    fun getInstance(context: Context): StoringLogDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          StoringLogDatabase::class.java,
          "storinglog.db",
        )
          .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
          .build()
          .also { INSTANCE = it }
      }
    }

    fun createInMemory(context: Context): StoringLogDatabase {
      return Room.inMemoryDatabaseBuilder(
        context.applicationContext,
        StoringLogDatabase::class.java,
      ).allowMainThreadQueries().build()
    }
  }
}
