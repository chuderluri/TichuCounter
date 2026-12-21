package ch.tichu.counter.core.data.repository

import ch.tichu.counter.core.common.DispatcherProvider
import ch.tichu.counter.core.database.TichuDatabase
import ch.tichu.counter.core.domain.debug.DemoDataSet
import ch.tichu.counter.core.domain.repository.DemoDataRepository
import ch.tichu.counter.core.domain.repository.GameRepository
import ch.tichu.counter.core.domain.repository.GroupRepository
import ch.tichu.counter.core.domain.repository.PersonRepository
import ch.tichu.counter.core.domain.repository.PreferencesRepository
import ch.tichu.counter.core.domain.scoring.FinishResult
import ch.tichu.counter.core.domain.scoring.ScoringEngine
import ch.tichu.counter.core.model.AvatarColor
import ch.tichu.counter.core.model.GameEventPayload
import ch.tichu.counter.core.model.GameId
import ch.tichu.counter.core.model.Group
import ch.tichu.counter.core.model.GroupId
import ch.tichu.counter.core.model.LineUp
import ch.tichu.counter.core.model.Person
import ch.tichu.counter.core.model.RoundInput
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
import kotlin.random.Random

private data class DemoRound(
    val outcome: RoundOutcome,
    val calls: List<TichuCall> = emptyList(),
)

private val XXL_GROUP_NAMES = listOf("Tuesday Club", "Family", "Office", "Stammtisch", "Uni", "Hiking")
private val XXL_PERSON_NAMES = listOf(
    "Anna", "Ben", "Cleo", "Dan", "Eva", "Fritz", "Gina", "Hugo", "Ines", "Jonas",
    "Klara", "Leo", "Mia", "Noah", "Olivia", "Paul", "Quinn", "Rosa", "Sven", "Tina",
    "Udo", "Vera", "Willi", "Xenia", "Yara", "Zoe", "Anton", "Bea", "Carl", "Dora",
    "Emil", "Frida", "Gustav", "Hanna", "Igor", "Jana", "Kurt", "Lena", "Max", "Nina",
)
private val XXL_TEAM_NAMES = listOf(
    "Sparrows" to "Falcons",
    "Ravens" to "Wolves",
    "Tigers" to "Bears",
    "Eagles" to "Sharks",
    "Lions" to "Foxes",
)

@Singleton
class DemoDataRepositoryImpl @Inject constructor(
    private val database: TichuDatabase,
    private val groupRepository: GroupRepository,
    private val personRepository: PersonRepository,
    private val gameRepository: GameRepository,
    private val preferences: PreferencesRepository,
    private val dispatcherProvider: DispatcherProvider,
    private val scoringEngine: ScoringEngine,
) : DemoDataRepository {

    override suspend fun load(dataSet: DemoDataSet) {
        withContext(dispatcherProvider.io) { database.clearAllTables() }
        preferences.setActiveGroup(null)
        when (dataSet) {
            DemoDataSet.EMPTY -> Unit
            DemoDataSet.SMALL -> seedSmall()
            DemoDataSet.FULL -> seedFull()
            DemoDataSet.XXL -> seedXxl()
            DemoDataSet.STORE -> seedStore()
        }
    }

    private suspend fun seedStore() {
        val club = createGroup("Tuesday Club")
        val anna = createPerson("Anna", 0, club.id)
        val ben = createPerson("Ben", 1, club.id)
        val cleo = createPerson("Cleo", 2, club.id)
        val dan = createPerson("Dan", 3, club.id)
        val eva = createPerson("Eva", 4, club.id)
        createPerson("Zoe", 8, club.id)
        playTeamAWin(club.id, anna, cleo, ben, dan)
        playTeamBWin(club.id, eva, anna, ben, cleo)
        playStoreRunning(club.id, anna, cleo, ben, dan)
        preferences.setActiveGroup(club.id)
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

    private suspend fun seedXxl() {
        val random = Random(20261220)
        val groups = XXL_GROUP_NAMES.map { createGroup(it) }
        val membersByGroup: MutableMap<GroupId, MutableList<Person>> = groups.associate { it.id to mutableListOf<Person>() }.toMutableMap()
        val persons = XXL_PERSON_NAMES.mapIndexed { index, name ->
            val group = groups[index % groups.size]
            val person = createPerson(name, index, group.id)
            membersByGroup.getValue(group.id).add(person)
            person
        }
        val addMember: suspend (Int, Person) -> Unit = { groupIndex, person ->
            val group = groups[groupIndex]
            val members = membersByGroup.getValue(group.id)
            if (members.none { it.id == person.id }) {
                groupRepository.addMember(group.id, person.id).getOrNull() ?: error("Could not add demo member")
                members.add(person)
            }
        }
        persons.forEachIndexed { index, person ->
            val home = index % groups.size
            if (index % 2 == 0) addMember((home + 1) % groups.size, person)
            if (index % 5 == 0) addMember((home + 2) % groups.size, person)
            if (index < 12) addMember(0, person)
        }
        val gamesPerGroup = listOf(16, 12, 8, 8, 8, 8)
        groups.forEachIndexed { groupIndex, group ->
            val pool = membersByGroup.getValue(group.id)
            repeat(gamesPerGroup[groupIndex]) { gameIndex ->
                val names = if (random.nextFloat() < 0.35f) {
                    XXL_TEAM_NAMES[random.nextInt(XXL_TEAM_NAMES.size)]
                } else {
                    "" to ""
                }
                playGeneratedGame(group.id, pool, random, names.first, names.second)
                if (gameIndex in 0..1) {
                    val picked = pool.shuffled(random).take(4)
                    playAbandoned(group.id, picked[0], picked[1], picked[2], picked[3])
                }
            }
        }
        val inProgressPool = membersByGroup.getValue(groups.first().id).shuffled(random).take(5)
        playInProgress(
            groups.first().id,
            inProgressPool[0],
            inProgressPool[1],
            inProgressPool[2],
            inProgressPool[3],
            inProgressPool[4],
        )
        preferences.setActiveGroup(groups.first().id)
    }

    private suspend fun playGeneratedGame(
        groupId: GroupId,
        pool: List<Person>,
        random: Random,
        teamNameA: String,
        teamNameB: String,
    ) {
        val rules = RuleSet.DEFAULT
        val picked = pool.shuffled(random).take(4)
        val seats = Seat.entries.associateWithTo(mutableMapOf()) { seat ->
            SeatOccupant.Registered(picked[seat.ordinal].id) as SeatOccupant
        }
        if (random.nextFloat() < 0.15f) {
            seats[Seat.B2] = SeatOccupant.Guest("Guest ${random.nextInt(1, 10)}")
        }
        var lineUp = LineUp(seats.toMap(), teamNameA, teamNameB)
        val gameId = startGame(groupId, lineUp, rules)
        var scoreA = 0
        var scoreB = 0
        var roundNumber = 1
        var swapped = false
        while (roundNumber <= 100) {
            if (!swapped && roundNumber >= 3 && random.nextFloat() < 0.3f) {
                val previous = seats.getValue(Seat.A2)
                val seatedIds = seats.values.mapNotNull { it.personIdOrNull }.toSet()
                val replacement = pool.firstOrNull { it.id !in seatedIds }
                if (replacement != null) {
                    val next = SeatOccupant.Registered(replacement.id)
                    val result = gameRepository.appendEvent(
                        gameId,
                        GameEventPayload.PlayerSwapped(Seat.A2, previous, next),
                    )
                    check(result.isSuccess) { "Could not record demo swap" }
                    seats[Seat.A2] = next
                    lineUp = LineUp(seats.toMap(), teamNameA, teamNameB)
                    swapped = true
                }
            }
            val round = randomRound(random)
            val input = RoundInput(round.outcome, round.calls)
            val result = gameRepository.appendEvent(gameId, GameEventPayload.RoundScored(round.outcome, round.calls))
            check(result.isSuccess) { "Could not record demo round" }
            val scored = scoringEngine.score(roundNumber, lineUp, input, scoreA, scoreB, rules)
            scoreA = scored.runningScoreA
            scoreB = scored.runningScoreB
            if (scoringEngine.winner(scoreA, scoreB, rules) is FinishResult.Finished) return
            roundNumber++
        }
        error("Demo game did not finish")
    }

    private fun randomRound(random: Random): DemoRound {
        val calls = mutableListOf<TichuCall>()
        val outcome = if (random.nextFloat() < 0.08f) {
            val winner = if (random.nextBoolean()) Team.A else Team.B
            val winnerSeats = Seat.forTeam(winner)
            if (random.nextFloat() < 0.35f) {
                val seat = winnerSeats[random.nextInt(winnerSeats.size)]
                calls += TichuCall(seat, randomCallType(random), success = random.nextFloat() < 0.7f)
            }
            if (random.nextFloat() < 0.15f) {
                val loser = if (winner == Team.A) Team.B else Team.A
                val loserSeats = Seat.forTeam(loser)
                calls += TichuCall(loserSeats[random.nextInt(loserSeats.size)], TichuType.SMALL, success = false)
            }
            RoundOutcome.DoubleWin(winner)
        } else {
            val a = random.nextInt(-5, 26) * 5
            if (random.nextFloat() < 0.4f) {
                val firstSeat = Seat.entries[random.nextInt(Seat.entries.size)]
                calls += TichuCall(firstSeat, randomCallType(random), success = random.nextFloat() < 0.65f)
                if (random.nextFloat() < 0.15f) {
                    val otherSeats = Seat.entries.filter { it != firstSeat }
                    val secondSeat = otherSeats[random.nextInt(otherSeats.size)]
                    calls += TichuCall(secondSeat, randomCallType(random), success = false)
                }
            }
            RoundOutcome.CardPoints(a, 100 - a)
        }
        return DemoRound(outcome, calls)
    }

    private fun randomCallType(random: Random): TichuType = if (random.nextFloat() < 0.75f) TichuType.SMALL else TichuType.GRAND

    private suspend fun createGroup(name: String): Group = groupRepository.create(name).getOrNull() ?: error("Could not create demo group $name")

    private suspend fun createPerson(name: String, colorIndex: Int, groupId: GroupId): Person = personRepository.create(name, AvatarColor.forIndex(colorIndex), groupId).getOrNull()
        ?: error("Could not create demo person $name")

    private suspend fun startGame(groupId: GroupId, lineUp: LineUp, ruleSet: RuleSet = RuleSet.DEFAULT): GameId = gameRepository.startGame(groupId, lineUp, ruleSet, abandonCurrent = false).getOrNull()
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

    private suspend fun playStoreRunning(groupId: GroupId, a1: Person, a2: Person, b1: Person, b2: Person) {
        val gameId = startGame(groupId, lineUp(a1, b1, a2, b2))
        record(
            gameId,
            DemoRound(cardPoints(50, 50)),
            DemoRound(cardPoints(15, 85), listOf(call(Seat.A1, TichuType.SMALL, true))),
            DemoRound(doubleWin(Team.B)),
            DemoRound(cardPoints(80, 20)),
            DemoRound(cardPoints(70, 30), listOf(call(Seat.A2, TichuType.GRAND, true))),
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
