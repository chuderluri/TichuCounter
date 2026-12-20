package ch.tichu.counter.core.domain.usecase.game

import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.Group
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.GroupSummary
import ch.tichu.counter.core.model.Person
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.SyncState
import kotlinx.datetime.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GameGroupResolverTest {

    private val club = GroupId("club")
    private val family = GroupId("family")
    private val office = GroupId("office")

    private val groups = listOf(
        summary(club, "Tuesday Club"),
        summary(family, "Family"),
        summary(office, "Office"),
    )

    private val anna = person("anna")
    private val ben = person("ben")
    private val cleo = person("cleo")

    private val members = mapOf(
        club to listOf(anna, ben),
        family to listOf(anna, cleo),
        office to listOf(ben),
    )

    @Test
    fun `all guests fall back to active group`() {
        assertEquals(family, resolveGameGroupId(emptySet(), groups, members, family))
    }

    @Test
    fun `majority of selected players decides the group`() {
        assertEquals(family, resolveGameGroupId(setOf(anna.id, cleo.id), groups, members, club))
    }

    @Test
    fun `tie prefers the active group`() {
        assertEquals(club, resolveGameGroupId(setOf(anna.id), groups, members, club))
        assertEquals(family, resolveGameGroupId(setOf(anna.id), groups, members, family))
    }

    @Test
    fun `tie without active group picks the alphabetically first group`() {
        assertEquals(family, resolveGameGroupId(setOf(anna.id), groups, members, null))
    }

    @Test
    fun `unknown members fall back to active group`() {
        val stranger = person("stranger")
        assertEquals(office, resolveGameGroupId(setOf(stranger.id), groups, members, office))
    }

    private fun summary(id: GroupId, name: String) = GroupSummary(
        group = Group(
            id = id,
            name = name,
            isArchived = false,
            createdAt = Instant.fromEpochMilliseconds(0),
            updatedAt = Instant.fromEpochMilliseconds(0),
            syncState = SyncState.LOCAL_ONLY,
        ),
        memberCount = 0,
        gameCount = 0,
    )

    private fun person(name: String) = Person(
        id = PersonId(name),
        name = name,
        avatarColor = AvatarColor.BLUE,
        isArchived = false,
        createdAt = Instant.fromEpochMilliseconds(0),
        updatedAt = Instant.fromEpochMilliseconds(0),
        syncState = SyncState.LOCAL_ONLY,
    )
}
