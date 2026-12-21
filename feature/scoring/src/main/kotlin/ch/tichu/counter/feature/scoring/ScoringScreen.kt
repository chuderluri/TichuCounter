package ch.tichu.counter.feature.scoring

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.model.TichuType
import ch.tichu.counter.core.ui.component.HistoryRowUi
import ch.tichu.counter.core.ui.component.Keypad
import ch.tichu.counter.core.ui.component.KeypadKey
import ch.tichu.counter.core.ui.component.RoundHistoryTable
import ch.tichu.counter.core.ui.component.TeamHeader
import ch.tichu.counter.core.ui.component.TichuBadgeUi
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.core.ui.theme.TichuTheme
import ch.tichu.counter.core.ui.theme.TichuThemeDefaults
import ch.tichu.counter.core.ui.util.CollectEffects
import ch.tichu.counter.core.ui.util.signed
import ch.tichu.counter.feature.scoring.R
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoringScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSwap: (GameId, Seat) -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateToScoring: (GameId) -> Unit,
    onBugReport: () -> Unit,
    viewModel: ScoringViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val invalidMessage = stringResource(R.string.feature_scoring_error)
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ScoringUiEffect.ShowInvalidRound -> snackbar.showSnackbar(invalidMessage)
            is ScoringUiEffect.NavigateToSwapDialog -> onNavigateToSwap(effect.gameId, effect.seat)
            is ScoringUiEffect.NavigateToSetup -> onNavigateToSetup()
            is ScoringUiEffect.NavigateToScoring -> onNavigateToScoring(effect.gameId)
            ScoringUiEffect.NavigateHome -> onNavigateHome()
            ScoringUiEffect.NavigateBack -> onNavigateBack()
        }
    }
    BackHandler(enabled = state.status == ScoringStatus.IN_PROGRESS) { onNavigateBack() }
    var showRunningTotals by rememberSaveable { mutableStateOf(true) }
    Scaffold(
        topBar = {
            ScoringTopBar(
                state = state,
                onEvent = viewModel::onEvent,
                onNavigateBack = onNavigateBack,
                onBugReport = onBugReport,
                showRunningTotals = showRunningTotals,
                onToggleRunningTotals = { showRunningTotals = !showRunningTotals },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        ScoringContent(state, viewModel::onEvent, Modifier.padding(padding), showRunningTotals)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScoringTopBar(
    state: ScoringUiState,
    onEvent: (ScoringUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
    onBugReport: () -> Unit,
    showRunningTotals: Boolean,
    onToggleRunningTotals: () -> Unit,
) {
    TopAppBar(
        title = { Text(stringResource(R.string.feature_scoring_round, state.roundNumber)) },
        navigationIcon = {
            IconButton(onClick = onNavigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.feature_scoring_back))
            }
        },
        actions = {
            IconButton(onClick = { onEvent(ScoringUiEvent.Undo) }, enabled = state.canUndo) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.feature_scoring_undo))
            }
            IconButton(onClick = { onEvent(ScoringUiEvent.Redo) }, enabled = state.canRedo) {
                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = stringResource(R.string.feature_scoring_redo))
            }
            TopBarActionsMenu(onBugReport) { close ->
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (showRunningTotals) {
                                    R.string.feature_scoring_hide_totals
                                } else {
                                    R.string.feature_scoring_show_totals
                                },
                            ),
                        )
                    },
                    leadingIcon = if (showRunningTotals) {
                        {
                            Icon(Icons.Default.Check, contentDescription = null)
                        }
                    } else {
                        null
                    },
                    onClick = {
                        close()
                        onToggleRunningTotals()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.feature_scoring_abandon)) },
                    onClick = {
                        close()
                        onEvent(ScoringUiEvent.AbandonGameRequested)
                    },
                )
            }
        },
    )
}

@Composable
fun ScoringContent(
    state: ScoringUiState,
    onEvent: (ScoringUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    showRunningTotals: Boolean = true,
) {
    if (state.status == ScoringStatus.LOADING) return
    var inputVisible by rememberSaveable { mutableStateOf(true) }
    Column(modifier.fillMaxSize()) {
        TeamHeader(
            scoreA = state.scoreA,
            scoreB = state.scoreB,
            labelA = state.teamNameA.ifBlank { null },
            labelB = state.teamNameB.ifBlank { null },
            modifier = Modifier.padding(horizontal = 8.dp),
            winner = state.winner,
        )
        HorizontalDivider()
        RoundHistoryTable(
            rows = state.history,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            showRunningTotals = showRunningTotals,
        )
        if (inputVisible) {
            HorizontalDivider()
            PlayerSection(state, onEvent)
            HorizontalDivider()
            RoundInput(state, onEvent)
            Keypad(
                onKey = { key ->
                    when (key) {
                        is KeypadKey.Digit -> onEvent(ScoringUiEvent.Digit(key.value))
                        KeypadKey.Backspace -> onEvent(ScoringUiEvent.Backspace)
                        KeypadKey.ToggleSign -> onEvent(ScoringUiEvent.ToggleSign)
                        KeypadKey.Confirm -> onEvent(ScoringUiEvent.ConfirmRound)
                    }
                },
                enabled = state.isKeypadEnabled,
                backspaceEnabled = state.status == ScoringStatus.IN_PROGRESS,
                confirmEnabled = state.isConfirmEnabled,
                confirmLabel = stringResource(R.string.feature_scoring_confirm),
                trailingAction = { actionModifier ->
                    Box(actionModifier, contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { inputVisible = false },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.feature_scoring_hide_input),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                },
            )
        } else {
            HorizontalDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Spacer(Modifier.weight(3f))
                Box(
                    Modifier
                        .weight(1f)
                        .height(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = { inputVisible = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.feature_scoring_show_input),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
    if (state.showAbandonConfirmation) AbandonDialog(onEvent)
    if (state.showFinishedDialog) {
        FinishedDialog(state, onEvent, onClose = { inputVisible = false })
    }
    state.tichuEditor?.let { TichuSheet(it, onEvent) }
}

@Composable
private fun PlayerSection(state: ScoringUiState, onEvent: (ScoringUiEvent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(PlayerRowHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TeamPlayerCells(Team.A, state, onEvent, Modifier.weight(1f))
            TeamPlayerCells(Team.B, state, onEvent, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DoubleWinButton(
                team = Team.A,
                selected = state.doubleWin == Team.A,
                enabled = state.doubleWin == null || state.doubleWin == Team.A,
                onClick = { onEvent(ScoringUiEvent.DoubleWin(Team.A)) },
                modifier = Modifier.weight(1f),
            )
            DoubleWinButton(
                team = Team.B,
                selected = state.doubleWin == Team.B,
                enabled = state.doubleWin == null || state.doubleWin == Team.B,
                onClick = { onEvent(ScoringUiEvent.DoubleWin(Team.B)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TeamPlayerCells(
    team: Team,
    state: ScoringUiState,
    onEvent: (ScoringUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Seat.forTeam(team).forEach { seat ->
            val player = state.seat(seat) ?: return@forEach
            PlayerCell(player = player, onEvent = onEvent, modifier = Modifier.weight(1f))
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlayerCell(player: SeatUi, onEvent: (ScoringUiEvent) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(12.dp)
    val outline = TichuThemeDefaults.teamOutline(player.seat.team)
    val tichu = player.tichu
    val fill = when (tichu?.success) {
        true -> TichuThemeDefaults.colors.success.copy(alpha = 0.18f)
        false -> TichuThemeDefaults.colors.failure.copy(alpha = 0.18f)
        null -> Color.Transparent
    }
    val labelColor = when (tichu?.success) {
        true -> TichuThemeDefaults.colors.success
        false -> TichuThemeDefaults.colors.failure
        null -> Color.Unspecified
    }
    val label = tichu?.let { call ->
        val type = stringResource(if (call.type == TichuType.SMALL) R.string.feature_scoring_tichu_short else R.string.feature_scoring_grand_short)
        "$type ${if (call.success) "✓" else "✗"}"
    }
    val tichuStateDescription = when {
        tichu == null -> stringResource(R.string.feature_scoring_a11y_no_call)
        tichu.success -> stringResource(
            if (tichu.type == TichuType.SMALL) R.string.feature_scoring_a11y_small_made else R.string.feature_scoring_a11y_grand_made,
        )
        else -> stringResource(
            if (tichu.type == TichuType.SMALL) R.string.feature_scoring_a11y_small_lost else R.string.feature_scoring_a11y_grand_lost,
        )
    }
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .border(1.dp, outline, shape)
            .background(fill)
            .combinedClickable(
                onClick = { onEvent(ScoringUiEvent.PlayerClicked(player.seat)) },
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEvent(ScoringUiEvent.TichuQuickSetRequested(player.seat))
                },
            )
            .padding(horizontal = 8.dp)
            .semantics { this.stateDescription = tichuStateDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                player.name,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 14.sp),
                fontWeight = FontWeight.Bold,
                color = labelColor,
            )
        }
    }
}

private val PlayerRowHeight = 40.dp

@Composable
private fun DoubleWinButton(
    team: Team,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val teamColor = TichuThemeDefaults.teamColor(team)
    val outline = TichuThemeDefaults.teamOutline(team)
    val label = stringResource(R.string.feature_scoring_double_win)
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(DoubleWinButtonHeight),
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) teamColor else outline),
        colors = if (selected) {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = teamColor,
                contentColor = TichuThemeDefaults.onTeamColor(team),
            )
        } else {
            ButtonDefaults.filledTonalButtonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        },
    ) {
        Text(if (selected) "✓ $label" else label, maxLines = 1)
    }
}

private val DoubleWinButtonHeight = 40.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TichuSheet(editor: TichuEditorUi, onEvent: (ScoringUiEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(ScoringUiEvent.TichuEditorDismissed) }) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    editor.name,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 48.dp),
                    style = MaterialTheme.typography.titleLarge,
                    color = TichuThemeDefaults.teamColor(editor.seat.team),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FilledTonalIconButton(
                    onClick = { onEvent(ScoringUiEvent.SwapPlayerRequested(editor.seat)) },
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        contentDescription = stringResource(R.string.feature_scoring_swap_player),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            TichuTable(editor, onEvent)
            TextButton(
                onClick = { onEvent(ScoringUiEvent.TichuOptionSelected(editor.seat, null)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.feature_scoring_no_call))
            }
        }
    }
}

@Composable
private fun TichuTable(editor: TichuEditorUi, onEvent: (ScoringUiEvent) -> Unit) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, outline),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TichuHeaderHeight)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(TICHU_LABEL_WEIGHT))
                TichuColumnHeader(
                    label = stringResource(R.string.feature_scoring_tichu_made_col),
                    color = TichuThemeDefaults.colors.success,
                    modifier = Modifier.weight(1f),
                )
                TichuColumnHeader(
                    label = stringResource(R.string.feature_scoring_tichu_lost_col),
                    color = TichuThemeDefaults.colors.failure,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = outline)
            TichuMatrixRow(
                label = stringResource(R.string.feature_scoring_small_tichu),
                type = TichuType.SMALL,
                value = editor.smallValue,
                current = editor.current,
                madeAllowed = editor.madeAllowed,
                seat = editor.seat,
                onEvent = onEvent,
            )
            HorizontalDivider(color = outline)
            TichuMatrixRow(
                label = stringResource(R.string.feature_scoring_grand_tichu),
                type = TichuType.GRAND,
                value = editor.grandValue,
                current = editor.current,
                madeAllowed = editor.madeAllowed,
                seat = editor.seat,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun TichuColumnHeader(label: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        label,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun TichuMatrixRow(
    label: String,
    type: TichuType,
    value: Int,
    current: DraftTichu?,
    madeAllowed: Boolean,
    seat: Seat,
    onEvent: (ScoringUiEvent) -> Unit,
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(TichuRowHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            modifier = Modifier
                .weight(TICHU_LABEL_WEIGHT)
                .padding(horizontal = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 2,
        )
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(outline),
        )
        TichuCell(
            type = type,
            value = value,
            success = true,
            current = current,
            enabled = madeAllowed,
            seat = seat,
            onEvent = onEvent,
        )
        Box(
            Modifier
                .fillMaxHeight()
                .width(1.dp)
                .background(outline),
        )
        TichuCell(
            type = type,
            value = value,
            success = false,
            current = current,
            enabled = true,
            seat = seat,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun RowScope.TichuCell(
    type: TichuType,
    value: Int,
    success: Boolean,
    current: DraftTichu?,
    enabled: Boolean,
    seat: Seat,
    onEvent: (ScoringUiEvent) -> Unit,
) {
    val option = DraftTichu(type, success)
    val selected = current == option
    val tone = if (success) TichuThemeDefaults.colors.success else TichuThemeDefaults.colors.failure
    val fill = when {
        selected -> tone.copy(alpha = 0.22f)
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val content = if (enabled) tone else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val amount = if (success) value else -value
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(fill)
            .then(if (selected) Modifier.border(2.dp, tone) else Modifier)
            .clickable(enabled = enabled) {
                onEvent(ScoringUiEvent.TichuOptionSelected(seat, if (selected) null else option))
            }
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            amount.signed(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = content,
        )
    }
}

private const val TICHU_LABEL_WEIGHT = 1.2f
private val TichuHeaderHeight = 34.dp
private val TichuRowHeight = 60.dp

@Composable
private fun RoundInput(state: ScoringUiState, onEvent: (ScoringUiEvent) -> Unit) {
    val colors = TichuThemeDefaults.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScoreInputCell(
            value = state.enteredA,
            bonus = state.bonusA,
            active = state.activeTeam == Team.A,
            keypadEnabled = state.isKeypadEnabled,
            color = colors.teamA,
            modifier = Modifier.weight(1f),
            onClick = { onEvent(ScoringUiEvent.SwitchTeam(Team.A)) },
        )
        Text(":", style = MaterialTheme.typography.titleLarge)
        ScoreInputCell(
            value = state.enteredB,
            bonus = state.bonusB,
            active = state.activeTeam == Team.B,
            keypadEnabled = state.isKeypadEnabled,
            color = colors.teamB,
            modifier = Modifier.weight(1f),
            onClick = { onEvent(ScoringUiEvent.SwitchTeam(Team.B)) },
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ScoreInputCell(
    value: String,
    bonus: Int,
    active: Boolean,
    keypadEnabled: Boolean,
    color: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val showCursor = active && keypadEnabled
    val transition = rememberInfiniteTransition(label = "cursor")
    val cursorAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "cursorAlpha",
    )
    val cursorHeight = with(LocalDensity.current) { MaterialTheme.typography.titleLarge.lineHeight.toDp() }
    Box(
        modifier = modifier.combinedClickable(onClick = onClick, onLongClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            border = androidx.compose.foundation.BorderStroke(if (active) 2.dp else 1.dp, color),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color.Transparent),
        ) {
            Row(
                modifier = Modifier
                    .widthIn(min = ScoreFieldMinWidth)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (!showCursor) {
                    Text(
                        value.ifBlank { "—" },
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    if (value.isNotBlank()) {
                        Text(value, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.width(2.dp))
                    }
                    Box(
                        Modifier
                            .width(2.dp)
                            .height(cursorHeight)
                            .background(color.copy(alpha = cursorAlpha)),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(BonusSlotWidth),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (bonus != 0) {
                Text(
                    bonus.signed(),
                    color = if (bonus > 0) TichuThemeDefaults.colors.success else TichuThemeDefaults.colors.failure,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

private val ScoreFieldMinWidth = 64.dp
private val BonusSlotWidth = 40.dp

@Composable
private fun AbandonDialog(onEvent: (ScoringUiEvent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onEvent(ScoringUiEvent.AbandonDismissed) },
        title = { Text(stringResource(R.string.feature_scoring_abandon_title)) },
        confirmButton = {
            TextButton(onClick = { onEvent(ScoringUiEvent.AbandonGameConfirmed) }) {
                Text(stringResource(R.string.feature_scoring_abandon_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ScoringUiEvent.AbandonDismissed) }) {
                Text(stringResource(R.string.feature_scoring_cancel))
            }
        },
    )
}

@Composable
private fun FinishedDialog(state: ScoringUiState, onEvent: (ScoringUiEvent) -> Unit, onClose: () -> Unit) {
    val title = when (state.winner) {
        Team.A -> stringResource(R.string.feature_scoring_finished_title_a)
        else -> stringResource(R.string.feature_scoring_finished_title_b)
    }
    val winnerSeats = state.winner?.let { Seat.forTeam(it) }.orEmpty()
    val winners = winnerSeats.mapNotNull { state.seat(it)?.name }.joinToString(" · ")
    AlertDialog(
        onDismissRequest = { onEvent(ScoringUiEvent.FinishedDialogDismissed) },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(title.uppercase(), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                if (winners.isNotEmpty()) Text(winners, style = MaterialTheme.typography.bodyLarge)
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (state.winner == Team.A) Text("🏆", style = MaterialTheme.typography.headlineMedium)
                    Text(state.scoreA.toString(), style = MaterialTheme.typography.headlineLarge, fontWeight = if (state.winner == Team.A) FontWeight.Bold else FontWeight.Normal)
                    Text(" : ", style = MaterialTheme.typography.headlineMedium)
                    Text(state.scoreB.toString(), style = MaterialTheme.typography.headlineLarge, fontWeight = if (state.winner == Team.B) FontWeight.Bold else FontWeight.Normal)
                    if (state.winner == Team.B) Text("🏆", style = MaterialTheme.typography.headlineMedium)
                }
                Text(stringResource(R.string.feature_scoring_rounds_duration, state.roundNumber - 1, state.durationMinutes))
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    onClick = { onEvent(ScoringUiEvent.NewGameClicked) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.feature_scoring_new_game))
                }
                TextButton(
                    onClick = {
                        onClose()
                        onEvent(ScoringUiEvent.FinishedDialogDismissed)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.feature_scoring_close))
                }
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun ScoringContentPreview() {
    TichuTheme {
        ScoringContent(
            state = ScoringUiState(
                status = ScoringStatus.IN_PROGRESS,
                scoreA = 220,
                scoreB = 80,
                roundNumber = 3,
                teamNameA = "Sparrows",
                teamNameB = "Falcons",
                seats = persistentListOf(
                    SeatUi(Seat.A1, "Anna", isGuest = false, tichu = DraftTichu(TichuType.SMALL, success = true)),
                    SeatUi(Seat.A2, "Cleo", isGuest = false),
                    SeatUi(Seat.B1, "Ben", isGuest = false),
                    SeatUi(Seat.B2, "Dan", isGuest = false),
                ),
                history = persistentListOf(
                    HistoryRowUi.Round(1, 60, 40, 60, 40, persistentListOf(), persistentListOf(), null),
                    HistoryRowUi.Round(
                        2,
                        160,
                        40,
                        220,
                        80,
                        persistentListOf(TichuBadgeUi(TichuType.SMALL, success = true)),
                        persistentListOf(),
                        null,
                    ),
                ),
                enteredA = "60",
                activeTeam = Team.A,
                canUndo = true,
            ),
            onEvent = {},
        )
    }
}
