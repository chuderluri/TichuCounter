package ch.tichu.counter.feature.players.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.usecase.group.AddGroupMemberUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveActiveGroupUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsUseCase
import ch.tichu.counter.core.domain.usecase.group.SetActiveGroupUseCase
import ch.tichu.counter.core.domain.usecase.person.CreatePersonUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveAllGroupMembersUseCase
import ch.tichu.counter.core.domain.usecase.person.ObserveGroupMembersUseCase
import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.PersonSummary
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import ch.tichu.counter.core.ui.component.MemberCandidateUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerListViewModel @Inject constructor(
    observeActiveGroup: ObserveActiveGroupUseCase,
    observeGroups: ObserveGroupsUseCase,
    observeAllGroupMembers: ObserveAllGroupMembersUseCase,
    observeMembers: ObserveGroupMembersUseCase,
    private val setActiveGroup: SetActiveGroupUseCase,
    private val addMember: AddGroupMemberUseCase,
    private val createPerson: CreatePersonUseCase,
) : ViewModel() {

    private data class LocalState(
        val showArchived: Boolean = false,
        val showAddDialog: Boolean = false,
        val newPlayerName: String = "",
        val newPlayerNameError: Boolean = false,
        val candidateQuery: String = "",
    )

    private val local = MutableStateFlow(LocalState())
    private val _effects = Channel<PlayerListUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val activeGroup = observeActiveGroup()
    private val groups = observeGroups(includeArchived = true)
    private val groupMembers = observeAllGroupMembers()

    private val members = activeGroup.flatMapLatest { active ->
        val group = active.group
        if (group == null) flowOf(emptyList()) else observeMembers(group.id, includeArchived = true)
    }

    val state: StateFlow<PlayerListUiState> = combine(activeGroup, groups, groupMembers, members, local) {
            active,
            groups,
            groupMembers,
            members,
            local,
        ->
        val activeId = active.group?.id
        val visible = members.filter { local.showArchived || !it.person.isArchived }
        val memberIds = members.map { it.person.id }.toSet()
        val candidateGroups = if (!local.showAddDialog || activeId == null) {
            emptyList()
        } else {
            groups
                .filter { !it.group.isArchived && it.group.id != activeId }
                .map { summary ->
                    GroupPlayersUi(
                        id = summary.group.id,
                        name = summary.group.name,
                        players = groupMembers[summary.group.id]
                            .orEmpty()
                            .filter { it.id !in memberIds }
                            .filter {
                                local.candidateQuery.isBlank() ||
                                    it.name.contains(local.candidateQuery, ignoreCase = true)
                            }
                            .sortedBy { it.name.lowercase() }
                            .map { MemberCandidateUi(it.id, it.name, isSeated = false) }
                            .toImmutableList(),
                    )
                }
                .filter { it.players.isNotEmpty() }
        }
        PlayerListUiState(
            groupId = activeId,
            groupName = active.group?.name,
            groups = groups.map {
                GroupOption(
                    id = it.group.id,
                    name = it.group.name,
                    isActive = it.group.id == activeId,
                    isArchived = it.group.isArchived,
                )
            }.toImmutableList(),
            players = visible.map { it.toRow() }.toImmutableList(),
            archivedCount = members.count { it.person.isArchived },
            showArchived = local.showArchived,
            isLoading = false,
            showAddDialog = local.showAddDialog,
            newPlayerName = local.newPlayerName,
            newPlayerNameError = local.newPlayerNameError,
            candidateQuery = local.candidateQuery,
            candidateGroups = candidateGroups.toImmutableList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerListUiState())

    fun onEvent(event: PlayerListUiEvent) {
        when (event) {
            PlayerListUiEvent.ToggleArchived -> local.update { it.copy(showArchived = !it.showArchived) }
            is PlayerListUiEvent.PlayerClicked -> send(PlayerListUiEffect.NavigateToEdit(event.personId))
            PlayerListUiEvent.AddClicked -> local.update {
                it.copy(showAddDialog = true, newPlayerName = "", newPlayerNameError = false, candidateQuery = "")
            }
            is PlayerListUiEvent.NewPlayerNameChanged -> local.update {
                it.copy(newPlayerName = event.name, newPlayerNameError = false)
            }
            PlayerListUiEvent.ConfirmNewPlayer -> addNew()
            is PlayerListUiEvent.ExistingPlayerPicked -> addExisting(event.personId)
            is PlayerListUiEvent.CandidateQueryChanged -> local.update { it.copy(candidateQuery = event.query) }
            PlayerListUiEvent.AddDialogDismissed -> local.update {
                it.copy(showAddDialog = false, newPlayerName = "", newPlayerNameError = false, candidateQuery = "")
            }
            is PlayerListUiEvent.GroupSelected -> viewModelScope.launch { setActiveGroup(event.groupId) }
            PlayerListUiEvent.CreateGroupClicked -> send(PlayerListUiEffect.OpenGroupCreate)
            PlayerListUiEvent.EditGroupClicked -> state.value.groupId?.let { send(PlayerListUiEffect.OpenGroupEdit(it)) }
        }
    }

    private fun addNew() {
        val name = local.value.newPlayerName
        if (name.isBlank()) return
        viewModelScope.launch {
            val groupId = state.value.groupId
            val color = AvatarColor.forIndex(state.value.players.size)
            when (createPerson(name, color, groupId)) {
                is Result.Success -> local.update {
                    it.copy(showAddDialog = false, newPlayerName = "", newPlayerNameError = false, candidateQuery = "")
                }
                is Result.Failure -> local.update { it.copy(newPlayerNameError = true) }
            }
        }
    }

    private fun addExisting(personId: ch.tichu.counter.core.model.PersonId) {
        viewModelScope.launch {
            val groupId = state.value.groupId ?: return@launch
            if (addMember(groupId, personId) is Result.Success) {
                local.update { it.copy(showAddDialog = false, candidateQuery = "") }
            }
        }
    }

    private fun send(effect: PlayerListUiEffect) {
        viewModelScope.launch { _effects.send(effect) }
    }

    private fun PersonSummary.toRow() = PlayerRowUi(
        id = person.id,
        name = person.name,
        gamesPlayed = gamesPlayed,
        isArchived = person.isArchived,
        isInCurrentGame = isInCurrentGame,
    )
}
