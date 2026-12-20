package ch.tichu.counter.feature.game.setup

import androidx.compose.runtime.Immutable
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@Immutable
sealed interface SlotUi {
    val name: String

    @Immutable
    data class Person(val id: PersonId, override val name: String) : SlotUi

    @Immutable
    data class Guest(override val name: String, val isAuto: Boolean = false) : SlotUi
}

@Immutable
data class GameSetupUiState(
    val groupId: GroupId? = null,
    val groupName: String? = null,
    val groupOptions: ImmutableList<GroupOption> = persistentListOf(),
    val showAllPlayers: Boolean = false,
    val groups: ImmutableList<GroupPlayersUi> = persistentListOf(),
    val slots: ImmutableMap<Seat, SlotUi> = persistentMapOf(),
    val selectedSeat: Seat? = Seat.A1,
    val query: String = "",
    val targetScore: Int = 1000,
    val targetScoreOptions: ImmutableList<Int> = persistentListOf(500, 1000, 1500, 2000),
    val teamNameA: String = "",
    val teamNameB: String = "",
    val isLoading: Boolean = true,
    val isStarting: Boolean = false,
) {
    val canStart: Boolean get() = slots.size == Seat.entries.size && !isStarting
}

sealed interface GameSetupUiEvent {
    data class SeatSelected(val seat: Seat) : GameSetupUiEvent

    data class PersonPicked(val personId: PersonId) : GameSetupUiEvent

    data class ClearSeat(val seat: Seat) : GameSetupUiEvent

    data class GuestRenamed(val seat: Seat, val name: String) : GameSetupUiEvent

    data class QueryChanged(val query: String) : GameSetupUiEvent

    data class TeamNameChanged(val team: Team, val name: String) : GameSetupUiEvent

    data class TargetScoreChanged(val score: Int) : GameSetupUiEvent

    data class GroupSelected(val groupId: GroupId) : GameSetupUiEvent

    data object ShowAllPlayersToggled : GameSetupUiEvent

    data object StartGame : GameSetupUiEvent
}

sealed interface GameSetupUiEffect {
    data class NavigateToScoring(val gameId: GameId) : GameSetupUiEffect

    data object ShowStartError : GameSetupUiEffect
}
