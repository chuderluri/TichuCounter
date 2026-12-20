package ch.tichu.counter.feature.groups.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ch.tichu.counter.core.common.Result
import ch.tichu.counter.core.domain.usecase.group.CreateGroupUseCase
import ch.tichu.counter.core.domain.usecase.group.SetActiveGroupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupCreateViewModel @Inject constructor(
    private val createGroup: CreateGroupUseCase,
    private val setActiveGroup: SetActiveGroupUseCase,
) : ViewModel() {

    private data class Draft(
        val name: String = "",
        val nameError: Boolean = false,
        val isSubmitting: Boolean = false,
    )

    private val draft = MutableStateFlow(Draft())
    private val _effects = Channel<GroupCreateUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    val state: StateFlow<GroupCreateUiState> = draft
        .map { GroupCreateUiState(name = it.name, nameError = it.nameError, isLoading = it.isSubmitting) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupCreateUiState())

    fun onEvent(event: GroupCreateUiEvent) {
        when (event) {
            is GroupCreateUiEvent.NameChanged -> draft.update { it.copy(name = event.name, nameError = false) }
            GroupCreateUiEvent.CreateClicked -> create()
        }
    }

    private fun create() {
        if (draft.value.isSubmitting) return
        val name = draft.value.name.trim()
        if (name.isBlank()) return
        viewModelScope.launch {
            draft.update { it.copy(isSubmitting = true) }
            when (val result = createGroup(name)) {
                is Result.Success -> {
                    setActiveGroup(result.value.id)
                    _effects.send(GroupCreateUiEffect.NavigateBack)
                }
                is Result.Failure -> draft.update { it.copy(isSubmitting = false, nameError = true) }
            }
        }
    }
}
