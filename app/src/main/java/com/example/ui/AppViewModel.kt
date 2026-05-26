package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ProgressRepository
import com.example.data.UserProgress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(private val repository: ProgressRepository) : ViewModel() {

    val uiState: StateFlow<UserProgress?> = repository.userProgress
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    init {
        viewModelScope.launch {
            repository.initializeProgress()
        }
    }

    fun addCoins(amount: Int) {
        val current = uiState.value ?: return
        viewModelScope.launch {
            repository.updateProgress(current.copy(coins = current.coins + amount))
        }
    }

    fun levelUpMemory() {
        val current = uiState.value ?: return
        viewModelScope.launch {
            repository.updateProgress(current.copy(memoryLevel = current.memoryLevel + 1, coins = current.coins + 10))
        }
    }

    fun levelUpColoring() {
        val current = uiState.value ?: return
        viewModelScope.launch {
            repository.updateProgress(current.copy(coloringLevel = current.coloringLevel + 1, coins = current.coins + 10))
        }
    }

    fun levelUpPuzzle() {
        val current = uiState.value ?: return
        viewModelScope.launch {
            repository.updateProgress(current.copy(puzzleLevel = current.puzzleLevel + 1, coins = current.coins + 10))
        }
    }

    fun levelUpBubble() {
        val current = uiState.value ?: return
        viewModelScope.launch {
            repository.updateProgress(current.copy(bubbleLevel = current.bubbleLevel + 1, coins = current.coins + 10))
        }
    }
}
