package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.ui.R
import ch.tichu.counter.core.ui.theme.TichuThemeDefaults
import kotlinx.collections.immutable.ImmutableList

@Immutable
data class MemberCandidateUi(
    val id: PersonId,
    val name: String,
    val isSeated: Boolean,
    val team: Team? = null,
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
            SearchField(
                query = query,
                onQueryChanged = onQueryChanged,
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
                if (index > 0) Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                group.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        PlayerChips(group, onPersonPicked)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChanged: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Row(
            Modifier
                .heightIn(min = 40.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.core_ui_search_member),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChanged,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerChips(group: GroupPlayersUi, onPersonPicked: (PersonId) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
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
            val team = member.team
            val markerColor = if (team != null) TichuThemeDefaults.teamColor(team) else MaterialTheme.colorScheme.primary
            val markerContent = if (team != null) TichuThemeDefaults.onTeamColor(team) else MaterialTheme.colorScheme.onPrimary
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-4).dp, y = 1.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(markerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.core_ui_player_seated),
                    tint = markerContent,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}
