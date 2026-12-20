package ch.tichu.counter.core.ui.component

import androidx.compose.runtime.Immutable
import ch.tichu.counter.core.model.GroupId

@Immutable
data class GroupOption(
    val id: GroupId,
    val name: String,
    val isActive: Boolean,
    val isArchived: Boolean = false,
)
