package com.builttolast.app.domain

/** Streaks and missed-day rules. Day numbers are epoch days (days since 1 Jan 1970). */
object Habit {

    /** Days off after which the next workout is a lighter "welcome back" session. */
    const val COMEBACK_GAP_DAYS = 10

    /** Monday of the week containing this day. 1 Jan 1970 was a Thursday. */
    fun weekStart(epochDay: Long): Long = epochDay - Math.floorMod(epochDay + 3, 7L)

    /** The forgiving weekly target: one fewer than planned still counts, so one bad day never breaks a streak. */
    fun weeklyTarget(daysPerWeek: Int): Int = if (daysPerWeek <= 2) 1 else daysPerWeek - 1

    /**
     * Weeks in a row that met the weekly target. The current week adds to the streak once it is met,
     * and never breaks it while it is still in progress.
     */
    fun weeklyStreak(workoutDays: List<Long>, daysPerWeek: Int, today: Long): Int {
        val perWeek = workoutDays.groupingBy { weekStart(it) }.eachCount()
        val target = weeklyTarget(daysPerWeek)
        var week = weekStart(today)
        var streak = if ((perWeek[week] ?: 0) >= target) 1 else 0
        week -= 7
        while ((perWeek[week] ?: 0) >= target) {
            streak++
            week -= 7
        }
        return streak
    }

    fun isComeback(lastWorkoutDay: Long?, today: Long): Boolean =
        lastWorkoutDay != null && today - lastWorkoutDay >= COMEBACK_GAP_DAYS

    fun workoutsThisWeek(workoutDays: List<Long>, today: Long): Int =
        workoutDays.count { weekStart(it) == weekStart(today) }
}
