package ch.tichu.counter.feature.groups.create

import androidx.compose.runtime.Immutable

@Immutable
data class GroupCreateUiState(
    val name: String = "",
    val nameError: Boolean = false,
    val isLoading: Boolean = false,
) {
    val canCreate: Boolean get() = name.isNotBlank() && !isLoading
}

sealed interface GroupCreateUiEvent {
    data class NameChanged(val name: String) : GroupCreateUiEvent

    data object CreateClicked : GroupCreateUiEvent
}

sealed interface GroupCreateUiEffect {
    data object NavigateBack : GroupCreateUiEffect
}
