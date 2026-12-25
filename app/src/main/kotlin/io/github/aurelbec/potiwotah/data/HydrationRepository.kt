@file:OptIn(ExperimentalCoroutinesApi::class)

package io.github.aurelbec.potiwotah.data

import io.github.aurelbec.potiwotah.domain.DayDetail
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.GoalChange
import io.github.aurelbec.potiwotah.domain.GoalHistory
import io.github.aurelbec.potiwotah.domain.Intake
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Le seul point d'entrée pour lire et écrire les prises et l'objectif : l'app, le widget et les
 * rappels passent tous par ici.
 *
 * - La journée en cours est déduite de [clock] : pas de « reset » à minuit, les flux passent
 *   d'eux-mêmes à la nouvelle journée (docs/adr/0003-prises-et-objectifs-dates.md).
 * - Chaque écriture appelle [onChanged] (rafraîchir le widget) : les appelants n'ont pas à y penser.
 */
class HydrationRepository(
    private val dao: HydrationDao,
    private val clock: Clock,
    private val preferences: UserPreferences,
    private val onChanged: () -> Unit = {},
) {
    private val goalLock = Mutex()

    fun observeToday(): Flow<DayProgress> = currentDay().flatMapLatest { day ->
        combine(dao.observeTotalOn(day.key), goalHistory(), preferences.stageHistory) { total, goals, stages ->
            DayProgress(day, total, goals.goalOn(day), stages.on(day))
        }
    }

    /** Historique commun aux stats et à la flamme, jusqu’à aujourd’hui inclus même après minuit. */
    fun observeHistory(): Flow<List<DayProgress>> =
        combine(currentDay(), observeFirstDay()) { today, first ->
            (first?.coerceAtMost(today) ?: today).withDayOfMonth(1) to today
        }.distinctUntilChanged().flatMapLatest { (from, to) -> observeDays(from, to) }

    /** Une [DayProgress] par journée de [from] à [to] inclus, à 0 ml pour les journées sans prise. */
    fun observeDays(from: LocalDate, to: LocalDate): Flow<List<DayProgress>> =
        combine(dao.observeTotalsBetween(from.key, to.key), goalHistory(), preferences.stageHistory) { rows, goals, stages ->
            val totals = rows.associate { LocalDate.parse(it.day) to it.totalMl }
            generateSequence(from) { it.plusDays(1) }
                .takeWhile { !it.isAfter(to) }
                .map { day -> DayProgress(day, totals[day] ?: 0, goals.goalOn(day), stages.on(day)) }
                .toList()
        }

    /** Suivre la date courante tant qu’aucun jour précis n’est sélectionné. */
    fun observeTodayDetail(): Flow<DayDetail> = currentDay().flatMapLatest { observeDay(it) }

    /** La fiche de [day] : sa progression et chacune de ses prises. */
    fun observeDay(day: LocalDate): Flow<DayDetail> =
        combine(dao.observeIntakesOn(day.key), goalHistory(), preferences.stageHistory) { rows, goals, stages ->
            val intakes = rows.map { it.toDomain() }
            DayDetail(DayProgress(day, intakes.sumOf { it.amountMl }, goals.goalOn(day), stages.on(day)), intakes)
        }

    /** La journée de la toute première prise, null tant qu'il n'y en a aucune. */
    fun observeFirstDay(): Flow<LocalDate?> = dao.observeFirstDay().map { it?.let(LocalDate::parse) }

    fun observeGoal(): Flow<Int> = observeToday().map { it.goalMl }.distinctUntilChanged()

    suspend fun todayProgress(): DayProgress = progressOn(today())

    /** L'heure de la dernière prise, toutes journées confondues, ou null. */
    suspend fun lastIntakeTime(): LocalDateTime? =
        dao.lastIntake()?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.timestamp), clock.zone) }

    /** Toutes les prises, de la plus ancienne à la plus récente : pour l'export. */
    suspend fun allIntakes(): List<Intake> = dao.allIntakes().map { it.toDomain() }

    /** [vessel] : le contenant du bouton touché, null pour une quantité sans contenant. */
    suspend fun addIntake(amountMl: Int, vessel: Vessel?): DayProgress {
        require(amountMl > 0) { "amountMl must be positive, was $amountMl" }
        val now = ZonedDateTime.now(clock)
        val day = now.toLocalDate()
        dao.insertIntake(
            IntakeEntity(
                timestamp = now.toInstant().toEpochMilli(),
                day = day.key,
                amountMl = amountMl,
                vessel = vessel?.name,
                offsetSeconds = now.offset.totalSeconds,
            ),
        )
        onChanged()
        return progressOn(day)
    }

    /** Annule la dernière prise de la journée en cours ; les journées passées restent intactes. */
    suspend fun undoLastIntake(): DayProgress {
        val day = today()
        dao.lastIntakeOn(day.key)?.let {
            dao.deleteIntake(it.id)
            onChanged()
        }
        return progressOn(day)
    }

    /** Remplace les journées de démo en une transaction et ne rafraîchit le widget qu’une fois. */
    suspend fun overwriteDays(days: Map<LocalDate, List<Int>>) {
        val rows = days.flatMap { (day, amounts) ->
            val firstIntake = day.atTime(9, 0).atZone(clock.zone)
            amounts.mapIndexed { index, amountMl ->
                require(amountMl > 0)
                val time = firstIntake.plusMinutes(45L * index)
                IntakeEntity(
                    timestamp = time.toInstant().toEpochMilli(),
                    day = day.key,
                    amountMl = amountMl,
                    vessel = Vessel.withDefaultAmount(amountMl)?.name,
                    offsetSeconds = time.offset.totalSeconds,
                )
            }
        }
        dao.replaceDays(days.keys.map { it.key }, rows)
        onChanged()
    }

    /** Ajoute [deltaMl] à l'objectif, effectif dès aujourd'hui ; les journées passées gardent le leur. */
    suspend fun changeGoal(deltaMl: Int) {
        // Un appui à la fois : deux touchers rapprochés comptent tous les deux.
        goalLock.withLock {
            val day = today()
            val goal = GoalHistory(dao.goalChanges().map { it.toDomain() }).goalOn(day) + deltaMl
            dao.upsertGoalChange(GoalChangeEntity(effectiveFrom = day.key, goalMl = GoalHistory.clamp(goal)))
        }
        onChanged()
    }

    suspend fun setThresholds(thresholds: StageThresholds) {
        preferences.saveThresholds(today(), thresholds)
    }

    private suspend fun progressOn(day: LocalDate): DayProgress {
        val goals = GoalHistory(dao.goalChanges().map { it.toDomain() })
        return DayProgress(day, dao.totalOn(day.key), goals.goalOn(day), preferences.stageHistory.first().on(day))
    }

    private fun goalHistory(): Flow<GoalHistory> =
        dao.observeGoalChanges().map { rows -> GoalHistory(rows.map { it.toDomain() }) }

    private fun today(): LocalDate = LocalDate.now(clock)

    /** Émet la date du jour, puis la nouvelle date à chaque passage de minuit. */
    private fun currentDay(): Flow<LocalDate> = flow {
        while (true) {
            val now = ZonedDateTime.now(clock)
            emit(now.toLocalDate())
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            // Vérifier chaque minute : delay s'arrête pendant la veille et ignore un changement de fuseau.
            delay((Duration.between(now, nextMidnight).toMillis() + 1_000).coerceAtMost(60_000))
        }
    }.distinctUntilChanged()
}

internal fun IntakeEntity.toDomain() = Intake(
    id = id,
    day = LocalDate.parse(day),
    time = Instant.ofEpochMilli(timestamp).atOffset(ZoneOffset.ofTotalSeconds(offsetSeconds)).toLocalTime(),
    amountMl = amountMl,
    vessel = Vessel.fromName(vessel),
)

private val LocalDate.key: String get() = toString()

private fun GoalChangeEntity.toDomain() = GoalChange(LocalDate.parse(effectiveFrom), goalMl)
