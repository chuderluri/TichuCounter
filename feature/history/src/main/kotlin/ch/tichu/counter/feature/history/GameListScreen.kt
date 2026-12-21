package ch.tichu.counter.feature.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.GameStatus
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.EmptyState
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupSelectorBar
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.core.ui.theme.TichuTheme
import ch.tichu.counter.core.ui.theme.TichuThemeDefaults
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.core.ui.util.relativeDateText
import ch.tichu.counter.feature.history.R
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameListScreen(
    onNavigateToDetail: (GameId) -> Unit,
    onBugReport: () -> Unit,
    viewModel: GameListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is GameListUiEffect.NavigateToDetail -> onNavigateToDetail(effect.gameId)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.feature_history_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                },
                actions = {
                    TopBarActionsMenu(onBugReport) { close ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (state.showAbandoned) {
                                            R.string.feature_history_hide_abandoned
                                        } else {
                                            R.string.feature_history_show_abandoned
                                        },
                                    ),
                                )
                            },
                            leadingIcon = if (state.showAbandoned) {
                                {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }
                            } else {
                                null
                            },
                            onClick = {
                                close()
                                viewModel.onEvent(GameListUiEvent.ToggleAbandoned)
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        GameListContent(state, viewModel::onEvent, Modifier.padding(padding))
    }
}

@Composable
fun GameListContent(state: GameListUiState, onEvent: (GameListUiEvent) -> Unit, modifier: Modifier = Modifier) {
    if (state.isLoading) return
    Column(modifier.fillMaxSize()) {
        GroupSelectorBar(
            groupName = state.groupName,
            groups = state.groups,
            onGroupSelected = { onEvent(GameListUiEvent.GroupSelected(it)) },
            modifier = Modifier.padding(16.dp),
        )
        if (state.games.isEmpty()) {
            EmptyState(
                icon = Icons.Default.History,
                title = stringResource(R.string.feature_history_empty_title),
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameStatus.entries.forEach { status ->
                    val games = state.games.filter { it.status == status }
                    if (games.isNotEmpty()) {
                        item(key = "header-$status") {
                            SectionHeader(status, games.size)
                        }
                        items(games, key = { it.id.value }) { game ->
                            SwipeableGameRow(
                                game = game,
                                isDeletePending = state.pendingDelete?.id == game.id,
                                onClick = { onEvent(GameListUiEvent.GameClicked(game.id)) },
                                onDelete = { onEvent(GameListUiEvent.DeleteRequested(game)) },
                            )
                        }
                    }
                }
            }
        }
    }
    if (state.pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { onEvent(GameListUiEvent.DeleteDismissed) },
            title = { Text(stringResource(R.string.feature_history_delete_title)) },
            confirmButton = {
                TextButton(onClick = { onEvent(GameListUiEvent.DeleteConfirmed) }) {
                    Text(stringResource(R.string.feature_history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(GameListUiEvent.DeleteDismissed) }) {
                    Text(stringResource(R.string.feature_history_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(status: GameStatus, count: Int) {
    Text(
        text = stringResource(status.titleRes()).uppercase() + " · " + count,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableGameRow(
    game: GameListRowUi,
    isDeletePending: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val pending by rememberUpdatedState(isDeletePending)
    val requestDelete by rememberUpdatedState(onDelete)
    // Vetoing every value change snaps the row back; only the confirm dialog deletes the game.
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled && !pending) {
                requestDelete()
            }
            false
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = { DeleteSwipeBackground(dismissState.dismissDirection) },
    ) {
        GameRow(game = game, onClick = onClick, onLongClick = onDelete)
    }
}

@Composable
private fun DeleteSwipeBackground(direction: SwipeToDismissBoxValue) {
    val label = stringResource(R.string.feature_history_delete_confirm)
    val contentColor = MaterialTheme.colorScheme.onErrorContainer
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.errorContainer),
        contentAlignment = Alignment.CenterEnd,
    ) {
        if (direction == SwipeToDismissBoxValue.EndToStart) {
            Row(
                modifier = Modifier.padding(end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = contentColor,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameRow(game: GameListRowUi, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val winner = game.winner

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            },
        ),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamColumn(
                    team = Team.A,
                    members = game.teamA,
                    isWinner = winner == Team.A,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${game.scoreA} : ${game.scoreB}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TeamColumn(
                    team = Team.B,
                    members = game.teamB,
                    isWinner = winner == Team.B,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = pluralStringResource(R.plurals.feature_history_rounds, game.roundCount, game.roundCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = game.updatedAt.relativeDateText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TeamColumn(
    team: Team,
    members: ImmutableList<GameMemberUi>,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    val color = TichuThemeDefaults.teamColor(team)
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (textAlign == TextAlign.End) Arrangement.End else Arrangement.Start,
    ) {
        if (isWinner && textAlign == TextAlign.End) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { WinnerTrophy(team) }
        }
        Column(
            modifier = Modifier.width(IntrinsicSize.Max),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            members.forEach { member ->
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = if (member.isGuest) FontStyle.Italic else FontStyle.Normal,
                    color = color,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (isWinner && textAlign == TextAlign.Start) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { WinnerTrophy(team) }
        }
    }
}

@Composable
private fun WinnerTrophy(team: Team) {
    val description = stringResource(
        if (team == Team.A) R.string.feature_history_winner_a else R.string.feature_history_winner_b,
    )
    Text(
        text = "🏆",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.semantics { contentDescription = description },
    )
}

private fun GameStatus.titleRes(): Int = when (this) {
    GameStatus.IN_PROGRESS -> R.string.feature_history_finished
    GameStatus.FINISHED -> R.string.feature_history_finished
    GameStatus.ABANDONED -> R.string.feature_history_abandoned
}

@Preview(showBackground = true)
@Composable
private fun GameListContentPreview() {
    TichuTheme {
        GameListContent(
            state = GameListUiState(
                groupName = "Tuesday Club",
                groups = persistentListOf(GroupOption(GroupId("club"), "Tuesday Club", isActive = true)),
                games = persistentListOf(
                    GameListRowUi(
                        id = GameId("game"),
                        status = GameStatus.FINISHED,
                        scoreA = 1030,
                        scoreB = 70,
                        winner = Team.A,
                        teamA = persistentListOf(GameMemberUi("Anna", isGuest = false), GameMemberUi("Cleo", isGuest = false)),
                        teamB = persistentListOf(GameMemberUi("Ben", isGuest = false), GameMemberUi("Dan", isGuest = false)),
                        roundCount = 8,
                        updatedAt = Instant.fromEpochMilliseconds(0),
                    ),
                ),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
