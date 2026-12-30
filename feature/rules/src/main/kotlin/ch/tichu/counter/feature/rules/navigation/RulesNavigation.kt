package ch.tichu.counter.feature.rules.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ch.tichu.counter.core.ui.navigation.RulesRoute
import ch.tichu.counter.feature.rules.RulesScreen

fun NavGraphBuilder.rulesGraph(
    onBugReport: () -> Unit,
) {
    composable<RulesRoute> {
        RulesScreen(onBugReport = onBugReport)
    }
}
