package com.example.data

import kotlinx.coroutines.flow.Flow

class EqualizerRepository(private val customEqPresetDao: CustomEqPresetDao) {
    fun getAllPresets(): Flow<List<CustomEqPreset>> = customEqPresetDao.getAllPresets()
    suspend fun insertPreset(preset: CustomEqPreset): Long = customEqPresetDao.insertPreset(preset)
    suspend fun deletePreset(id: Long) = customEqPresetDao.deletePreset(id)
}
