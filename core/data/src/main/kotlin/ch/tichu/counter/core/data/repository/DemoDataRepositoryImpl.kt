package ch.tichu.counter.core.data.repository

import ch.tichu.counter.core.common.DispatcherProvider
import ch.tichu.counter.core.database.TichuDatabase
import ch.tichu.counter.core.domain.debug.DemoDataSet
import ch.tichu.counter.core.domain.repository.DemoDataRepository
import ch.tichu.counter.core.domain.repository.GameRepository
import ch.tichu.counter.core.domain.repository.GroupRepository
import ch.tichu.counter.core.domain.repository.PersonRepository
import ch.tichu.counter.core.domain.repository.PreferencesRepository
import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.GameEventPayload
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.Group
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.LineUp
import ch.tichu.counter.core.model.Person
import ch.tichu.counter.core.model.RoundOutcome
import ch.tichu.counter.core.model.RuleSet
import ch.tichu.counter.core.model.Seat
import ch.tichu.counter.core.model.SeatOccupant
import ch.tichu.counter.core.model.Team
import ch.tichu.counter.core.model.TichuCall
import ch.tichu.counter.core.model.TichuType
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private data class DemoRound(
    val outcome: RoundOutcome,
    val calls: List<TichuCall> = emptyList(),
)

@Singleton
class DemoDataRepositoryImpl @Inject constructor(
    private val database: TichuDatabase,
    private val groupRepository: GroupRepository,
    private val personRepository: PersonRepository,
    private val gameRepository: GameRepository,
    private val preferences: PreferencesRepository,
    private val dispatcherProvider: DispatcherProvider,
) : DemoDataRepository {

    override suspend fun load(dataSet: DemoDataSet) {
        withContext(dispatcherProvider.io) { database.clearAllTables() }
        preferences.setActiveGroup(null)
        when (dataSet) {
            DemoDataSet.EMPTY -> Unit
            DemoDataSet.SMALL -> seedSmall()
            DemoDataSet.FULL -> seedFull()
        }
    }

    private suspend fun seedSmall() {
        val club = createGroup("Tuesday Club")
        val anna = createPerson("Anna", 0, club.id)
        val ben = createPerson("Ben", 1, club.id)
        val cleo = createPerson("Cleo", 2, club.id)
        val dan = createPerson("Dan", 3, club.id)
        val eva = createPerson("Eva", 4, club.id)
        createPerson("Zoe", 8, club.id)
        playTeamAWin(club.id, anna, cleo, ben, dan, "Sparrows", "Falcons")
        playTeamBWin(club.id, eva, anna, ben, cleo)
        preferences.setActiveGroup(club.id)
    }

    private suspend fun seedFull() {
        val club = createGroup("Tuesday Club")
        val anna = createPerson("Anna", 0, club.id)
        val ben = createPerson("Ben", 1, club.id)
        val cleo = createPerson("Cleo", 2, club.id)
        val dan = createPerson("Dan", 3, club.id)
        val eva = createPerson("Eva", 4, club.id)
        createPerson("Zoe", 8, club.id)

        val family = createGroup("Family")
        groupRepository.addMember(family.id, anna.id)
        val fritz = createPerson("Fritz", 5, family.id)
        val gina = createPerson("Gina", 6, family.id)
        val hugo = createPerson("Hugo", 7, family.id)

        playTeamAWin(club.id, anna, cleo, ben, dan, "Sparrows", "Falcons")
        playTeamBWin(club.id, eva, anna, ben, cleo)
        playTeamAWin(club.id, eva, dan, ben, anna, "Ravens", "Wolves")
        playAbandoned(club.id, anna, ben, cleo, dan)

        playTeamBWin(family.id, fritz, gina, anna, hugo)
        playGuestWin(family.id, fritz, anna, gina, "Guest 4")

        playInProgress(club.id, anna, cleo, ben, dan, eva)
        preferences.setActiveGroup(club.id)
    }

    private suspend fun createGroup(name: String): Group = groupRepository.create(name).getOrNull() ?: error("Could not create demo group $name")

    private suspend fun createPerson(name: String, colorIndex: Int, groupId: GroupId): Person = personRepository.create(name, AvatarColor.forIndex(colorIndex), groupId).getOrNull()
        ?: error("Could not create demo person $name")

    private suspend fun startGame(groupId: GroupId, lineUp: LineUp): GameId = gameRepository.startGame(groupId, lineUp, RuleSet.DEFAULT, abandonCurrent = false).getOrNull()
        ?: error("Could not start demo game")

    private suspend fun record(gameId: GameId, vararg rounds: DemoRound) {
        rounds.forEach { round ->
            val result = gameRepository.appendEvent(gameId, GameEventPayload.RoundScored(round.outcome, round.calls))
            check(result.isSuccess) { "Could not record demo round" }
        }
    }

    private suspend fun playTeamAWin(
        groupId: GroupId,
        a1: Person,
        a2: Person,
        b1: Person,
        b2: Person,
        teamNameA: String = "",
        teamNameB: String = "",
    ) {
        val lineUp = lineUp(a1, b1, a2, b2, teamNameA, teamNameB)
        val gameId = startGame(groupId, lineUp)
        record(
            gameId,
            DemoRound(cardPoints(60, 40)),
            DemoRound(cardPoints(60, 40), listOf(call(Seat.A1, TichuType.SMALL, true))),
            DemoRound(cardPoints(40, 60)),
            DemoRound(cardPoints(60, 40), listOf(call(Seat.B1, TichuType.GRAND, false))),
            DemoRound(doubleWin(Team.A), listOf(call(Seat.A2, TichuType.SMALL, true))),
            DemoRound(cardPoints(100, 0)),
            DemoRound(cardPoints(60, 40), listOf(call(Seat.A1, TichuType.GRAND, true))),
            DemoRound(cardPoints(50, 50)),
        )
    }

    private suspend fun playTeamBWin(groupId: GroupId, a1: Person, a2: Person, b1: Person, b2: Person) {
        val lineUp = lineUp(a1, b1, a2, b2)
        val gameId = startGame(groupId, lineUp)
        record(
            gameId,
            DemoRound(doubleWin(Team.B), listOf(call(Seat.B1, TichuType.SMALL, true))),
            DemoRound(cardPoints(40, 60)),
            DemoRound(cardPoints(0, 100), listOf(call(Seat.B2, TichuType.GRAND, true))),
            DemoRound(cardPoints(40, 60), listOf(call(Seat.A1, TichuType.SMALL, false))),
            DemoRound(doubleWin(Team.B)),
            DemoRound(cardPoints(40, 60)),
            DemoRound(cardPoints(35, 65)),
        )
    }

    private suspend fun playGuestWin(groupId: GroupId, a1: Person, a2: Person, b1: Person, guestName: String) {
        val lineUp = LineUp.of(
            SeatOccupant.Registered(a1.id),
            SeatOccupant.Registered(b1.id),
            SeatOccupant.Registered(a2.id),
            SeatOccupant.Guest(guestName),
        )
        val gameId = startGame(groupId, lineUp)
        record(
            gameId,
            DemoRound(cardPoints(60, 40), listOf(call(Seat.A1, TichuType.SMALL, true))),
            DemoRound(cardPoints(40, 60)),
            DemoRound(doubleWin(Team.A)),
            DemoRound(cardPoints(60, 40), listOf(call(Seat.A2, TichuType.GRAND, true))),
            DemoRound(cardPoints(100, 0)),
            DemoRound(cardPoints(60, 40), listOf(call(Seat.A1, TichuType.SMALL, true))),
            DemoRound(cardPoints(60, 40)),
            DemoRound(cardPoints(60, 40)),
        )
    }

    private suspend fun playAbandoned(groupId: GroupId, a1: Person, a2: Person, b1: Person, b2: Person) {
        val gameId = startGame(groupId, lineUp(a1, b1, a2, b2))
        gameRepository.appendEvent(gameId, GameEventPayload.GameAbandoned("Demo abandoned game"))
    }

    private suspend fun playInProgress(
        groupId: GroupId,
        a1: Person,
        a2: Person,
        b1: Person,
        b2: Person,
        replacement: Person,
    ) {
        val gameId = startGame(groupId, lineUp(a1, b1, a2, b2))
        record(
            gameId,
            DemoRound(cardPoints(60, 40)),
            DemoRound(cardPoints(40, 60), listOf(call(Seat.B1, TichuType.SMALL, true))),
        )
        gameRepository.appendEvent(
            gameId,
            GameEventPayload.PlayerSwapped(
                seat = Seat.B2,
                previous = SeatOccupant.Registered(b2.id),
                next = SeatOccupant.Registered(replacement.id),
            ),
        )
        record(gameId, DemoRound(cardPoints(60, 40)))
    }

    private fun lineUp(
        a1: Person,
        b1: Person,
        a2: Person,
        b2: Person,
        teamNameA: String = "",
        teamNameB: String = "",
    ): LineUp = LineUp(
        seats = mapOf(
            Seat.A1 to SeatOccupant.Registered(a1.id),
            Seat.B1 to SeatOccupant.Registered(b1.id),
            Seat.A2 to SeatOccupant.Registered(a2.id),
            Seat.B2 to SeatOccupant.Registered(b2.id),
        ),
        teamNameA = teamNameA,
        teamNameB = teamNameB,
    )

    private fun cardPoints(teamA: Int, teamB: Int) = RoundOutcome.CardPoints(teamA, teamB)

    private fun doubleWin(winner: Team) = RoundOutcome.DoubleWin(winner)

    private fun call(seat: Seat, type: TichuType, success: Boolean) = TichuCall(seat, type, success)
}
