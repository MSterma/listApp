package com.example.myapplication

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class CocktailUiState {
    object Loading : CocktailUiState()
    data class Success(val cocktails: List<Cocktail>, val isOffline: Boolean = false) : CocktailUiState()
    data class Error(val message: String) : CocktailUiState()
}

class CocktailViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<CocktailUiState>(CocktailUiState.Loading)
    val uiState: StateFlow<CocktailUiState> = _uiState

    // Stan trzymający sekundy dla wszystkich aktywnych stoperów
    private val _stopwatchStates = MutableStateFlow<Map<String, Int>>(emptyMap())
    val stopwatchStates: StateFlow<Map<String, Int>> = _stopwatchStates.asStateFlow()

    init {
        loadCocktails()
    }

    fun loadCocktails() {
        _uiState.value = CocktailUiState.Loading
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.getCocktails()
                val data = response.data ?: emptyList()
                _uiState.value = CocktailUiState.Success(data, isOffline = false)

            } catch (e: Exception) {
                _uiState.value = CocktailUiState.Success(getFallbackData(), isOffline = true)
            }
        }
    }

    private fun getFallbackData(): List<Cocktail> {
        return listOf(
            Cocktail(
                id = "17222", name = "A1 (Offline)", instructions = "Pour all ingredients into a cocktail shaker, mix and serve over ice into a chilled glass.",
                imageUrl = null, strIngredient1 = "Gin", strIngredient2 = "Grand Marnier", strIngredient3 = "Lemon Juice", strIngredient4 = "Grenadine",
                strIngredient5 = null, strIngredient6 = null, strIngredient7 = null, strIngredient8 = null, strIngredient9 = null, strIngredient10 = null,
                strIngredient11 = null, strIngredient12 = null, strIngredient13 = null, strIngredient14 = null, strIngredient15 = null
            ),
            Cocktail(
                id = "13501", name = "ABC (Offline)", instructions = "Layered in a shot glass.",
                imageUrl = null, strIngredient1 = "Amaretto", strIngredient2 = "Baileys irish cream", strIngredient3 = "Cognac", strIngredient4 = null,
                strIngredient5 = null, strIngredient6 = null, strIngredient7 = null, strIngredient8 = null, strIngredient9 = null, strIngredient10 = null,
                strIngredient11 = null, strIngredient12 = null, strIngredient13 = null, strIngredient14 = null, strIngredient15 = null
            )
        )
    }

    // --- LOGIKA BAZY DANYCH I ZAPISU CZASÓW ---

    fun getSavedTimes(context: Context, cocktailId: String): Flow<List<CocktailTimeEntity>> {
        val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()
        return dao.getTimesForCocktail(cocktailId)
    }

    fun saveCocktailTime(context: Context, cocktail: Cocktail, timeInSeconds: Int) {
        viewModelScope.launch {
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()
            dao.insertTime(
                CocktailTimeEntity(
                    cocktailId = cocktail.id,
                    cocktailName = cocktail.name,
                    timeInSeconds = timeInSeconds
                )
            )
        }
    }

    // --- LOGIKA AKTYWNEGO STOPERA (NIEŚMIERTELNEGO) ---

    fun loadActiveStopwatch(context: Context, cocktailId: String) {
        viewModelScope.launch {
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()
            val active = dao.getActiveStopwatch(cocktailId) ?: return@launch

            if (active.isRunning && active.startTimestamp != null) {
                val elapsedSinceStart = (System.currentTimeMillis() - active.startTimestamp) / 1000
                val totalSeconds = active.lastKnownSeconds + elapsedSinceStart.toInt()
                updateSecondsInMap(cocktailId, totalSeconds)
                startTicking(context, cocktailId)
            } else {
                updateSecondsInMap(cocktailId, active.lastKnownSeconds)
            }
        }
    }

    fun startStopwatch(context: Context, cocktailId: String) {
        viewModelScope.launch {
            val currentSeconds = _stopwatchStates.value[cocktailId] ?: 0
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()

            val newState = ActiveStopwatchEntity(
                cocktailId = cocktailId,
                lastKnownSeconds = currentSeconds,
                startTimestamp = System.currentTimeMillis(),
                isRunning = true
            )
            dao.saveActiveStopwatch(newState)
            startTicking(context, cocktailId)
        }
    }

    fun pauseStopwatch(context: Context, cocktailId: String) {
        viewModelScope.launch {
            val currentSeconds = _stopwatchStates.value[cocktailId] ?: 0
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()

            dao.saveActiveStopwatch(
                ActiveStopwatchEntity(
                    cocktailId = cocktailId,
                    lastKnownSeconds = currentSeconds,
                    startTimestamp = null,
                    isRunning = false
                )
            )
        }
    }

    fun resetStopwatch(context: Context, cocktailId: String) {
        viewModelScope.launch {
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()
            dao.deleteActiveStopwatch(cocktailId)
            updateSecondsInMap(cocktailId, 0)
        }
    }

    private fun startTicking(context: Context, cocktailId: String) {
        viewModelScope.launch {
            val dao = DatabaseProvider.getDatabase(context).cocktailTimeDao()
            while (true) {
                val active = dao.getActiveStopwatch(cocktailId)
                if (active == null || !active.isRunning) break

                val elapsed = (System.currentTimeMillis() - (active.startTimestamp ?: 0)) / 1000
                updateSecondsInMap(cocktailId, active.lastKnownSeconds + elapsed.toInt())
                delay(1000)
            }
        }
    }

    private fun updateSecondsInMap(id: String, secs: Int) {
        _stopwatchStates.value = _stopwatchStates.value.toMutableMap().apply { put(id, secs) }
    }
}