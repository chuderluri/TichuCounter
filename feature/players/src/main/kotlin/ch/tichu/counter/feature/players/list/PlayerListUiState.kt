package ch.tichu.counter.feature.players.list

import androidx.compose.runtime.Immutable
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class PlayerRowUi(
    val id: PersonId,
    val name: String,
    val gamesPlayed: Int,
    val isArchived: Boolean,
    val isInCurrentGame: Boolean,
)

@Immutable
data class PlayerListUiState(
    val groupId: GroupId? = null,
    val groupName: String? = null,
    val groups: ImmutableList<GroupOption> = persistentListOf(),
    val players: ImmutableList<PlayerRowUi> = persistentListOf(),
    val archivedCount: Int = 0,
    val showArchived: Boolean = false,
    val isLoading: Boolean = true,
    val showAddDialog: Boolean = false,
    val newPlayerName: String = "",
    val newPlayerNameError: Boolean = false,
    val candidateQuery: String = "",
    val candidateGroups: ImmutableList<GroupPlayersUi> = persistentListOf(),
)

sealed interface PlayerListUiEvent {
    data object ToggleArchived : PlayerListUiEvent

    data class PlayerClicked(val personId: PersonId) : PlayerListUiEvent

    data object AddClicked : PlayerListUiEvent

    data class NewPlayerNameChanged(val name: String) : PlayerListUiEvent

    data object ConfirmNewPlayer : PlayerListUiEvent

    data class ExistingPlayerPicked(val personId: PersonId) : PlayerListUiEvent

    data class CandidateQueryChanged(val query: String) : PlayerListUiEvent

    data object AddDialogDismissed : PlayerListUiEvent

    data class GroupSelected(val groupId: GroupId) : PlayerListUiEvent

    data object CreateGroupClicked : PlayerListUiEvent

    data object EditGroupClicked : PlayerListUiEvent
}

sealed interface PlayerListUiEffect {
    data class NavigateToEdit(val personId: PersonId) : PlayerListUiEffect

    data object OpenGroupCreate : PlayerListUiEffect

    data class OpenGroupEdit(val groupId: GroupId) : PlayerListUiEffect
}
