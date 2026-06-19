package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_eq_presets")
data class CustomEqPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val band0: Float,
    val band1: Float,
    val band2: Float,
    val band3: Float,
    val band4: Float,
    val band5: Float,
    val band6: Float,
    val band7: Float,
    val band8: Float,
    val band9: Float
)

@Dao
interface CustomEqPresetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomEqPreset): Long

    @Query("SELECT * FROM custom_eq_presets ORDER BY name ASC")
    fun getAllPresets(): Flow<List<CustomEqPreset>>

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}
