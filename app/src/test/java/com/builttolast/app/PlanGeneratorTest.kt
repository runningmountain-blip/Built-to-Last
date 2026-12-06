package com.builttolast.app

import com.builttolast.app.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanGeneratorTest {

    private val peter = Profile(
        age = 60, sex = Sex.MALE, heightCm = 188.0, bodyWeight = 215.0, unit = WeightUnit.LB,
        experience = Experience.RETURNING,
        equipment = setOf(Equipment.FLOOR_SPACE, Equipment.DUMBBELLS, Equipment.BENCH, Equipment.PULLUP_BAR),
        trainingDays = setOf(1, 3, 5), minutesPerSession = 45, workoutHour = 7, workoutMinute = 0,
        goalMode = GoalMode.TARGET, focus = GoalFocus.BUILD_MUSCLE, targetMonths = 12, startEpochDay = 0,
    )

    @Test fun everyExerciseUsesOnlyOwnedEquipment() {
        for (seq in 0 until 60) {
            val s = PlanGenerator.session(peter, seq)
            assertTrue("session $seq is empty", s.exercises.size >= 3)
            s.exercises.forEach { assertTrue(it.exercise.name, peter.equipment.containsAll(it.exercise.requires)) }
        }
    }

    @Test fun rampUpSessionsAreShorterAndGrow() {
        val first = PlanGenerator.session(peter, 0)
        val later = PlanGenerator.session(peter, 3 * 5)
        assertEquals(Phase.RAMP_UP, first.phase)
        assertTrue(first.minutes < later.minutes)
        assertEquals(45, later.minutes)
    }

    @Test fun deloadComesEveryFifthWeekAfterRampForOver50() {
        // Returning: 3 ramp weeks, then deload in week 3 + 5 = 8.
        assertEquals(Phase.DELOAD, PlanGenerator.phaseFor(peter, 8))
        assertEquals(Phase.BUILD, PlanGenerator.phaseFor(peter, 7))
    }

    @Test fun sessionsFitTheTimeBudgetRoughly() {
        for (seq in 15 until 30) {
            val s = PlanGenerator.session(peter, seq)
            val total = s.exercises.sumOf { PlanGenerator.minutesFor(it) } + PlanGenerator.WARM_UP_MINUTES
            assertTrue("session $seq is ${total} min", total <= s.minutes + 12)
        }
    }

    @Test fun bodyweightOnlyStillBuildsAPlan() {
        val p = peter.copy(equipment = setOf(Equipment.FLOOR_SPACE), trainingDays = setOf(1, 2, 3, 4, 5, 6))
        val s = PlanGenerator.session(p, 0)
        assertTrue(s.exercises.isNotEmpty())
        assertEquals(6, PlanGenerator.weekLayout(p).size)
        assertEquals(DayKind.ACTIVE, PlanGenerator.weekLayout(p).last())
    }

    @Test fun progressionAddsWeightAfterTopOfRange() {
        val ex = ExerciseCatalog.get("db_bench")!!
        val pe = PlannedExercise(ex, 3, 8, 12, 90)
        val hist = listOf(List(3) { LoggedSet(1, "db_bench", 40.0, 12) })
        assertEquals(45.0, Progression.suggest(pe, peter, hist, false).weight!!, 0.01)
        val notYet = listOf(listOf(LoggedSet(1, "db_bench", 40.0, 12), LoggedSet(1, "db_bench", 40.0, 10)))
        assertEquals(40.0, Progression.suggest(pe, peter, notYet, false).weight!!, 0.01)
    }

    @Test fun startingWeightsAreCautious() {
        val ex = ExerciseCatalog.get("db_bench")!!
        val w = Progression.startingWeight(ex, peter)!!
        assertTrue("$w", w in 10.0..30.0)
    }

    @Test fun streakForgivesOneMissedDay() {
        val monday = Habit.weekStart(20000)
        val days = listOf(monday - 7, monday - 5, monday - 14, monday - 12, monday - 10)
        assertEquals(2, Habit.weeklyStreak(days, 3, monday + 1))
    }

    @Test fun outlookHasHonestRanges() {
        val o = OutlookCalculator.outlook(peter)
        assertTrue(o.points.any { it.contains("lean mass") })
    }
}
