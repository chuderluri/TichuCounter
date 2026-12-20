package ch.tichu.counter.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.tichu.counter.core.domain.usecase.game.DeleteGameUseCase
import ch.tichu.counter.core.domain.usecase.game.ObserveGamesUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveActiveGroupUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsUseCase
import ch.tichu.counter.core.domain.usecase.group.SetActiveGroupUseCase
import ch.tichu.counter.core.model.GameStatus
import ch.tichu.counter.core.model.GameSummary
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.GroupOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GameListViewModel @Inject constructor(
    observeActiveGroup: ObserveActiveGroupUseCase,
    observeGroups: ObserveGroupsUseCase,
    observeGames: ObserveGamesUseCase,
    private val setActiveGroup: SetActiveGroupUseCase,
    private val deleteGame: DeleteGameUseCase,
) : ViewModel() {

    private val pendingDelete = MutableStateFlow<GameListRowUi?>(null)
    private val showAbandoned = MutableStateFlow(false)
    private val _effects = Channel<GameListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val activeGroup = observeActiveGroup()
    private val groups = observeGroups(includeArchived = true)
    private val games = activeGroup.flatMapLatest { active -> observeGames(active.group?.id) }

    val state: StateFlow<GameListUiState> = combine(activeGroup, groups, games, pendingDelete, showAbandoned) { active, groups, games, pending, showAbandoned ->
        GameListUiState(
            groupName = active.group?.name,
            groups = groups.map {
                GroupOption(
                    id = it.group.id,
                    name = it.group.name,
                    isActive = it.group.id == active.group?.id,
                    isArchived = it.group.isArchived,
                )
            }.toImmutableList(),
            games = games
                .filter { it.game.status == GameStatus.FINISHED || (showAbandoned && it.game.status == GameStatus.ABANDONED) }
                .map { it.toUi() }
                .toImmutableList(),
            pendingDelete = pending,
            showAbandoned = showAbandoned,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameListUiState())

    fun onEvent(event: GameListUiEvent) {
        when (event) {
            is GameListUiEvent.GameClicked -> send(GameListUiEffect.NavigateToDetail(event.gameId))
            is GameListUiEvent.DeleteRequested -> pendingDelete.value = event.game
            GameListUiEvent.DeleteDismissed -> pendingDelete.value = null
            GameListUiEvent.DeleteConfirmed -> viewModelScope.launch {
                pendingDelete.value?.let { deleteGame(it.id) }
                pendingDelete.value = null
            }
            is GameListUiEvent.GroupSelected -> viewModelScope.launch { setActiveGroup(event.groupId) }
            GameListUiEvent.ToggleAbandoned -> showAbandoned.update { !it }
        }
    }

    private fun send(effect: GameListUiEffect) = viewModelScope.launch { _effects.send(effect) }

    private fun GameSummary.toUi(): GameListRowUi = GameListRowUi(
        id = game.id,
        status = game.status,
        scoreA = scoreA,
        scoreB = scoreB,
        winner = winner,
        teamA = toMembers(currentLineUp.members(Team.A)),
        teamB = toMembers(currentLineUp.members(Team.B)),
        roundCount = roundCount,
        updatedAt = game.updatedAt,
    )

    private fun GameSummary.toMembers(occupants: List<SeatOccupant>): ImmutableList<GameMemberUi> = occupants.map { GameMemberUi(displayName(it), it is SeatOccupant.Guest) }.toImmutableList()
}
