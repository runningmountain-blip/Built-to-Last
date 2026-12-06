package com.builttolast.app.domain

import kotlin.math.floor
import kotlin.math.max

/** One logged set, as the progression rules need it. */
data class LoggedSet(
    val sessionId: Long,
    val exerciseId: String,
    val weight: Double?,
    val reps: Int?,
)

data class Suggestion(val weight: Double?, val note: String)

/**
 * Double progression: stay at a weight until you reach the top of the rep range on every set,
 * then add the smallest step. Starting weights are cautious guesses scaled for age, sex and
 * experience, so the first session is about finding the right weight, not testing a max.
 */
object Progression {

    fun ageFactor(age: Int): Double = when {
        age < 40 -> 1.0
        age < 50 -> 0.95
        age < 60 -> 0.88
        age < 70 -> 0.8
        else -> 0.7
    }

    fun experienceFactor(e: Experience): Double = when (e) {
        Experience.NEW -> 0.55
        Experience.RETURNING -> 0.7
        Experience.EXPERIENCED -> 0.9
    }

    fun increment(load: LoadType, unit: WeightUnit): Double = when (unit) {
        WeightUnit.LB -> when (load) {
            LoadType.MACHINE -> 10.0
            LoadType.KETTLEBELL -> 8.0
            else -> 5.0
        }
        WeightUnit.KG -> when (load) {
            LoadType.MACHINE -> 5.0
            LoadType.KETTLEBELL -> 4.0
            LoadType.DUMBBELL -> 2.0
            else -> 2.5
        }
    }

    fun minimum(load: LoadType, unit: WeightUnit): Double = when (load) {
        LoadType.BARBELL -> if (unit == WeightUnit.LB) 45.0 else 20.0
        LoadType.DUMBBELL -> if (unit == WeightUnit.LB) 5.0 else 2.0
        LoadType.KETTLEBELL -> if (unit == WeightUnit.LB) 18.0 else 8.0
        else -> if (unit == WeightUnit.LB) 10.0 else 5.0
    }

    fun isWeighted(ex: Exercise): Boolean =
        ex.load == LoadType.BARBELL || ex.load == LoadType.DUMBBELL ||
            ex.load == LoadType.MACHINE || ex.load == LoadType.KETTLEBELL

    fun roundDown(weight: Double, ex: Exercise, unit: WeightUnit): Double {
        val step = increment(ex.load, unit)
        return max(minimum(ex.load, unit), floor(weight / step) * step)
    }

    fun startingWeight(ex: Exercise, p: Profile): Double? {
        if (!isWeighted(ex)) return null
        val sex = if (p.sex == Sex.FEMALE) 0.6 else 1.0
        val raw = p.bodyWeight * ex.startFactor * sex * experienceFactor(p.experience) * ageFactor(p.age)
        return roundDown(raw, ex, p.unit)
    }

    /**
     * @param history this exercise's sets from earlier sessions, grouped by session, most recent first.
     * @param lighter true on an easy day, a recovery week or the first session back after a long gap.
     */
    fun suggest(
        planned: PlannedExercise,
        p: Profile,
        history: List<List<LoggedSet>>,
        lighter: Boolean,
    ): Suggestion {
        val ex = planned.exercise
        val last = history.firstOrNull().orEmpty().filter { (it.reps ?: 0) > 0 }

        if (!isWeighted(ex)) {
            if (ex.load == LoadType.CARDIO) return Suggestion(null, "Easy pace. Log the minutes you did.")
            if (last.isEmpty()) return Suggestion(null, "Find a version you can do with good form for the target.")
            val reps = last.mapNotNull { it.reps }
            val unitWord = if (ex.load == LoadType.TIMED) "sec" else "reps"
            return if (reps.all { it >= planned.repMax })
                Suggestion(null, "Top of the range last time (${reps.joinToString()} $unitWord). Try a harder version or slower reps.")
            else
                Suggestion(null, "Last time: ${reps.joinToString()} $unitWord. Aim for one more on a set or two.")
        }

        val unit = p.unit.label
        if (last.isEmpty() || last.all { it.weight == null }) {
            val start = startingWeight(ex, p)
            val w = if (lighter && start != null) roundDown(start * 0.9, ex, p.unit) else start
            return Suggestion(
                w,
                "Starting guess. Use a weight you could lift about ${planned.repMax + 3} times, and change it freely.",
            )
        }

        val lastWeight = last.mapNotNull { it.weight }.maxOrNull() ?: 0.0
        val atWeight = last.filter { it.weight == lastWeight }
        val step = increment(ex.load, p.unit)
        val hitTop = atWeight.size >= planned.sets && atWeight.all { (it.reps ?: 0) >= planned.repMax }
        val missedLow = atWeight.any { (it.reps ?: 0) < planned.repMin }
        val previous = history.getOrNull(1).orEmpty()
        val missedTwice = missedLow && previous.any { it.weight == lastWeight && (it.reps ?: 0) < planned.repMin }

        var (weight, note) = when {
            hitTop -> (lastWeight + step) to "You hit ${planned.repMax} on every set. Up ${fmt(step)} $unit."
            missedTwice -> roundDown(lastWeight - step, ex, p.unit) to "Below the range twice, so a little lighter to build back up."
            else -> lastWeight to "Same weight as last time (${atWeight.mapNotNull { it.reps }.joinToString()} reps). Aim for one more rep."
        }
        if (lighter) {
            weight = roundDown(weight * 0.9, ex, p.unit)
            note = "Lighter today (about 10% off). $note"
        }
        return Suggestion(weight, note)
    }

    fun fmt(w: Double): String = if (w % 1.0 == 0.0) w.toLong().toString() else "%.1f".format(w)
}
