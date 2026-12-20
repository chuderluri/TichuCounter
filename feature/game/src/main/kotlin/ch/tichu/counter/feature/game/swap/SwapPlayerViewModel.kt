package ch.tichu.counter.feature.game.swap

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.repository.PersonRepository
import ch.tichu.counter.core.domain.usecase.game.ObserveGameStateUseCase
import ch.tichu.counter.core.domain.usecase.game.SwapPlayerUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllPersonsUseCase
import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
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
data class SwapCandidateUi(val id: PersonId, val name: String, val color: AvatarColor)

@Immutable
data class SwapPlayerUiState(
    val seat: Seat,
    val currentName: String = "",
    val candidates: ImmutableList<SwapCandidateUi> = persistentListOf(),
    val query: String = "",
    val guestName: String = "",
    val showGuestField: Boolean = false,
    val isLoading: Boolean = true,
)

sealed interface SwapPlayerUiEvent {
    data class QueryChanged(val query: String) : SwapPlayerUiEvent

    data class PersonPicked(val personId: PersonId) : SwapPlayerUiEvent

    data object GuestClicked : SwapPlayerUiEvent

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
    observeAllPersons: ObserveAllPersonsUseCase,
    private val personRepository: PersonRepository,
    private val swapPlayer: SwapPlayerUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SwapPlayerRoute>()
    private val gameId = GameId(route.gameId)
    private val seat = Seat.valueOf(route.seat)

    private data class Draft(
        val query: String = "",
        val guestName: String = "",
        val showGuestField: Boolean = false,
    )

    private val draft = MutableStateFlow(Draft(guestName = SeatOccupant.defaultGuestName(seat)))
    private val _effects = Channel<SwapPlayerUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val gameState = observeGameState(gameId)
    private val persons = observeAllPersons()

    val state: StateFlow<SwapPlayerUiState> = combine(gameState, persons, draft) { game, persons, draft ->
        if (game == null) return@combine SwapPlayerUiState(seat = seat)
        val seated = game.lineUp.registeredPersons()
        val current = game.lineUp.occupantAt(seat)
        val currentName = when (current) {
            is SeatOccupant.Guest -> current.name
            is SeatOccupant.Registered -> persons.firstOrNull { it.id == current.personId }?.name
                ?: personRepository.getPerson(current.personId)?.name ?: "?"
        }
        SwapPlayerUiState(
            seat = seat,
            currentName = currentName,
            candidates = persons
                .filter { it.id !in seated }
                .filter { draft.query.isBlank() || it.name.contains(draft.query, ignoreCase = true) }
                .sortedBy { it.name.lowercase() }
                .map { SwapCandidateUi(it.id, it.name, it.avatarColor) }
                .toImmutableList(),
            query = draft.query,
            guestName = draft.guestName,
            showGuestField = draft.showGuestField,
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SwapPlayerUiState(seat = seat))

    fun onEvent(event: SwapPlayerUiEvent) {
        when (event) {
            is SwapPlayerUiEvent.QueryChanged -> draft.update { it.copy(query = event.query) }
            is SwapPlayerUiEvent.PersonPicked -> swap(SeatOccupant.Registered(event.personId))
            SwapPlayerUiEvent.GuestClicked -> draft.update { it.copy(showGuestField = true) }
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
