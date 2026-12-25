package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.audio.SoundManager
import com.example.data.GameRepository

class AppViewModelFactory(
    private val repository: GameRepository,
    private val soundManager: SoundManager,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MapViewModel::class.java) ->
                MapViewModel(repository, soundManager) as T
            modelClass.isAssignableFrom(GameViewModel::class.java) ->
                GameViewModel(repository, soundManager) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
