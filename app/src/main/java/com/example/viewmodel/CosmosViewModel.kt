package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CosmosDatabase
import com.example.data.local.FavoriteEntity
import com.example.data.model.ApodModel
import com.example.data.repository.NasaRepository
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "CosmosViewModel"
private const val PRIMARY_TIMEOUT_MS = 12_000L
private const val FALLBACK_TIMEOUT_MS = 15_000L

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class CosmosViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NasaRepository(application.applicationContext)
    private val favoriteDao = CosmosDatabase.getDatabase(application).favoriteDao()

    val favorites: StateFlow<List<FavoriteEntity>> = favoriteDao.getAllFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Instant-load initial state using cached or featured discovery for zero perceived wait time
    private val _apodState = MutableStateFlow<ApodModel?>(repository.getCachedOrFeaturedApod())
    val apodState: StateFlow<ApodModel?> = _apodState.asStateFlow()

    private val _apodLoading = MutableStateFlow(false)
    val apodLoading: StateFlow<Boolean> = _apodLoading.asStateFlow()

    private val _apodError = MutableStateFlow<String?>(null)
    val apodError: StateFlow<String?> = _apodError.asStateFlow()

    private val _fallbackNotice = MutableStateFlow<String?>(null)
    val fallbackNotice: StateFlow<String?> = _fallbackNotice.asStateFlow()

    // AI Cosmos Guide State
    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    init {
        // Fast background fetch for fresh data
        fetchApod(null)
    }

    fun fetchApod(date: String?) {
        viewModelScope.launch {
            if (_apodState.value == null) {
                _apodLoading.value = true
            }
            _apodError.value = null
            _fallbackNotice.value = null
            try {
                val apod = repository.getApod(date)
                _apodState.value = apod
                if (repository.lastWasFallback) {
                    _fallbackNotice.value = "NASA live server is undergoing maintenance (503). Showing featured discovery."
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch APOD", e)
                val fallback = repository.getCachedOrFeaturedApod()
                if (_apodState.value == null) {
                    _apodState.value = fallback
                }
                _fallbackNotice.value = "NASA APOD server is unavailable for this date. Showing featured space wonder."
            } finally {
                _apodLoading.value = false
            }
        }
    }

    fun toggleFavorite(apod: ApodModel) {
        viewModelScope.launch {
            val exists = favoriteDao.isFavorite(apod.date).first()
            if (exists) {
                favoriteDao.deleteFavorite(apod.date)
            } else {
                favoriteDao.insertFavorite(
                    FavoriteEntity(
                        date = apod.date,
                        title = apod.title,
                        explanation = apod.explanation,
                        url = apod.url,
                        mediaType = apod.mediaType
                    )
                )
            }
        }
    }

    fun isFavorite(date: String): Flow<Boolean> {
        return favoriteDao.isFavorite(date)
    }

    // High-speed low-latency Gemini 3.5 Flash-Lite model for instant streaming response
    private val fastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val secondaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private suspend fun <T> runWithAiFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(fastModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Fast model timed out; trying secondary", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Fast model error; trying secondary", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(secondaryModel) }
    }

    fun askAiCosmos(question: String) {
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val fullText = runWithAiFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream("You are an expert NASA astronomer. Provide an engaging, concise explanation in 2-3 short paragraphs:\n\n$question").collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _aiState.value = AiUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _aiState.value = AiUiState.Success(fullText)
                } else {
                    _aiState.value = AiUiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                _aiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                _aiState.value = AiUiState.Error(e.localizedMessage ?: "AI request failed.")
            }
        }
    }
}
