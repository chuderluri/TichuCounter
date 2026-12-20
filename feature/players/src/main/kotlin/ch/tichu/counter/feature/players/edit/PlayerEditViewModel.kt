package ch.tichu.counter.feature.players.edit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.DomainError
import ch.tichu.counter.core.domain.repository.PersonRepository
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsOfPersonUseCase
import ch.tichu.counter.core.domain.usecase.group.ObserveGroupsUseCase
import ch.tichu.counter.core.domain.usecase.person.ArchivePersonUseCase
import ch.tichu.counter.core.domain.usecase.person.DeletePersonUseCase
import ch.tichu.counter.core.domain.usecase.person.IsPersonInCurrentGameUseCase
import ch.tichu.counter.core.domain.usecase.person.ObservePersonUseCase
import ch.tichu.counter.core.domain.usecase.person.SetPersonGroupMembershipUseCase
import ch.tichu.counter.core.domain.usecase.person.UpdatePersonUseCase
import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.ui.navigation.PlayerEditRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observePerson: ObservePersonUseCase,
    observeGroups: ObserveGroupsUseCase,
    observeGroupsOfPerson: ObserveGroupsOfPersonUseCase,
    private val isPersonInCurrentGame: IsPersonInCurrentGameUseCase,
    private val personRepository: PersonRepository,
    private val updatePerson: UpdatePersonUseCase,
    private val archivePerson: ArchivePersonUseCase,
    private val deletePerson: DeletePersonUseCase,
    private val setMembership: SetPersonGroupMembershipUseCase,
) : ViewModel() {

    private val personId: PersonId = PersonId(savedStateHandle.toRoute<PlayerEditRoute>().personId)

    private data class Draft(
        val name: String? = null,
        val nameError: Boolean = false,
        val showDeleteConfirmation: Boolean = false,
        val membershipOverrides: Map<GroupId, Boolean> = emptyMap(),
    )

    private val draft = MutableStateFlow(Draft())
    private val _effects = Channel<PlayerEditUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val personFlow = observePerson(personId)
    private val membershipsFlow = observeGroupsOfPerson(personId)
    private val lockFlow = flow { emit(isPersonInCurrentGame(personId)) }
    private val canDeleteFlow = flow { emit(!personRepository.hasGames(personId)) }

    val state: StateFlow<PlayerEditUiState> = combine(
        personFlow,
        observeGroups(),
        membershipsFlow,
        lockFlow,
        canDeleteFlow,
        draft,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val person = values[0] as ch.tichu.counter.core.model.Person?
        val groups = values[1] as List<ch.tichu.counter.core.model.GroupSummary>
        val memberships = values[2] as List<ch.tichu.counter.core.model.Group>
        val locked = values[3] as Boolean
        val canDelete = values[4] as Boolean
        val draft = values[5] as Draft
        val memberIds = memberships.map { it.id }.toSet()
        PlayerEditUiState(
            personId = person?.id,
            name = draft.name ?: person?.name ?: "",
            isArchived = person?.isArchived ?: false,
            groups = groups.map {
                GroupMembershipUi(
                    groupId = it.group.id,
                    name = it.group.name,
                    isMember = draft.membershipOverrides[it.group.id] ?: (it.group.id in memberIds),
                )
            }.toImmutableList(),
            isLocked = locked,
            canDelete = canDelete && !locked,
            nameError = draft.nameError,
            isLoading = person == null,
            isDirty = draft.name != null || draft.membershipOverrides.isNotEmpty(),
            showDeleteConfirmation = draft.showDeleteConfirmation,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerEditUiState(isLoading = true))

    fun onEvent(event: PlayerEditUiEvent) {
        when (event) {
            is PlayerEditUiEvent.NameChanged -> draft.update { it.copy(name = event.name, nameError = false) }
            is PlayerEditUiEvent.GroupToggled -> {
                val current = state.value.groups.firstOrNull { it.groupId == event.groupId } ?: return
                val desired = !current.isMember
                draft.update { it.copy(membershipOverrides = it.membershipOverrides + (event.groupId to desired)) }
            }
            PlayerEditUiEvent.Save -> save()
            PlayerEditUiEvent.ToggleArchive -> viewModelScope.launch {
                when (val result = archivePerson(personId, !state.value.isArchived)) {
                    is Result.Success -> _effects.send(PlayerEditUiEffect.NavigateBack)
                    is Result.Failure -> if (result.error == DomainError.PersonInActiveGame) {
                        _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.LOCKED))
                    }
                }
            }
            PlayerEditUiEvent.DeleteRequested -> draft.update { it.copy(showDeleteConfirmation = true) }
            PlayerEditUiEvent.DeleteDismissed -> draft.update { it.copy(showDeleteConfirmation = false) }
            PlayerEditUiEvent.DeleteConfirmed -> delete()
        }
    }

    private fun delete() {
        draft.update { it.copy(showDeleteConfirmation = false) }
        viewModelScope.launch {
            when (val result = deletePerson(personId)) {
                is Result.Success -> _effects.send(PlayerEditUiEffect.NavigateBack)
                is Result.Failure -> when (result.error) {
                    DomainError.PersonHasGames ->
                        _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.HAS_GAMES))
                    DomainError.PersonInActiveGame ->
                        _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.LOCKED))
                    else -> _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.NAME_ERROR))
                }
            }
        }
    }

    private fun save() {
        viewModelScope.launch {
            val current = state.value
            val color = personRepository.getPerson(personId)?.avatarColor ?: AvatarColor.BLUE
            when (val result = updatePerson(personId, current.name, color)) {
                is Result.Success -> {
                    val baseIds = membershipsFlow.first().map { it.id }.toSet()
                    for ((groupId, desired) in draft.value.membershipOverrides) {
                        if ((groupId in baseIds) == desired) continue
                        when (val membership = setMembership(personId, groupId, desired)) {
                            is Result.Success -> Unit
                            is Result.Failure -> {
                                val message = when (membership.error) {
                                    DomainError.LastGroupMembership -> PlayerEditUiEffect.Message.LAST_GROUP
                                    DomainError.PersonInActiveGame -> PlayerEditUiEffect.Message.LOCKED
                                    else -> PlayerEditUiEffect.Message.NAME_ERROR
                                }
                                _effects.send(PlayerEditUiEffect.ShowMessage(message))
                                return@launch
                            }
                        }
                    }
                    draft.value = Draft()
                    _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.SAVED))
                }
                is Result.Failure -> when (result.error) {
                    DomainError.PersonInActiveGame ->
                        _effects.send(PlayerEditUiEffect.ShowMessage(PlayerEditUiEffect.Message.LOCKED))
                    else -> draft.update { it.copy(nameError = true) }
                }
            }
        }
    }
}
