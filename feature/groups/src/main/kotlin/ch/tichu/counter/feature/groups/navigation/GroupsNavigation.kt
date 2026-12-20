package ch.tichu.counter.feature.groups.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import ch.tichu.counter.core.ui.navigation.GroupCreateRoute
import ch.tichu.counter.core.ui.navigation.GroupEditRoute
import ch.tichu.counter.feature.groups.create.GroupCreateScreen
import ch.tichu.counter.feature.groups.edit.GroupEditScreen

fun NavGraphBuilder.groupsGraph(
    onNavigateBack: () -> Unit,
    onBugReport: () -> Unit,
) {
    composable<GroupCreateRoute> {
        GroupCreateScreen(
            onNavigateBack = onNavigateBack,
            onBugReport = onBugReport,
        )
    }
    composable<GroupEditRoute> {
        GroupEditScreen(
            onNavigateBack = onNavigateBack,
            onBugReport = onBugReport,
        )
    }
}
