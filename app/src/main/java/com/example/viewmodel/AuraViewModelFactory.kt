package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.*

class AuraViewModelFactory(
    private val application: Application
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuraPlayerViewModel::class.java)) {
            val appContainer = (application as com.example.AuraApplication).appContainer
            @Suppress("UNCHECKED_CAST")
            return AuraPlayerViewModel(
                application,
                appContainer.libraryRepository,
                appContainer.playlistRepository,
                appContainer.equalizerRepository,
                appContainer.playbackEngine
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
