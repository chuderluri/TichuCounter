package ch.tichu.counter.feature.game.swap

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import ch.tichu.counter.core.ui.component.MemberCandidateUi
import ch.tichu.counter.core.ui.component.PlayerPickerDialog
import ch.tichu.counter.core.ui.theme.TichuTheme
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.feature.game.R
import kotlinx.collections.immutable.persistentListOf

@Composable
fun SwapPlayerDialog(
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    viewModel: SwapPlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val errorText = stringResource(R.string.feature_game_swap_error)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SwapPlayerUiEffect.Dismiss -> onDismiss()
            SwapPlayerUiEffect.ShowError -> onError(errorText)
        }
    }
    SwapPlayerContent(state, viewModel::onEvent)
}

@Composable
fun SwapPlayerContent(state: SwapPlayerUiState, onEvent: (SwapPlayerUiEvent) -> Unit) {
    if (state.isLoading) return
    PlayerPickerDialog(
        title = stringResource(R.string.feature_game_swap_title, state.currentName),
        groups = state.groups,
        query = state.query,
        onQueryChanged = { onEvent(SwapPlayerUiEvent.QueryChanged(it)) },
        onPersonPicked = { onEvent(SwapPlayerUiEvent.PersonPicked(it)) },
        noCandidatesText = stringResource(R.string.feature_game_swap_no_candidates),
        cancelText = stringResource(R.string.feature_game_cancel),
        onDismiss = { onEvent(SwapPlayerUiEvent.Dismiss) },
        newEntryText = state.guestName,
        onNewEntryTextChanged = { onEvent(SwapPlayerUiEvent.GuestNameChanged(it)) },
        newEntryLabel = stringResource(R.string.feature_game_guest_player),
        newEntryButtonText = stringResource(R.string.feature_game_swap_guest_action),
        newEntryEnabled = state.guestName.isNotBlank(),
        newEntryIcon = Icons.Default.PersonAdd,
        onConfirmNewEntry = { onEvent(SwapPlayerUiEvent.GuestConfirmed) },
        dividerLabel = stringResource(R.string.feature_game_swap_or_existing),
    )
}

@Preview(showBackground = true)
@Composable
private fun SwapPlayerContentPreview() {
    TichuTheme {
        SwapPlayerContent(
            state = SwapPlayerUiState(
                seat = Seat.B1,
                currentName = "Ben",
                groups = persistentListOf(
                    GroupPlayersUi(
                        id = GroupId("club"),
                        name = "Tuesday Club",
                        players = persistentListOf(
                            MemberCandidateUi(PersonId("anna"), "Anna", isSeated = true, team = Team.A),
                            MemberCandidateUi(PersonId("cleo"), "Cleo", isSeated = false),
                        ),
                    ),
                ),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
