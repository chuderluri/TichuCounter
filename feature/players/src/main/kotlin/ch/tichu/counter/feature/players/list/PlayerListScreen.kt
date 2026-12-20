package ch.tichu.counter.feature.players.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.ui.component.EmptyState
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupSelectorBar
import ch.tichu.counter.core.ui.component.PlayerPickerDialog
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.core.ui.theme.TichuTheme
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.feature.players.R
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerListScreen(
    onNavigateToEdit: (PersonId) -> Unit,
    onNavigateToGroupCreate: () -> Unit,
    onNavigateToGroupEdit: (GroupId) -> Unit,
    onBugReport: () -> Unit,
    viewModel: PlayerListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PlayerListUiEffect.NavigateToEdit -> onNavigateToEdit(effect.personId)
            PlayerListUiEffect.OpenGroupCreate -> onNavigateToGroupCreate()
            is PlayerListUiEffect.OpenGroupEdit -> onNavigateToGroupEdit(effect.groupId)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.feature_players_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                actions = {
                    TextButton(onClick = { viewModel.onEvent(PlayerListUiEvent.CreateGroupClicked) }) {
                        Text(stringResource(R.string.feature_players_new_group))
                    }
                    TopBarActionsMenu(onBugReport) { close ->
                        if (state.archivedCount > 0) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (state.showArchived) {
                                            stringResource(R.string.feature_players_hide_archived)
                                        } else {
                                            stringResource(R.string.feature_players_show_archived, state.archivedCount)
                                        },
                                    )
                                },
                                leadingIcon = if (state.showArchived) {
                                    {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    close()
                                    viewModel.onEvent(PlayerListUiEvent.ToggleArchived)
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (state.groupName != null && !state.isLoading) {
                FloatingActionButton(onClick = { viewModel.onEvent(PlayerListUiEvent.AddClicked) }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.feature_players_add))
                }
            }
        },
    ) { padding ->
        PlayerListContent(
            state = state,
            onEvent = viewModel::onEvent,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
fun PlayerListContent(
    state: PlayerListUiState,
    onEvent: (PlayerListUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return
    if (state.groupName == null) {
        Column(modifier.fillMaxSize()) {
            GroupSelectorBar(
                groupName = state.groupName,
                groups = state.groups,
                onGroupSelected = { onEvent(PlayerListUiEvent.GroupSelected(it)) },
                modifier = Modifier.padding(16.dp),
            )
            EmptyState(
                icon = Icons.Default.Group,
                title = stringResource(R.string.feature_players_no_group_title),
                description = stringResource(R.string.feature_players_no_group_description),
                modifier = Modifier.weight(1f),
                action = {
                    Button(onClick = { onEvent(PlayerListUiEvent.CreateGroupClicked) }) {
                        Text(stringResource(R.string.feature_players_create_group))
                    }
                },
            )
        }
        return
    }
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GroupSelectorBar(
                groupName = state.groupName,
                groups = state.groups,
                onGroupSelected = { onEvent(PlayerListUiEvent.GroupSelected(it)) },
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(
                onClick = { onEvent(PlayerListUiEvent.EditGroupClicked) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.feature_players_edit_group))
            }
        }
        if (state.players.isEmpty()) {
            EmptyState(
                icon = Icons.Default.Group,
                title = stringResource(R.string.feature_players_empty_title),
                description = stringResource(R.string.feature_players_empty_description),
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.players, key = { it.id.value }) { player ->
                    PlayerRow(player, onClick = { onEvent(PlayerListUiEvent.PlayerClicked(player.id)) })
                }
            }
        }
    }
    if (state.showAddDialog) {
        AddPlayerDialog(state, onEvent)
    }
}

@Composable
private fun AddPlayerDialog(state: PlayerListUiState, onEvent: (PlayerListUiEvent) -> Unit) {
    PlayerPickerDialog(
        title = stringResource(R.string.feature_players_add_dialog_title),
        groups = state.candidateGroups,
        query = state.candidateQuery,
        onQueryChanged = { onEvent(PlayerListUiEvent.CandidateQueryChanged(it)) },
        onPersonPicked = { onEvent(PlayerListUiEvent.ExistingPlayerPicked(it)) },
        noCandidatesText = stringResource(R.string.feature_players_no_other_players),
        cancelText = stringResource(R.string.feature_players_cancel),
        onDismiss = { onEvent(PlayerListUiEvent.AddDialogDismissed) },
        newEntryText = state.newPlayerName,
        onNewEntryTextChanged = { onEvent(PlayerListUiEvent.NewPlayerNameChanged(it)) },
        newEntryLabel = stringResource(R.string.feature_players_new_player),
        newEntryButtonText = stringResource(R.string.feature_players_add_new_player),
        newEntryErrorText = if (state.newPlayerNameError) {
            stringResource(R.string.feature_players_name_error)
        } else {
            null
        },
        newEntryEnabled = state.newPlayerName.isNotBlank(),
        onConfirmNewEntry = { onEvent(PlayerListUiEvent.ConfirmNewPlayer) },
        dividerLabel = stringResource(R.string.feature_players_or_existing),
    )
}

@Composable
private fun PlayerRow(player: PlayerRowUi, onClick: () -> Unit) {
    val supporting = buildString {
        append(stringResource(R.string.feature_players_games_played, player.gamesPlayed))
        if (player.isArchived) append(" · ").append(stringResource(R.string.feature_players_archived_label))
    }
    ListItem(
        headlineContent = { Text(player.name) },
        supportingContent = { Text(supporting) },
        trailingContent = if (player.isInCurrentGame) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.SportsEsports,
                        contentDescription = stringResource(R.string.feature_players_in_game),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        } else {
            null
        },
        modifier = Modifier
            .clickable(onClick = onClick)
            .alpha(if (player.isArchived) 0.5f else 1f),
    )
}

@Preview(showBackground = true)
@Composable
private fun PlayerListContentPreview() {
    TichuTheme {
        PlayerListContent(
            state = PlayerListUiState(
                groupId = GroupId("club"),
                groupName = "Tuesday Club",
                groups = persistentListOf(GroupOption(GroupId("club"), "Tuesday Club", isActive = true)),
                players = persistentListOf(
                    PlayerRowUi(PersonId("anna"), "Anna", gamesPlayed = 12, isArchived = false, isInCurrentGame = false),
                    PlayerRowUi(PersonId("ben"), "Ben", gamesPlayed = 9, isArchived = false, isInCurrentGame = true),
                    PlayerRowUi(PersonId("eva"), "Eva", gamesPlayed = 0, isArchived = true, isInCurrentGame = false),
                ),
                archivedCount = 1,
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
