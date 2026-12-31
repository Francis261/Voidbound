package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SaveStateEntity::class, SettingsEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class VoidboundDatabase : RoomDatabase() {
    abstract fun saveDao(): SaveDao

    companion object {
        @Volatile
        private var instance: VoidboundDatabase? = null

        fun getInstance(context: Context): VoidboundDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoidboundDatabase::class.java,
                    "voidbound_save.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
        }
    }
}
