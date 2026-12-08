package com.barrioahorro.app.ui.screens.client.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.barrioahorro.app.data.raffles.RaffleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PointsDetailState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val balance: Int = 0,
    val lifetimePoints: Int = 0,
    val unlockThreshold: Int = 100,
    val unlocked: Boolean = false,
) {
    val pointsToUnlock: Int get() = (unlockThreshold - lifetimePoints).coerceAtLeast(0)

    val unlockProgress: Float
        get() = if (unlockThreshold <= 0) 1f else (lifetimePoints.toFloat() / unlockThreshold).coerceIn(0f, 1f)
}

@HiltViewModel
class PointsDetailViewModel @Inject constructor(
    private val repository: RaffleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PointsDetailState())
    val state: StateFlow<PointsDetailState> = _state.asStateFlow()

    fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            repository.getRaffles()
                .onSuccess { dto ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = null,
                            balance = dto.balance,
                            lifetimePoints = dto.lifetimePoints,
                            unlockThreshold = dto.unlockThreshold,
                            unlocked = dto.unlocked,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(isLoading = false, error = e.message ?: "No pudimos cargar tus puntos.")
                    }
                }
        }
    }
}