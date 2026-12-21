package ch.tichu.counter.feature.game.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.component.GroupOption
import ch.tichu.counter.core.ui.component.GroupPlayersUi
import ch.tichu.counter.core.ui.component.GroupedPlayerPicker
import ch.tichu.counter.core.ui.component.MemberCandidateUi
import ch.tichu.counter.core.ui.component.TeamColumnDivider
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.core.ui.theme.TichuTheme
import ch.tichu.counter.core.ui.theme.TichuThemeDefaults
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.feature.game.R
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSetupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToScoring: (GameId) -> Unit,
    onBugReport: () -> Unit,
    viewModel: GameSetupViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val startError = stringResource(R.string.feature_game_start_error)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is GameSetupUiEffect.NavigateToScoring -> onNavigateToScoring(effect.gameId)
            GameSetupUiEffect.ShowStartError -> snackbar.showSnackbar(startError)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_game_setup_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.feature_game_back))
                    }
                },
                actions = {
                    TopBarActionsMenu(onBugReport)
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        GameSetupContent(state, viewModel::onEvent, Modifier.padding(padding))
    }
}

@Composable
fun GameSetupContent(
    state: GameSetupUiState,
    onEvent: (GameSetupUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) return
    var editingTeam by remember { mutableStateOf<Team?>(null) }
    var editingGuestSeat by remember { mutableStateOf<Seat?>(null) }
    var playerSearchExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxSize()) {
        SlotsSection(
            state = state,
            onEvent = onEvent,
            onEditTeam = { team -> editingTeam = team },
            onEditGuest = { seat -> editingGuestSeat = seat },
        )
        HorizontalDivider()
        if (state.groupOptions.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.feature_game_select_player),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (playerSearchExpanded) {
                            onEvent(GameSetupUiEvent.QueryChanged(""))
                            playerSearchExpanded = false
                        } else {
                            playerSearchExpanded = true
                        }
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(R.string.feature_game_search_player),
                    )
                }
            }
        }
        GroupChipsRow(state, onEvent)
        GroupedPlayerPicker(
            groups = state.groups,
            query = state.query,
            onQueryChanged = { onEvent(GameSetupUiEvent.QueryChanged(it)) },
            onPersonPicked = { onEvent(GameSetupUiEvent.PersonPicked(it)) },
            modifier = Modifier.weight(1f),
            searchExpanded = playerSearchExpanded,
        )
        BottomBar(state, onEvent)
    }
    editingTeam?.let { team ->
        val initial = when (team) {
            Team.A -> state.teamNameA.ifBlank { stringResource(R.string.feature_game_team_a) }
            Team.B -> state.teamNameB.ifBlank { stringResource(R.string.feature_game_team_b) }
        }
        TeamNameDialog(
            team = team,
            initialName = initial,
            onDismiss = { editingTeam = null },
            onConfirm = { name ->
                onEvent(GameSetupUiEvent.TeamNameChanged(team, name))
                editingTeam = null
            },
        )
    }
    editingGuestSeat?.let { seat ->
        val slot = state.slots[seat]
        val initial = (slot as? SlotUi.Guest)?.name ?: SeatOccupant.defaultGuestName(seat)
        GuestNameDialog(
            seat = seat,
            initialName = initial,
            onDismiss = { editingGuestSeat = null },
            onConfirm = { name ->
                onEvent(GameSetupUiEvent.GuestRenamed(seat, name))
                editingGuestSeat = null
            },
        )
    }
}

@Composable
private fun SlotsSection(
    state: GameSetupUiState,
    onEvent: (GameSetupUiEvent) -> Unit,
    onEditTeam: (Team) -> Unit,
    onEditGuest: (Seat) -> Unit,
) {
    val colors = TichuThemeDefaults.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 12.dp),
    ) {
        TeamColumn(
            team = Team.A,
            label = state.teamNameA.ifBlank { stringResource(R.string.feature_game_team_a) },
            color = colors.teamA,
            state = state,
            onEvent = onEvent,
            onEditTeam = { onEditTeam(Team.A) },
            onEditGuest = onEditGuest,
            modifier = Modifier.weight(1f),
        )
        TeamColumnDivider(Modifier.fillMaxHeight())
        Box(Modifier.width(8.dp))
        TeamColumnDivider(Modifier.fillMaxHeight())
        TeamColumn(
            team = Team.B,
            label = state.teamNameB.ifBlank { stringResource(R.string.feature_game_team_b) },
            color = colors.teamB,
            state = state,
            onEvent = onEvent,
            onEditTeam = { onEditTeam(Team.B) },
            onEditGuest = onEditGuest,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TeamColumn(
    team: Team,
    label: String,
    color: Color,
    state: GameSetupUiState,
    onEvent: (GameSetupUiEvent) -> Unit,
    onEditTeam: () -> Unit,
    onEditGuest: (Seat) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onEditTeam, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(R.string.feature_game_edit_team),
                    tint = color,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Seat.forTeam(team).forEach { seat ->
            val slot = state.slots[seat] ?: SlotUi.Guest(SeatOccupant.defaultGuestName(seat), isAuto = true)
            SlotCard(
                seat = seat,
                slot = slot,
                selected = state.selectedSeat == seat,
                teamColor = color,
                onEvent = onEvent,
                onEditGuest = { onEditGuest(seat) },
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SlotCard(
    seat: Seat,
    slot: SlotUi,
    selected: Boolean,
    teamColor: Color,
    onEvent: (GameSetupUiEvent) -> Unit,
    onEditGuest: () -> Unit,
) {
    val border = when {
        selected -> BorderStroke(2.dp, teamColor)
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }
    val isGuest = slot is SlotUi.Guest
    OutlinedCard(
        onClick = { onEvent(GameSetupUiEvent.SeatSelected(seat)) },
        border = border,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .padding(start = 12.dp, end = 2.dp)
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                slot.name,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = if (isGuest) FontStyle.Italic else FontStyle.Normal,
                color = if (slot is SlotUi.Guest) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isGuest) {
                IconButton(onClick = onEditGuest, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.feature_game_rename_guest),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (slot !is SlotUi.Guest || !slot.isAuto) {
                IconButton(onClick = { onEvent(GameSetupUiEvent.ClearSeat(seat)) }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = stringResource(R.string.feature_game_clear_slot),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(state: GameSetupUiState, onEvent: (GameSetupUiEvent) -> Unit) {
    Column {
        HorizontalDivider()
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.feature_game_target_score), modifier = Modifier.weight(1f))
            TargetScoreDropdown(state, onEvent)
        }
        HorizontalDivider()
        Box(Modifier.padding(16.dp)) {
            Button(
                onClick = { onEvent(GameSetupUiEvent.StartGame) },
                enabled = state.canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.feature_game_start_game).uppercase(), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun GroupChipsRow(state: GameSetupUiState, onEvent: (GameSetupUiEvent) -> Unit) {
    if (state.groupOptions.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GroupChip(
            label = stringResource(R.string.feature_game_show_all_players),
            selected = state.showAllPlayers,
            onClick = { if (!state.showAllPlayers) onEvent(GameSetupUiEvent.ShowAllPlayersToggled) },
        )
        state.groupOptions.forEach { option ->
            val selected = !state.showAllPlayers && option.id == state.groupId
            GroupChip(
                label = option.name,
                selected = selected,
                onClick = {
                    when {
                        selected -> Unit
                        state.showAllPlayers && option.id == state.groupId ->
                            onEvent(GameSetupUiEvent.ShowAllPlayersToggled)
                        else -> onEvent(GameSetupUiEvent.GroupSelected(option.id))
                    }
                },
            )
        }
    }
}

@Composable
private fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun TargetScoreDropdown(state: GameSetupUiState, onEvent: (GameSetupUiEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(state.targetScore.toString())
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.targetScoreOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.toString()) },
                    onClick = {
                        expanded = false
                        onEvent(GameSetupUiEvent.TargetScoreChanged(option))
                    },
                )
            }
        }
    }
}

@Composable
private fun TeamNameDialog(
    team: Team,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(team) { mutableStateOf(initialName) }
    val teamLabel = stringResource(if (team == Team.A) R.string.feature_game_team_a else R.string.feature_game_team_b)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_game_team_name)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(teamLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.feature_game_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_game_cancel)) }
        },
    )
}

@Composable
private fun GuestNameDialog(
    seat: Seat,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember(seat) { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_game_rename_guest)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.feature_game_guest_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.feature_game_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_game_cancel)) }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun GameSetupContentPreview() {
    TichuTheme {
        GameSetupContent(
            state = GameSetupUiState(
                groupId = GroupId("club"),
                groupName = "Tuesday Club",
                groupOptions = persistentListOf(
                    GroupOption(id = GroupId("club"), name = "Tuesday Club", isActive = true),
                ),
                groups = persistentListOf(
                    GroupPlayersUi(
                        id = GroupId("club"),
                        name = "Tuesday Club",
                        players = persistentListOf(
                            MemberCandidateUi(PersonId("anna"), "Anna", isSeated = true, team = Team.A),
                            MemberCandidateUi(PersonId("ben"), "Ben", isSeated = true, team = Team.B),
                            MemberCandidateUi(PersonId("cleo"), "Cleo", isSeated = false),
                        ),
                    ),
                ),
                slots = persistentMapOf(
                    Seat.A1 to SlotUi.Person(PersonId("anna"), "Anna"),
                    Seat.B1 to SlotUi.Guest("Guest 3", isAuto = true),
                    Seat.A2 to SlotUi.Guest("Guest 2", isAuto = true),
                    Seat.B2 to SlotUi.Person(PersonId("ben"), "Ben"),
                ),
                isLoading = false,
            ),
            onEvent = {},
        )
    }
}
