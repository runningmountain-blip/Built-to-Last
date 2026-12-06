package com.builttolast.app.domain

/*
 * Plain Kotlin models. Nothing in the domain package depends on Android,
 * so the plan generator and progression rules can be unit tested on any JVM.
 */

enum class Sex(val label: String) { MALE("Male"), FEMALE("Female") }

enum class Experience(val label: String, val detail: String) {
    NEW("New to lifting", "Little or no time in a gym"),
    RETURNING("Returning after a break", "Trained before, on and off"),
    EXPERIENCED("Training consistently", "Lifting regularly for the past year"),
}

enum class WeightUnit(val label: String) { LB("lb"), KG("kg") }

enum class GoalMode { TIME_BASED, TARGET }

enum class GoalFocus(val label: String, val detail: String) {
    GENERAL_FITNESS("Feel fitter overall", "Strength, stamina and moving well"),
    BUILD_MUSCLE("Build muscle", "Look more muscular and defined"),
    GET_STRONGER("Get stronger", "Lift more on the main lifts"),
    LOSE_FAT("Lose fat", "Keep muscle while getting leaner"),
}

enum class Equipment(val label: String, val hint: String) {
    FLOOR_SPACE("Floor space or a mat", "Room for sit-ups, planks and push-ups"),
    DUMBBELLS("Dumbbells", "A set or adjustable pair"),
    BENCH("Bench", "Flat or adjustable"),
    BENCH_PRESS("Bench press station", "A bench with a bar rack"),
    BARBELL("Barbell and plates", ""),
    SQUAT_RACK("Squat or power rack", ""),
    PULLUP_BAR("Pull-up bar", ""),
    DIP_BARS("Dip bars", ""),
    CABLE_MACHINE("Cable machine or lat pulldown", "Pulldowns, cable rows, pushdowns"),
    LEG_MACHINES("Leg machines", "Leg press, leg curl, leg extension"),
    UPPER_MACHINES("Upper-body machines", "Chest press, seated row, shoulder press"),
    KETTLEBELL("Kettlebell", ""),
    RESISTANCE_BANDS("Resistance bands", ""),
    AB_WHEEL("Ab wheel", ""),
    CARDIO("Cardio machine", "Treadmill, bike, rower or elliptical"),
}

/** Days are ISO numbers: 1 = Monday … 7 = Sunday. */
data class Profile(
    val age: Int,
    val sex: Sex,
    val heightCm: Double,
    val bodyWeight: Double,
    val unit: WeightUnit,
    val experience: Experience,
    val equipment: Set<Equipment>,
    val trainingDays: Set<Int>,
    val minutesPerSession: Int,
    val workoutHour: Int,
    val workoutMinute: Int,
    val goalMode: GoalMode,
    val focus: GoalFocus,
    val targetMonths: Int,
    val startEpochDay: Long,
) {
    val daysPerWeek: Int get() = trainingDays.size.coerceAtLeast(1)

    /** Body weight in pounds, whatever unit the user picked. */
    val bodyWeightLb: Double get() = if (unit == WeightUnit.LB) bodyWeight else bodyWeight * 2.20462
}
