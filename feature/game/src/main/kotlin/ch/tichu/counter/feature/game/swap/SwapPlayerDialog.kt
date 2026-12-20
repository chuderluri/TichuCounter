package ch.tichu.counter.feature.game.swap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.feature.game.R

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwapPlayerContent(state: SwapPlayerUiState, onEvent: (SwapPlayerUiEvent) -> Unit) {
    val teamLabel = stringResource(if (state.seat.team == Team.A) R.string.feature_game_team_a else R.string.feature_game_team_b)
    var searchExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { onEvent(SwapPlayerUiEvent.Dismiss) },
        title = { Text(stringResource(R.string.feature_game_swap_title, state.currentName, teamLabel)) },
        text = {
            if (state.isLoading) return@AlertDialog
            Column(Modifier.fillMaxWidth()) {
                if (state.showGuestField) {
                    OutlinedTextField(
                        value = state.guestName,
                        onValueChange = { onEvent(SwapPlayerUiEvent.GuestNameChanged(it)) },
                        label = { Text(stringResource(R.string.feature_game_guest_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            if (searchExpanded) {
                                onEvent(SwapPlayerUiEvent.QueryChanged(""))
                                searchExpanded = false
                            } else {
                                searchExpanded = true
                            }
                        },
                    ) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.feature_game_swap_search))
                    }
                }
                if (searchExpanded || state.query.isNotBlank()) {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = { onEvent(SwapPlayerUiEvent.QueryChanged(it)) },
                        placeholder = { Text(stringResource(R.string.feature_game_swap_search)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        state.candidates.forEach { candidate ->
                            TextButton(
                                onClick = { onEvent(SwapPlayerUiEvent.PersonPicked(candidate.id)) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text(candidate.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    TextButton(
                        onClick = { onEvent(SwapPlayerUiEvent.GuestClicked) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(stringResource(R.string.feature_game_guest_player), fontStyle = FontStyle.Italic)
                    }
                }
            }
        },
        confirmButton = {
            if (state.showGuestField) {
                TextButton(onClick = { onEvent(SwapPlayerUiEvent.GuestConfirmed) }) {
                    Text(stringResource(R.string.feature_game_ok))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(SwapPlayerUiEvent.Dismiss) }) { Text(stringResource(R.string.feature_game_cancel)) }
        },
    )
}
