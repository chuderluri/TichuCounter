package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.model.TichuType
import ch.tichu.counter.core.ui.R
import ch.tichu.counter.core.ui.theme.TichuThemeDefaults
import ch.tichu.counter.core.ui.util.signed
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

@Immutable
data class TichuBadgeUi(val type: TichuType, val success: Boolean)

@Immutable
sealed interface HistoryRowUi {
    val key: String

    @Immutable
    data class Round(
        val roundNumber: Int,
        val totalA: Int,
        val totalB: Int,
        val runningA: Int,
        val runningB: Int,
        val badgesA: ImmutableList<TichuBadgeUi>,
        val badgesB: ImmutableList<TichuBadgeUi>,
        val doubleWin: Team?,
    ) : HistoryRowUi {
        override val key: String get() = "round-$roundNumber"
    }

    @Immutable
    data class Swap(
        val index: Int,
        val teamA: Entry? = null,
        val teamB: Entry? = null,
    ) : HistoryRowUi {
        override val key: String get() = "swap-$index"

        @Immutable
        data class Entry(
            val seat: Seat,
            val previousName: String,
            val nextName: String,
            val previousIsGuest: Boolean,
            val nextIsGuest: Boolean,
        )
    }
}

val RoundColumnWidth = 28.dp

@Composable
fun TeamColumnDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
fun TeamHeader(
    scoreA: Int,
    scoreB: Int,
    modifier: Modifier = Modifier,
    labelA: String? = null,
    labelB: String? = null,
    winner: Team? = null,
) {
    val colors = TichuThemeDefaults.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        TeamHeaderCell(labelA ?: stringResource(R.string.core_ui_team_a), scoreA, colors.teamA, winner == Team.A, Modifier.weight(1f))
        TeamColumnDivider()
        Box(Modifier.width(RoundColumnWidth))
        TeamColumnDivider()
        TeamHeaderCell(labelB ?: stringResource(R.string.core_ui_team_b), scoreB, colors.teamB, winner == Team.B, Modifier.weight(1f))
    }
}

@Composable
private fun TeamHeaderCell(label: String, score: Int, color: Color, isWinner: Boolean, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (isWinner) "\uD83C\uDFC6 $label" else label,
            style = MaterialTheme.typography.titleLarge,
            color = color,
        )
        Text(
            text = score.toString(),
            style = MaterialTheme.typography.displayLarge.copy(lineHeight = 48.sp),
            color = color,
            fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Bold,
        )
    }
}

@Composable
fun RoundHistoryTable(
    rows: ImmutableList<HistoryRowUi>,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    autoScrollToEnd: Boolean = true,
    showRunningTotals: Boolean = true,
) {
    LaunchedEffect(rows.size, autoScrollToEnd) {
        if (autoScrollToEnd && rows.isNotEmpty()) listState.animateScrollToItem(rows.lastIndex)
    }
    LazyColumn(modifier = modifier, state = listState) {
        items(rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is HistoryRowUi.Round -> RoundRow(row, showRunningTotals)
                is HistoryRowUi.Swap -> SwapRow(row)
            }
        }
    }
}

@Composable
private fun RoundRow(row: HistoryRowUi.Round, showRunningTotals: Boolean) {
    val showRunning = showRunningTotals && row.roundNumber > 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        TeamCell(
            total = row.totalA,
            running = row.runningA,
            showRunningTotals = showRunning,
            badges = row.badgesA,
            doubleWin = row.doubleWin == Team.A,
            alignBadgesStart = true,
            modifier = Modifier.weight(1f),
        )
        TeamColumnDivider()
        Box(
            Modifier
                .width(RoundColumnWidth)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                row.roundNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TeamColumnDivider()
        TeamCell(
            total = row.totalB,
            running = row.runningB,
            showRunningTotals = showRunning,
            badges = row.badgesB,
            doubleWin = row.doubleWin == Team.B,
            alignBadgesStart = false,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun TeamCell(
    total: Int,
    running: Int,
    showRunningTotals: Boolean,
    badges: ImmutableList<TichuBadgeUi>,
    doubleWin: Boolean,
    alignBadgesStart: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (alignBadgesStart) {
            Box(Modifier.weight(1f)) {
                Badges(badges, doubleWin, Modifier.align(Alignment.CenterStart))
                RoundPoints(total, Modifier.align(Alignment.Center))
                RunningTotal(running, showRunningTotals, TextAlign.End, Modifier.align(Alignment.CenterEnd))
            }
        } else {
            Box(Modifier.weight(1f)) {
                RunningTotal(running, showRunningTotals, TextAlign.Start, Modifier.align(Alignment.CenterStart))
                RoundPoints(total, Modifier.align(Alignment.Center))
                Badges(badges, doubleWin, Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

private val RunningColumnWidth = 32.dp

@Composable
private fun RoundPoints(total: Int, modifier: Modifier = Modifier) {
    Text(
        total.signed(),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier,
    )
}

@Composable
private fun RunningTotal(running: Int, showRunningTotals: Boolean, textAlign: TextAlign, modifier: Modifier = Modifier) {
    if (!showRunningTotals) return
    Text(
        running.toString(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        textAlign = textAlign,
        maxLines = 1,
        modifier = modifier
            .padding(horizontal = 10.dp)
            .width(RunningColumnWidth),
    )
}

@Composable
private fun Badges(badges: ImmutableList<TichuBadgeUi>, doubleWin: Boolean, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (doubleWin) DoubleWinBadge()
        badges.forEach { TichuBadge(it.type, it.success) }
    }
}

@Composable
private fun SwapRow(row: HistoryRowUi.Swap) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val teamA = row.teamA
        if (teamA != null) SwapCell(teamA, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
        TeamColumnDivider()
        Box(Modifier.width(RoundColumnWidth))
        TeamColumnDivider()
        val teamB = row.teamB
        if (teamB != null) SwapCell(teamB, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun SwapCell(entry: HistoryRowUi.Swap.Entry, modifier: Modifier) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "${entry.previousName} \u2192 ${entry.nextName}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontStyle = if (entry.previousIsGuest || entry.nextIsGuest) FontStyle.Italic else FontStyle.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

val EmptyHistory: ImmutableList<HistoryRowUi> = persistentListOf()
