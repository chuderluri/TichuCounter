package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.ui.R
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class MemberCandidateUi(
    val id: PersonId,
    val name: String,
    val isSeated: Boolean,
)

@Immutable
data class GroupPlayersUi(
    val id: GroupId,
    val name: String,
    val players: ImmutableList<MemberCandidateUi>,
)

@Composable
fun GroupedPlayerPicker(
    groups: ImmutableList<GroupPlayersUi>,
    query: String,
    onQueryChanged: (String) -> Unit,
    onPersonPicked: (PersonId) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    headerTitle: (@Composable () -> Unit)? = null,
    searchExpanded: Boolean? = null,
) {
    var internalSearchExpanded by rememberSaveable { mutableStateOf(false) }
    val isSearchExpanded = searchExpanded ?: internalSearchExpanded
    if (groups.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Group,
            title = stringResource(R.string.core_ui_no_groups_title),
            description = stringResource(R.string.core_ui_no_groups_description),
            modifier = modifier.fillMaxWidth(),
        )
        return
    }
    val visibleGroups = groups.filter { query.isBlank() || it.players.isNotEmpty() }
    Column(modifier) {
        if (showHeader) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (headerTitle != null) {
                    Box(Modifier.weight(1f)) { headerTitle() }
                } else {
                    Text(
                        stringResource(R.string.core_ui_select_player),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                IconButton(
                    onClick = {
                        if (internalSearchExpanded) {
                            onQueryChanged("")
                            internalSearchExpanded = false
                        } else {
                            internalSearchExpanded = true
                        }
                    },
                ) {
                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.core_ui_search_member))
                }
            }
        }
        if (isSearchExpanded || query.isNotBlank()) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChanged,
                placeholder = { Text(stringResource(R.string.core_ui_search_member)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        if (visibleGroups.isEmpty()) {
            Text(
                stringResource(R.string.core_ui_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            visibleGroups.forEachIndexed { index, group ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                    ) {
                        Text(
                            group.name.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                        PlayerButtons(group, onPersonPicked)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerButtons(group: GroupPlayersUi, onPersonPicked: (PersonId) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        group.players.forEach { member ->
            TextButton(
                onClick = { onPersonPicked(member.id) },
                enabled = !member.isSeated,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    member.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
