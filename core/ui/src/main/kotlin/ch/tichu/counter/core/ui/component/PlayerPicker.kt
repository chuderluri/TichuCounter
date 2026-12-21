package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    searchExpanded: Boolean,
) {
    if (groups.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Group,
            title = stringResource(R.string.core_ui_no_groups_title),
            description = stringResource(R.string.core_ui_no_groups_description),
            modifier = modifier.fillMaxWidth(),
        )
        return
    }
    val visibleGroups = groups.filter { it.players.isNotEmpty() }
    Column(modifier) {
        if (searchExpanded || query.isNotBlank()) {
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
                stringResource(if (query.isBlank()) R.string.core_ui_no_players else R.string.core_ui_no_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
        ) {
            visibleGroups.forEachIndexed { index, group ->
                if (index > 0) Spacer(Modifier.height(20.dp))
                if (visibleGroups.size > 1) {
                    Text(
                        group.name.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    )
                }
                PlayerChips(group, onPersonPicked)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerChips(group: GroupPlayersUi, onPersonPicked: (PersonId) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        group.players.forEach { member ->
            PlayerChip(member, onClick = { onPersonPicked(member.id) })
        }
    }
}

@Composable
private fun PlayerChip(member: MemberCandidateUi, onClick: () -> Unit) {
    val seated = member.isSeated
    Box {
        Surface(
            onClick = onClick,
            enabled = !seated,
            shape = RoundedCornerShape(50),
            color = if (seated) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
            border = if (seated) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                member.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (seated) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
        if (seated) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.core_ui_player_seated),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}
