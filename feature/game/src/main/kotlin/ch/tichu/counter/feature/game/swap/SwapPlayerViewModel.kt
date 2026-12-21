package ch.tichu.counter.feature.game.swap

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.usecase.game.ObserveGameStateUseCase
import ch.tichu.counter.core.domain.usecase.game.SwapPlayerUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveActiveGroupUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllGroupMembersUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllPersonsUseCase
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import ch.tichu.counter.core.ui.component.MemberCandidateUi
import ch.tichu.counter.core.ui.navigation.SwapPlayerRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class SwapPlayerUiState(
    val seat: Seat,
    val currentName: String = "",
    val groups: ImmutableList<GroupPlayersUi> = persistentListOf(),
    val query: String = "",
    val guestName: String = "",
    val isLoading: Boolean = true,
)

sealed interface SwapPlayerUiEvent {
    data class QueryChanged(val query: String) : SwapPlayerUiEvent

    data class PersonPicked(val personId: PersonId) : SwapPlayerUiEvent

    data class GuestNameChanged(val name: String) : SwapPlayerUiEvent

    data object GuestConfirmed : SwapPlayerUiEvent

    data object Dismiss : SwapPlayerUiEvent
}

sealed interface SwapPlayerUiEffect {
    data object Dismiss : SwapPlayerUiEffect

    data object ShowError : SwapPlayerUiEffect
}

@HiltViewModel
class SwapPlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeGameState: ObserveGameStateUseCase,
    observeGroups: ObserveGroupsUseCase,
    observeAllGroupMembers: ObserveAllGroupMembersUseCase,
    observeAllPersons: ObserveAllPersonsUseCase,
    observeActiveGroup: ObserveActiveGroupUseCase,
    private val swapPlayer: SwapPlayerUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SwapPlayerRoute>()
    private val gameId = GameId(route.gameId)
    private val seat = Seat.valueOf(route.seat)

    private data class Draft(
        val query: String = "",
        val guestName: String = "",
    )

    private val draft = MutableStateFlow(Draft(guestName = SeatOccupant.defaultGuestName(seat)))
    private val _effects = Channel<SwapPlayerUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val gameState = observeGameState(gameId)
    private val activeGroup = observeActiveGroup()
    private val groupData = combine(
        observeGroups(),
        observeAllGroupMembers(),
        observeAllPersons(),
    ) { groups, members, persons -> Triple(groups, members, persons) }

    val state: StateFlow<SwapPlayerUiState> = combine(gameState, groupData, activeGroup, draft) { game, groupData, active, draft ->
        if (game == null) return@combine SwapPlayerUiState(seat = seat)
        val (groups, groupMembers, persons) = groupData
        val seatedTeams = Seat.entries.mapNotNull { seatedSeat ->
            (game.lineUp.occupantAt(seatedSeat) as? SeatOccupant.Registered)?.let { it.personId to seatedSeat.team }
        }.toMap()
        val current = game.lineUp.occupantAt(seat)
        val currentName = when (current) {
            is SeatOccupant.Guest -> current.name
            is SeatOccupant.Registered -> persons.firstOrNull { it.id == current.personId }?.name ?: "?"
        }
        val preferredGroupId = game.groupId
        val activeGroupId = active.group?.id
        SwapPlayerUiState(
            seat = seat,
            currentName = currentName,
            groups = groups
                .map { it.group }
                .sortedWith(
                    compareBy(
                        { it.id != preferredGroupId },
                        { it.id != activeGroupId },
                        { it.name.lowercase() },
                    ),
                )
                .map { group ->
                    GroupPlayersUi(
                        id = group.id,
                        name = group.name,
                        players = groupMembers[group.id]
                            .orEmpty()
                            .filter { draft.query.isBlank() || it.name.contains(draft.query, ignoreCase = true) }
                            .sortedBy { it.name.lowercase() }
                            .map { MemberCandidateUi(it.id, it.name, isSeated = it.id in seatedTeams, team = seatedTeams[it.id]) }
                            .toImmutableList(),
                    )
                }
                .toImmutableList(),
            query = draft.query,
            guestName = draft.guestName,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SwapPlayerUiState(seat = seat))

    fun onEvent(event: SwapPlayerUiEvent) {
        when (event) {
            is SwapPlayerUiEvent.QueryChanged -> draft.update { it.copy(query = event.query) }
            is SwapPlayerUiEvent.PersonPicked -> swap(SeatOccupant.Registered(event.personId))
            is SwapPlayerUiEvent.GuestNameChanged -> draft.update { it.copy(guestName = event.name) }
            SwapPlayerUiEvent.GuestConfirmed -> {
                val name = draft.value.guestName.trim().ifBlank { SeatOccupant.defaultGuestName(seat) }
                swap(SeatOccupant.Guest(name))
            }
            SwapPlayerUiEvent.Dismiss -> viewModelScope.launch { _effects.send(SwapPlayerUiEffect.Dismiss) }
        }
    }

    private fun swap(occupant: SeatOccupant) {
        viewModelScope.launch {
            when (swapPlayer(gameId, seat, occupant)) {
                is Result.Success -> _effects.send(SwapPlayerUiEffect.Dismiss)
                is Result.Failure -> _effects.send(SwapPlayerUiEffect.ShowError)
            }
        }
    }
}
