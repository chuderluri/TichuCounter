package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.ui.R
import kotlinx.collections.immutable.ImmutableList

@Composable
fun PlayerPickerDialog(
    title: String,
    groups: ImmutableList<GroupPlayersUi>,
    query: String,
    onQueryChanged: (String) -> Unit,
    onPersonPicked: (PersonId) -> Unit,
    noCandidatesText: String,
    cancelText: String,
    onDismiss: () -> Unit,
    newEntryText: String? = null,
    onNewEntryTextChanged: ((String) -> Unit)? = null,
    newEntryLabel: String? = null,
    newEntryButtonText: String? = null,
    newEntryErrorText: String? = null,
    newEntryEnabled: Boolean = true,
    newEntryIcon: ImageVector = Icons.Default.Add,
    onConfirmNewEntry: (() -> Unit)? = null,
    dividerLabel: String? = null,
) {
    var searchExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (searchExpanded) onQueryChanged("")
                        searchExpanded = !searchExpanded
                    },
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(R.string.core_ui_search_member),
                    )
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                if (newEntryText != null && onNewEntryTextChanged != null && onConfirmNewEntry != null) {
                    OutlinedTextField(
                        value = newEntryText,
                        onValueChange = onNewEntryTextChanged,
                        label = { newEntryLabel?.let { Text(it) } },
                        isError = newEntryErrorText != null,
                        supportingText = newEntryErrorText?.let { error -> { Text(error) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onConfirmNewEntry() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onConfirmNewEntry,
                        enabled = newEntryEnabled,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(newEntryIcon, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        newEntryButtonText?.let { Text(it) }
                    }
                    Spacer(Modifier.height(12.dp))
                    dividerLabel?.let { label ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HorizontalDivider(Modifier.weight(1f))
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            HorizontalDivider(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                if (groups.isEmpty()) {
                    Text(
                        noCandidatesText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    GroupedPlayerPicker(
                        groups = groups,
                        query = query,
                        onQueryChanged = onQueryChanged,
                        onPersonPicked = onPersonPicked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        showHeader = false,
                        searchExpanded = searchExpanded,
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        },
    )
}
