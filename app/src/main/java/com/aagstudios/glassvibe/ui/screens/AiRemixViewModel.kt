package com.aagstudios.glassvibe.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aagstudios.glassvibe.repository.AiRemixRepository
import com.aagstudios.glassvibe.repository.AiRemixRequest
import com.aagstudios.glassvibe.repository.AiRemixResult
import com.aagstudios.glassvibe.repository.PlaceholderAiRemixRepository
import com.aagstudios.glassvibe.repository.RemixTarget
import com.aagstudios.glassvibe.repository.UserPreferencesRepository
import com.aagstudios.glassvibe.ui.theme.ThemeManager
import com.aagstudios.glassvibe.widgets.GlassWidgetFlowTicker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AiRemixUiState {
    data object Idle : AiRemixUiState
    data object Loading : AiRemixUiState
    data class Success(
        val result: AiRemixResult,
        val appliedTheme: Boolean = false,
        val savedPreset: Boolean = false,
        val appliedNoteAndTasks: Boolean = false,
        val statusBanner: String? = null
    ) : AiRemixUiState
    data class Error(val message: String) : AiRemixUiState
}

class AiRemixViewModel(
    private val repository: AiRemixRepository = PlaceholderAiRemixRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiRemixUiState>(AiRemixUiState.Idle)
    val uiState: StateFlow<AiRemixUiState> = _uiState.asStateFlow()

    fun generateRemix(prompt: String, target: RemixTarget) {
        val cleanPrompt = prompt.trim().ifBlank { "Bioluminescent Tokyo Rain" }
        viewModelScope.launch {
            _uiState.value = AiRemixUiState.Loading
            try {
                val result = repository.generateRemix(
                    AiRemixRequest(
                        prompt = cleanPrompt,
                        target = target
                    )
                )
                _uiState.value = AiRemixUiState.Success(result = result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = AiRemixUiState.Error(
                    e.localizedMessage ?: "Unable to generate remix preview."
                )
            }
        }
    }

    fun applyTheme(context: Context) {
        val current = _uiState.value as? AiRemixUiState.Success ?: return
        ThemeManager.saveCustomTheme(context, current.result.themeSpec, applyImmediately = true)
        _uiState.value = current.copy(
            appliedTheme = true,
            statusBanner = "Applied sample theme \"${current.result.themeSpec.name}\" across GlassVibe."
        )
    }

    fun saveWidgetPreset(context: Context) {
        val current = _uiState.value as? AiRemixUiState.Success ?: return
        UserPreferencesRepository.saveCustomPreset(
            context = context,
            name = current.result.widgetPresetName,
            description = current.result.summary,
            customization = current.result.widgetCustomization
        )
        _uiState.value = current.copy(
            savedPreset = true,
            statusBanner = "Saved widget preset \"${current.result.widgetPresetName}\" to Studio."
        )
    }

    fun applyNoteAndTasks(context: Context) {
        val current = _uiState.value as? AiRemixUiState.Success ?: return
        UserPreferencesRepository.saveQuickNote(context, current.result.mantraNote)
        current.result.suggestedTasks.reversed().forEach { task ->
            UserPreferencesRepository.addTodo(context, task)
        }
        GlassWidgetFlowTicker.updateAllWidgets(context)
        _uiState.value = current.copy(
            appliedNoteAndTasks = true,
            statusBanner = "Updated Quick Notes & To-Do widgets with sample remix copy."
        )
    }
}
