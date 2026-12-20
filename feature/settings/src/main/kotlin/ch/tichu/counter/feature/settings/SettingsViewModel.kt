package ch.tichu.counter.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.tichu.counter.core.domain.debug.DemoDataSet
import ch.tichu.counter.core.domain.usecase.debug.LoadDemoDataUseCase
import ch.tichu.counter.core.domain.usecase.preferences.ObservePreferencesUseCase
import ch.tichu.counter.core.domain.usecase.preferences.UpdatePreferencesUseCase
import ch.tichu.counter.core.model.RuleSet
import ch.tichu.counter.core.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultTargetScore: Int = 1000,
    val targetScoreOptions: ImmutableList<Int> = RuleSet.TARGET_SCORE_OPTIONS.toImmutableList(),
    val pendingDemoData: DemoDataSet? = null,
    val demoDataBusy: Boolean = false,
)

sealed interface SettingsUiEvent {
    data class ThemeChanged(val mode: ThemeMode) : SettingsUiEvent

    data class TargetScoreChanged(val score: Int) : SettingsUiEvent

    data class DemoDataClicked(val dataSet: DemoDataSet) : SettingsUiEvent

    data object DemoDataConfirmed : SettingsUiEvent

    data object DemoDataDismissed : SettingsUiEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observePreferences: ObservePreferencesUseCase,
    private val updatePreferences: UpdatePreferencesUseCase,
    private val loadDemoData: LoadDemoDataUseCase,
) : ViewModel() {

    private data class DebugState(val pending: DemoDataSet? = null, val busy: Boolean = false)

    private val debug = MutableStateFlow(DebugState())

    val state: StateFlow<SettingsUiState> = combine(observePreferences(), debug) { prefs, debug ->
        SettingsUiState(
            themeMode = prefs.themeMode,
            defaultTargetScore = prefs.defaultTargetScore,
            pendingDemoData = debug.pending,
            demoDataBusy = debug.busy,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.ThemeChanged -> viewModelScope.launch { updatePreferences.themeMode(event.mode) }
            is SettingsUiEvent.TargetScoreChanged -> viewModelScope.launch { updatePreferences.defaultTargetScore(event.score) }
            is SettingsUiEvent.DemoDataClicked -> if (!debug.value.busy) {
                debug.update { it.copy(pending = event.dataSet) }
            }
            SettingsUiEvent.DemoDataConfirmed -> confirmDemoData()
            SettingsUiEvent.DemoDataDismissed -> debug.update { it.copy(pending = null) }
        }
    }

    private fun confirmDemoData() {
        val dataSet = debug.value.pending ?: return
        if (debug.value.busy) return
        debug.value = DebugState(busy = true)
        viewModelScope.launch {
            try {
                loadDemoData(dataSet)
            } finally {
                debug.value = DebugState()
            }
        }
    }
}
