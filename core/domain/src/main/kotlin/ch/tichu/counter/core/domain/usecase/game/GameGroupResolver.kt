package ch.tichu.counter.core.domain.usecase.game

import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.GroupSummary
import ch.tichu.counter.core.model.Person
import ch.tichu.counter.core.model.PersonId

fun resolveGameGroupId(
    selectedPersonIds: Set<PersonId>,
    groups: List<GroupSummary>,
    groupMembers: Map<GroupId, List<Person>>,
    activeGroupId: GroupId?,
): GroupId? {
    val fallback = activeGroupId ?: groups.firstOrNull()?.group?.id
    if (selectedPersonIds.isEmpty()) return fallback
    val counts = groups
        .associate { it.group.id to groupMembers[it.group.id].orEmpty().count { member -> member.id in selectedPersonIds } }
        .filterValues { it > 0 }
    if (counts.isEmpty()) return fallback
    val max = counts.values.max()
    val candidates = counts.filterValues { it == max }.keys
    if (activeGroupId != null && activeGroupId in candidates) return activeGroupId
    return groups
        .filter { it.group.id in candidates }
        .minByOrNull { it.group.name.lowercase() }
        ?.group
        ?.id
        ?: fallback
}
