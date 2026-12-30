package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SaveDao {
    @Query("SELECT * FROM save_state WHERE id = 1")
    fun observeSaveState(): Flow<SaveStateEntity?>

    @Query("SELECT * FROM save_state WHERE id = 1")
    suspend fun getSaveState(): SaveStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSaveState(entity: SaveStateEntity)

    @Query("DELETE FROM save_state WHERE id = 1")
    suspend fun clearSaveState()

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettings(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: SettingsEntity)
}
