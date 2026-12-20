package ch.tichu.counter.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.ui.component.RoundHistoryTable
import ch.tichu.counter.core.ui.component.TeamHeader
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.feature.history.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    onNavigateBack: () -> Unit,
    onBugReport: () -> Unit,
    viewModel: GameDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showRunningTotals by rememberSaveable { mutableStateOf(true) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_history_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.feature_history_back))
                    }
                },
                actions = {
                    TopBarActionsMenu(onBugReport) { close ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (showRunningTotals) {
                                            R.string.feature_history_hide_totals
                                        } else {
                                            R.string.feature_history_show_totals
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
                                showRunningTotals = !showRunningTotals
                            },
                        )
                    }
                },
            )
        },
    ) { padding ->
        GameDetailContent(state, Modifier.padding(padding), showRunningTotals)
    }
}

@Composable
fun GameDetailContent(
    state: GameDetailUiState,
    modifier: Modifier = Modifier,
    showRunningTotals: Boolean = true,
) {
    if (state.isLoading) return
    Column(modifier.fillMaxSize()) {
        TeamHeader(
            scoreA = state.scoreA,
            scoreB = state.scoreB,
            labelA = state.teamNameA.ifBlank { null },
            labelB = state.teamNameB.ifBlank { null },
            winner = state.winner,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                state.teamANames,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            )
            Text(
                state.teamBNames,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
            )
        }
        RoundHistoryTable(
            rows = state.history,
            modifier = Modifier.weight(1f),
            showRunningTotals = showRunningTotals,
        )
    }
}
