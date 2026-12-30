package ch.tichu.counter.core.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ch.tichu.counter.core.ui.R

@Composable
fun TopBarActionsMenu(
    onBugReport: () -> Unit,
    modifier: Modifier = Modifier,
    content: (@Composable (close: () -> Unit) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val close = { expanded = false }
    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.core_ui_more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = close) {
            if (content != null) {
                content(close)
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.core_ui_report_bug)) },
                leadingIcon = { Icon(Icons.Default.BugReport, contentDescription = null) },
                onClick = {
                    close()
                    onBugReport()
                },
            )
        }
    }
}
