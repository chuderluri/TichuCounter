package ch.tichu.counter.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.tichu.counter.core.domain.debug.DemoDataSet
import ch.tichu.counter.core.model.ThemeMode
import ch.tichu.counter.core.ui.component.TopBarActionsMenu
import ch.tichu.counter.core.ui.util.appVersionName
import ch.tichu.counter.feature.settings.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onBugReport: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.feature_settings_back))
                    }
                },
                actions = {
                    TopBarActionsMenu(onBugReport)
                },
            )
        },
    ) { padding -> SettingsContent(state, viewModel::onEvent, Modifier.padding(padding)) }
}

@Composable
fun SettingsContent(state: SettingsUiState, onEvent: (SettingsUiEvent) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versionName = appVersionName(context) ?: "?"
    var showCredits by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SectionTitle(stringResource(R.string.feature_settings_game))
        TargetScoreSetting(state, onEvent)
        HorizontalDivider()
        SectionTitle(stringResource(R.string.feature_settings_display))
        ThemeSetting(state, onEvent)
        HorizontalDivider()
        SectionTitle(stringResource(R.string.feature_settings_about))
        ListItem(
            headlineContent = {
                Text(
                    stringResource(R.string.feature_settings_version, versionName),
                )
            },
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.feature_settings_tichu_credits)) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            modifier = Modifier.clickable { showCredits = true },
        )
        if (BuildConfig.DEBUG) {
            HorizontalDivider()
            SectionTitle(stringResource(R.string.feature_settings_debug))
            DemoDataItem(
                title = stringResource(R.string.feature_settings_debug_empty),
                hint = stringResource(R.string.feature_settings_debug_empty_hint),
                enabled = !state.demoDataBusy,
                onClick = { onEvent(SettingsUiEvent.DemoDataClicked(DemoDataSet.EMPTY)) },
            )
            DemoDataItem(
                title = stringResource(R.string.feature_settings_debug_small),
                hint = stringResource(R.string.feature_settings_debug_small_hint),
                enabled = !state.demoDataBusy,
                onClick = { onEvent(SettingsUiEvent.DemoDataClicked(DemoDataSet.SMALL)) },
            )
            DemoDataItem(
                title = stringResource(R.string.feature_settings_debug_full),
                hint = stringResource(R.string.feature_settings_debug_full_hint),
                enabled = !state.demoDataBusy,
                onClick = { onEvent(SettingsUiEvent.DemoDataClicked(DemoDataSet.FULL)) },
            )
            DemoDataItem(
                title = stringResource(R.string.feature_settings_debug_xxl),
                hint = stringResource(R.string.feature_settings_debug_xxl_hint),
                enabled = !state.demoDataBusy,
                onClick = { onEvent(SettingsUiEvent.DemoDataClicked(DemoDataSet.XXL)) },
            )
            DemoDataItem(
                title = stringResource(R.string.feature_settings_debug_store),
                hint = stringResource(R.string.feature_settings_debug_store_hint),
                enabled = !state.demoDataBusy,
                onClick = { onEvent(SettingsUiEvent.DemoDataClicked(DemoDataSet.STORE)) },
            )
        }
    }
    state.pendingDemoData?.takeIf { BuildConfig.DEBUG }?.let { pending ->
        val isEmpty = pending == DemoDataSet.EMPTY
        AlertDialog(
            onDismissRequest = { onEvent(SettingsUiEvent.DemoDataDismissed) },
            title = {
                Text(
                    stringResource(
                        if (isEmpty) {
                            R.string.feature_settings_debug_confirm_empty_title
                        } else {
                            R.string.feature_settings_debug_confirm_title
                        },
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (isEmpty) {
                            R.string.feature_settings_debug_confirm_empty_message
                        } else {
                            R.string.feature_settings_debug_confirm_message
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { onEvent(SettingsUiEvent.DemoDataConfirmed) }) {
                    Text(
                        stringResource(
                            if (isEmpty) {
                                R.string.feature_settings_debug_delete
                            } else {
                                R.string.feature_settings_debug_confirm
                            },
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(SettingsUiEvent.DemoDataDismissed) }) {
                    Text(stringResource(R.string.feature_settings_cancel))
                }
            },
        )
    }
    if (showCredits) {
        AlertDialog(
            onDismissRequest = { showCredits = false },
            title = { Text(stringResource(R.string.feature_settings_tichu_credits)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.feature_settings_tichu_credits_game), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.feature_settings_tichu_credits_artwork), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.feature_settings_tichu_credits_rules_cards), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(R.string.feature_settings_tichu_credits_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCredits = false }) {
                    Text(stringResource(R.string.feature_settings_close))
                }
            },
        )
    }
}

@Composable
private fun DemoDataItem(title: String, hint: String, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(hint) },
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick),
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun TargetScoreSetting(state: SettingsUiState, onEvent: (SettingsUiEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(stringResource(R.string.feature_settings_default_target)) },
        trailingContent = {
            TextButton(onClick = { expanded = true }) {
                Text(state.defaultTargetScore.toString())
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                state.targetScoreOptions.forEach { score ->
                    DropdownMenuItem(
                        text = { Text(score.toString()) },
                        onClick = {
                            expanded = false
                            onEvent(SettingsUiEvent.TargetScoreChanged(score))
                        },
                    )
                }
            }
        },
    )
}

@Composable
private fun ThemeSetting(state: SettingsUiState, onEvent: (SettingsUiEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ListItem(
        headlineContent = { Text(stringResource(R.string.feature_settings_theme)) },
        trailingContent = {
            TextButton(onClick = { expanded = true }) {
                Text(
                    stringResource(
                        when (state.themeMode) {
                            ThemeMode.SYSTEM -> R.string.feature_settings_theme_system
                            ThemeMode.LIGHT -> R.string.feature_settings_theme_light
                            ThemeMode.DARK -> R.string.feature_settings_theme_dark
                        },
                    ),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                ThemeMode.entries.forEach { mode ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> R.string.feature_settings_theme_system
                                        ThemeMode.LIGHT -> R.string.feature_settings_theme_light
                                        ThemeMode.DARK -> R.string.feature_settings_theme_dark
                                    },
                                ),
                            )
                        },
                        onClick = {
                            expanded = false
                            onEvent(SettingsUiEvent.ThemeChanged(mode))
                        },
                    )
                }
            }
        },
    )
}
