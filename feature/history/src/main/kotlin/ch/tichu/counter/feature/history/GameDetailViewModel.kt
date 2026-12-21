package ch.tichu.counter.feature.history

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import ch.tichu.counter.core.domain.usecase.game.ObserveGameStateUseCase
import ch.tichu.counter.core.domain.usecase.game.ObserveGameSummaryUseCase
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.HistoryRowUi
import ch.tichu.counter.core.ui.component.historyRows
import ch.tichu.counter.core.ui.navigation.GameDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@Immutable
data class GameDetailUiState(
    val gameId: GameId? = null,
    val scoreA: Int = 0,
    val scoreB: Int = 0,
    val winner: Team? = null,
    val teamNameA: String = "",
    val teamNameB: String = "",
    val teamANames: String = "",
    val teamBNames: String = "",
    val history: ImmutableList<HistoryRowUi> = persistentListOf(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class GameDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeState: ObserveGameStateUseCase,
    observeSummary: ObserveGameSummaryUseCase,
) : ViewModel() {

    private val gameId = GameId(savedStateHandle.toRoute<GameDetailRoute>().gameId)
    val state: StateFlow<GameDetailUiState> = combine(observeState(gameId), observeSummary(gameId)) { game, summary ->
        if (game == null || summary == null) return@combine GameDetailUiState()
        GameDetailUiState(
            gameId = gameId,
            scoreA = game.scoreA,
            scoreB = game.scoreB,
            winner = game.winner,
            teamNameA = game.lineUp.teamName(Team.A),
            teamNameB = game.lineUp.teamName(Team.B),
            teamANames = summary.currentLineUp.members(Team.A).joinToString(" · ") { summary.displayName(it) },
            teamBNames = summary.currentLineUp.members(Team.B).joinToString(" · ") { summary.displayName(it) },
            history = historyRows(game.timeline, summary.persons),
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameDetailUiState())
}
