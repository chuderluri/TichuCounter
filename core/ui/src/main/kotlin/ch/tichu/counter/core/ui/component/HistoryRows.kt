package ch.tichu.counter.core.ui.component

import ch.tichu.counter.core.model.Person
import ch.tichu.counter.core.model.PersonId
import ch.tichu.counter.core.model.RoundOutcome
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.model.TimelineEntry
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

fun historyRows(timeline: List<TimelineEntry>, persons: Map<PersonId, Person>): ImmutableList<HistoryRowUi> = buildList {
    var index = 0
    while (index < timeline.size) {
        when (val item = timeline[index]) {
            is TimelineEntry.Round -> {
                val result = item.result
                add(
                    HistoryRowUi.Round(
                        roundNumber = result.roundNumber,
                        totalA = result.teamA.total,
                        totalB = result.teamB.total,
                        runningA = result.runningScoreA,
                        runningB = result.runningScoreB,
                        badgesA = result.tichuCalls.filter { it.seat.team == Team.A }
                            .map { TichuBadgeUi(it.type, it.success) }.toImmutableList(),
                        badgesB = result.tichuCalls.filter { it.seat.team == Team.B }
                            .map { TichuBadgeUi(it.type, it.success) }.toImmutableList(),
                        doubleWin = (result.outcome as? RoundOutcome.DoubleWin)?.winner,
                    ),
                )
                index++
            }
            is TimelineEntry.Swap -> {
                val startIndex = index
                val swapsBySeat = LinkedHashMap<Seat, Pair<SeatOccupant, SeatOccupant>>()
                while (index < timeline.size && timeline[index] is TimelineEntry.Swap) {
                    val swap = timeline[index] as TimelineEntry.Swap
                    val existing = swapsBySeat[swap.seat]
                    swapsBySeat[swap.seat] = (existing?.first ?: swap.previous) to swap.next
                    index++
                }
                val entriesByTeam = swapsBySeat.entries
                    .filter { (_, swap) -> swap.first != swap.second }
                    .sortedBy { (seat, _) -> seat.ordinal }
                    .map { (seat, swap) ->
                        val (previous, next) = swap
                        seat.team to HistoryRowUi.Swap.Entry(
                            seat = seat,
                            previousName = previous.displayName(persons),
                            nextName = next.displayName(persons),
                            previousIsGuest = previous is SeatOccupant.Guest,
                            nextIsGuest = next is SeatOccupant.Guest,
                        )
                    }
                val teamA = entriesByTeam.filter { it.first == Team.A }.map { it.second }
                val teamB = entriesByTeam.filter { it.first == Team.B }.map { it.second }
                val rowCount = maxOf(teamA.size, teamB.size)
                for (rowIndex in 0 until rowCount) {
                    add(
                        HistoryRowUi.Swap(
                            index = startIndex + rowIndex,
                            teamA = teamA.getOrNull(rowIndex),
                            teamB = teamB.getOrNull(rowIndex),
                        ),
                    )
                }
            }
        }
    }
}.toImmutableList()

private fun SeatOccupant.displayName(persons: Map<PersonId, Person>): String = when (this) {
    is SeatOccupant.Guest -> name
    is SeatOccupant.Registered -> persons[personId]?.name ?: "Player"
}
