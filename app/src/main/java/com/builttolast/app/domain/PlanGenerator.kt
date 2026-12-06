package com.builttolast.app.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Phase(val label: String, val detail: String) {
    RAMP_UP("Building the habit", "Shorter, lighter sessions while the routine sticks. Leave 3 or 4 reps in the tank."),
    BUILD("Building", "Full sessions. Finish each set with about 2 good reps left in the tank."),
    DELOAD("Recovery week", "Fewer sets and about 10% lighter so your joints and muscles catch up. You'll come back stronger."),
}

enum class DayKind(val label: String) {
    FULL_A("Full body A"), FULL_B("Full body B"), UPPER("Upper body"), LOWER("Lower body"), ACTIVE("Cardio and core"),
}

data class PlannedExercise(
    val exercise: Exercise,
    val sets: Int,
    val repMin: Int,
    val repMax: Int,
    val restSeconds: Int,
    /** For cardio, minutes. For timed holds, seconds. */
    val duration: Int = 0,
) {
    val targetText: String
        get() = when (exercise.load) {
            LoadType.CARDIO -> "$duration min"
            LoadType.TIMED -> "$sets × ${repMin}–${repMax} sec"
            else -> "$sets × ${repMin}–${repMax}"
        }
}

data class PlannedSession(
    /** Position of this workout in the whole plan, counting from 0. */
    val sequence: Int,
    val week: Int,
    val slot: Int,
    val kind: DayKind,
    val phase: Phase,
    val minutes: Int,
    val exercises: List<PlannedExercise>,
) {
    val title: String get() = kind.label
}

/**
 * Builds the plan from the profile. The plan follows the workouts you actually do, not the
 * calendar: a missed day never skips a workout or moves you ahead, the next one simply waits.
 */
object PlanGenerator {

    const val WARM_UP_MINUTES = 5

    /** How many weeks the habit-building ramp lasts. */
    fun rampWeeks(p: Profile): Int = when (p.experience) {
        Experience.NEW -> 4
        Experience.RETURNING -> 3
        Experience.EXPERIENCED -> 2
    }

    /** Older lifters recover more slowly, so recovery weeks come more often. */
    fun deloadEvery(p: Profile): Int = if (p.age >= 50) 5 else 6

    fun phaseFor(p: Profile, week: Int): Phase {
        val ramp = rampWeeks(p)
        if (week <= ramp) return Phase.RAMP_UP
        val afterRamp = week - ramp
        return if (afterRamp % deloadEvery(p) == 0) Phase.DELOAD else Phase.BUILD
    }

    /** Session length grows from about half the target to the full target during the ramp. */
    fun minutesFor(p: Profile, week: Int): Int {
        val ramp = rampWeeks(p)
        val fraction = if (week > ramp) 1.0 else 0.5 + 0.5 * (week - 1).toDouble() / ramp
        return max(15, (p.minutesPerSession * fraction / 5).roundToInt() * 5).coerceAtMost(p.minutesPerSession.coerceAtLeast(15))
    }

    /** Lifting days are capped so older lifters get recovery; any extra days become cardio and core. */
    fun weekLayout(p: Profile): List<DayKind> {
        val days = p.daysPerWeek.coerceIn(1, 7)
        val maxLifting = if (p.age >= 65) 4 else 5
        val lifting = min(days, maxLifting)
        val liftDays = when (lifting) {
            1 -> listOf(DayKind.FULL_A)
            2 -> listOf(DayKind.FULL_A, DayKind.FULL_B)
            3 -> listOf(DayKind.FULL_A, DayKind.FULL_B, DayKind.FULL_A)
            4 -> listOf(DayKind.UPPER, DayKind.LOWER, DayKind.UPPER, DayKind.LOWER)
            else -> listOf(DayKind.UPPER, DayKind.LOWER, DayKind.FULL_A, DayKind.UPPER, DayKind.LOWER)
        }
        return liftDays + List(days - lifting) { DayKind.ACTIVE }
    }

    private fun patternsFor(kind: DayKind): List<Pattern> = when (kind) {
        DayKind.FULL_A -> listOf(
            Pattern.SQUAT, Pattern.HORIZONTAL_PUSH, Pattern.VERTICAL_PULL, Pattern.HINGE,
            Pattern.VERTICAL_PUSH, Pattern.CORE, Pattern.BICEPS, Pattern.CALVES,
        )
        DayKind.FULL_B -> listOf(
            Pattern.HINGE, Pattern.VERTICAL_PUSH, Pattern.HORIZONTAL_PULL, Pattern.LUNGE,
            Pattern.HORIZONTAL_PUSH, Pattern.CORE, Pattern.TRICEPS, Pattern.LEG_CURL,
        )
        DayKind.UPPER -> listOf(
            Pattern.HORIZONTAL_PUSH, Pattern.VERTICAL_PULL, Pattern.VERTICAL_PUSH, Pattern.HORIZONTAL_PULL,
            Pattern.BICEPS, Pattern.TRICEPS, Pattern.CORE,
        )
        DayKind.LOWER -> listOf(
            Pattern.SQUAT, Pattern.HINGE, Pattern.LUNGE, Pattern.LEG_CURL, Pattern.CORE, Pattern.CALVES,
        )
        DayKind.ACTIVE -> listOf(Pattern.CARDIO, Pattern.CORE, Pattern.CORE)
    }

    data class Prescription(val sets: Int, val repMin: Int, val repMax: Int, val rest: Int)

    fun prescription(p: Profile, ex: Exercise, phase: Phase): Prescription {
        val older = p.age >= 50
        var (repMin, repMax) = when {
            ex.load == LoadType.TIMED -> 20 to 40
            ex.pattern == Pattern.CORE || ex.pattern == Pattern.CALVES -> 10 to 15
            !ex.compound -> 10 to 15
            p.focus == GoalFocus.GET_STRONGER -> if (older) 6 to 10 else 5 to 8
            p.focus == GoalFocus.LOSE_FAT || p.focus == GoalFocus.GENERAL_FITNESS -> 10 to 15
            else -> 8 to 12
        }
        if (ex.id == "pullup") { repMin = 3; repMax = 8 }
        var sets = if (ex.compound) 3 else 2
        if (p.focus == GoalFocus.BUILD_MUSCLE && !ex.compound && ex.pattern != Pattern.CORE) sets = 3
        val rest = when {
            ex.compound && p.focus == GoalFocus.GET_STRONGER -> 150
            ex.compound -> if (older) 105 else 90
            else -> if (older) 75 else 60
        }
        when (phase) {
            Phase.RAMP_UP -> sets = max(1, sets - 1)
            Phase.DELOAD -> sets = max(1, sets - 1)
            Phase.BUILD -> Unit
        }
        return Prescription(sets, repMin, repMax, rest)
    }

    /** Minutes an exercise takes: about 40 seconds per set plus rest, plus a minute to set up. */
    fun minutesFor(pe: PlannedExercise): Double =
        if (pe.exercise.load == LoadType.CARDIO) pe.duration.toDouble()
        else 1.0 + pe.sets * (40 + pe.restSeconds) / 60.0

    /**
     * Picks the exercise for a pattern. Exercises rotate every four weeks, and A and B days use
     * different choices where there is more than one, so workouts vary without changing so often
     * that progress can't be measured.
     */
    fun choose(pattern: Pattern, p: Profile, week: Int, variant: Int, used: Set<String>, swaps: Map<String, String>): Exercise? {
        val options = ExerciseCatalog.available(pattern, p.equipment).filter { it.id !in used }
        if (options.isEmpty()) return null
        // Joint-friendly first: beginners and people 65+ skip the heavy barbell squat and dips.
        val filtered = options.filter {
            !((p.experience == Experience.NEW || p.age >= 65) && (it.id == "back_squat" || it.id == "dips"))
        }.ifEmpty { options }
        val block = (week - 1) / 4
        val pick = filtered[(variant + block) % min(filtered.size, 2)]
        val swapped = swaps[pick.id]?.let { ExerciseCatalog.get(it) }
        return if (swapped != null && p.equipment.containsAll(swapped.requires) && swapped.id !in used) swapped else pick
    }

    fun session(p: Profile, sequence: Int, swaps: Map<String, String> = emptyMap()): PlannedSession {
        val layout = weekLayout(p)
        val week = sequence / layout.size + 1
        val slot = sequence % layout.size
        val kind = layout[slot]
        val phase = phaseFor(p, week)
        val minutes = minutesFor(p, week)
        val budget = (minutes - WARM_UP_MINUTES).toDouble()
        // Second time the same day kind shows up in a week, use the other variant.
        val variant = layout.take(slot).count { it == kind } + if (kind == DayKind.FULL_B) 1 else 0

        val chosen = mutableListOf<PlannedExercise>()
        val used = mutableSetOf<String>()
        var spent = 0.0

        if (kind == DayKind.ACTIVE) {
            val cardioMinutes = max(10, ((budget * 0.6) / 5).roundToInt() * 5)
            choose(Pattern.CARDIO, p, week, 0, used, swaps)?.let {
                chosen += PlannedExercise(it, 1, 1, 1, 0, duration = cardioMinutes)
                used += it.id
                spent += cardioMinutes
            }
        }

        val patterns = patternsFor(kind).filter { it != Pattern.CARDIO }
        for ((i, pattern) in patterns.withIndex()) {
            if (chosen.size >= 8) break
            val ex = choose(pattern, p, week, variant + i, used, swaps) ?: continue
            val rx = prescription(p, ex, phase)
            val pe = PlannedExercise(ex, rx.sets, rx.repMin, rx.repMax, rx.rest)
            val cost = minutesFor(pe)
            // Always keep at least three exercises, even in short ramp-up sessions.
            if (spent + cost > budget && chosen.count { it.exercise.load != LoadType.CARDIO } >= 3) continue
            chosen += pe
            used += ex.id
            spent += cost
        }

        // Fat loss and general fitness get an easy cardio finisher when there is time left.
        if (kind != DayKind.ACTIVE && (p.focus == GoalFocus.LOSE_FAT || p.focus == GoalFocus.GENERAL_FITNESS)) {
            val left = ((budget - spent) / 5).toInt() * 5
            if (left >= 10) {
                choose(Pattern.CARDIO, p, week, 0, used, swaps)?.let {
                    chosen += PlannedExercise(it, 1, 1, 1, 0, duration = min(left, 20))
                }
            }
        }
        return PlannedSession(sequence, week, slot, kind, phase, minutes, chosen)
    }

    /** All exercises that could replace this one: same pattern, equipment you have. */
    fun alternatives(ex: Exercise, p: Profile): List<Exercise> =
        ExerciseCatalog.available(ex.pattern, p.equipment).filter { it.id != ex.id }
}
