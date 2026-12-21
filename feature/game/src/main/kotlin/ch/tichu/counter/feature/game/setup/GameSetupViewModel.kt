package ch.tichu.counter.feature.game.setup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.usecase.game.StartGameUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveActiveGroupUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllGroupMembersUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllPersonsUseCase
import ch.tichu.counter.core.domain.usecase.preferences.ObservePreferencesUseCase
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.LineUp
import ch.tichu.counter.core.model.RuleSet
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import ch.tichu.counter.core.ui.component.MemberCandidateUi
import ch.tichu.counter.core.ui.navigation.GameSetupRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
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

@HiltViewModel
class GameSetupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeActiveGroup: ObserveActiveGroupUseCase,
    observeGroups: ObserveGroupsUseCase,
    observeAllGroupMembers: ObserveAllGroupMembersUseCase,
    observeAllPersons: ObserveAllPersonsUseCase,
    observePreferences: ObservePreferencesUseCase,
    private val startGame: StartGameUseCase,
) : ViewModel() {

    private val abandonCurrent: Boolean = savedStateHandle.toRoute<GameSetupRoute>().abandonCurrent

    private data class Draft(
        val slots: Map<Seat, SeatOccupant?> = Seat.entries.associateWith { null },
        val selectedSeat: Seat? = Seat.A1,
        val groupId: GroupId? = null,
        val showAllPlayers: Boolean = false,
        val query: String = "",
        val targetScore: Int? = null,
        val teamNameA: String = "",
        val teamNameB: String = "",
        val isStarting: Boolean = false,
    )

    private val fillOrder = Seat.forTeam(Team.A) + Seat.forTeam(Team.B)

    private val draft = MutableStateFlow(Draft())
    private val _effects = Channel<GameSetupUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val activeGroup = observeActiveGroup()
    private val groups = observeGroups()
    private val groupMembers = observeAllGroupMembers()
    private val allPersons = observeAllPersons()

    private val groupsWithActive = combine(groups, activeGroup) { groupList, active -> groupList to active.group?.id }

    val state: StateFlow<GameSetupUiState> = combine(
        groupsWithActive,
        groupMembers,
        allPersons,
        observePreferences(),
        draft,
    ) { (groups, activeGroupId), groupMembers, persons, prefs, draft ->
        val personsById = persons.associateBy { it.id }
        val seatedTeams = buildMap {
            draft.slots.forEach { (seat, occupant) -> occupant?.personIdOrNull?.let { put(it, seat.team) } }
        }
        val orderedGroups = groups
            .map { it.group }
            .sortedWith(compareBy({ it.id != activeGroupId }, { it.name.lowercase() }))
        val selectedGroupId = draft.groupId?.takeIf { id -> orderedGroups.any { it.id == id } }
            ?: activeGroupId?.takeIf { id -> orderedGroups.any { it.id == id } }
            ?: orderedGroups.firstOrNull()?.id
        val selectedGroup = orderedGroups.firstOrNull { it.id == selectedGroupId }
        GameSetupUiState(
            groupId = selectedGroupId,
            groupName = selectedGroup?.name,
            groupOptions = orderedGroups.map { group ->
                GroupOption(id = group.id, name = group.name, isActive = group.id == activeGroupId)
            }.toImmutableList(),
            showAllPlayers = draft.showAllPlayers,
            groups = (if (draft.showAllPlayers) orderedGroups else listOfNotNull(selectedGroup))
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
            slots = Seat.entries.associateWith { seat ->
                when (val occupant = draft.slots[seat]) {
                    null -> SlotUi.Guest(SeatOccupant.defaultGuestName(seat), isAuto = true)
                    is SeatOccupant.Guest -> SlotUi.Guest(occupant.name, isAuto = false)
                    is SeatOccupant.Registered -> {
                        val person = personsById[occupant.personId]
                        SlotUi.Person(
                            id = occupant.personId,
                            name = person?.name ?: "?",
                        )
                    }
                }
            }.toImmutableMap(),
            selectedSeat = draft.selectedSeat,
            query = draft.query,
            targetScore = draft.targetScore ?: prefs.defaultTargetScore,
            targetScoreOptions = RuleSet.TARGET_SCORE_OPTIONS.toImmutableList(),
            teamNameA = draft.teamNameA,
            teamNameB = draft.teamNameB,
            isLoading = false,
            isStarting = draft.isStarting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameSetupUiState())

    fun onEvent(event: GameSetupUiEvent) {
        when (event) {
            is GameSetupUiEvent.SeatSelected -> draft.update { it.copy(selectedSeat = event.seat) }
            is GameSetupUiEvent.PersonPicked -> fill(SeatOccupant.Registered(event.personId))
            is GameSetupUiEvent.ClearSeat -> draft.update {
                it.copy(slots = it.slots + (event.seat to null), selectedSeat = event.seat)
            }
            is GameSetupUiEvent.GuestRenamed -> draft.update {
                val name = event.name.trim()
                val occupant: SeatOccupant? = name.ifBlank { null }?.let { SeatOccupant.Guest(it) }
                it.copy(slots = it.slots + (event.seat to occupant))
            }
            is GameSetupUiEvent.QueryChanged -> draft.update { it.copy(query = event.query) }
            is GameSetupUiEvent.TeamNameChanged -> draft.update {
                if (event.team == Team.A) {
                    it.copy(teamNameA = event.name.trim())
                } else {
                    it.copy(teamNameB = event.name.trim())
                }
            }
            is GameSetupUiEvent.TargetScoreChanged -> draft.update { it.copy(targetScore = event.score) }
            is GameSetupUiEvent.GroupSelected -> if (event.groupId != state.value.groupId) {
                draft.update {
                    it.copy(
                        groupId = event.groupId,
                        showAllPlayers = false,
                        slots = Seat.entries.associateWith { null },
                        selectedSeat = Seat.A1,
                        query = "",
                    )
                }
            }
            GameSetupUiEvent.ShowAllPlayersToggled -> draft.update { it.copy(showAllPlayers = !it.showAllPlayers) }
            GameSetupUiEvent.StartGame -> start()
        }
    }

    private fun fill(occupant: SeatOccupant) {
        draft.update { current ->
            val seat = current.selectedSeat ?: fillOrder.firstOrNull { current.slots[it] == null } ?: return@update current
            val personId = occupant.personIdOrNull
            val cleaned = if (personId != null) {
                current.slots.mapValues { (_, seated) -> if (seated?.personIdOrNull == personId) null else seated }
            } else {
                current.slots
            }
            val slots = cleaned + (seat to occupant)
            val next = fillOrder.firstOrNull { slots[it] == null }
            current.copy(slots = slots, selectedSeat = next, query = "")
        }
    }

    private fun start() {
        val current = draft.value
        if (current.isStarting) return
        val groupId = state.value.groupId
        val occupants = Seat.entries.associateWith { seat ->
            current.slots[seat] ?: SeatOccupant.Guest(SeatOccupant.defaultGuestName(seat))
        }
        val lineUp = LineUp(occupants, current.teamNameA, current.teamNameB)
        viewModelScope.launch {
            draft.update { it.copy(isStarting = true) }
            val prefs = state.value
            val ruleSet = RuleSet.DEFAULT.copy(targetScore = prefs.targetScore)
            val result = startGame(groupId, lineUp, ruleSet, abandonCurrent)
            when (result) {
                is Result.Success -> _effects.send(GameSetupUiEffect.NavigateToScoring(result.value))
                is Result.Failure -> {
                    draft.update { it.copy(isStarting = false) }
                    _effects.send(GameSetupUiEffect.ShowStartError)
                }
            }
        }
    }
}
