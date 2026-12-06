package com.builttolast.app.data

import com.builttolast.app.domain.Equipment
import com.builttolast.app.domain.Experience
import com.builttolast.app.domain.GoalFocus
import com.builttolast.app.domain.GoalMode
import com.builttolast.app.domain.Profile
import com.builttolast.app.domain.Sex
import com.builttolast.app.domain.WeightUnit

private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: fallback

fun ProfileEntity.toDomain(): Profile = Profile(
    age = age,
    sex = enumOr(sex, Sex.MALE),
    heightCm = heightCm,
    bodyWeight = bodyWeight,
    unit = enumOr(unit, WeightUnit.LB),
    experience = enumOr(experience, Experience.RETURNING),
    equipment = equipment.split(',').filter { it.isNotBlank() }
        .mapNotNull { n -> Equipment.entries.firstOrNull { it.name == n } }.toSet(),
    trainingDays = trainingDays.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet(),
    minutesPerSession = minutesPerSession,
    workoutHour = workoutHour,
    workoutMinute = workoutMinute,
    goalMode = enumOr(goalMode, GoalMode.TIME_BASED),
    focus = enumOr(focus, GoalFocus.GENERAL_FITNESS),
    targetMonths = targetMonths,
    startEpochDay = startEpochDay,
)

fun Profile.toEntity(): ProfileEntity = ProfileEntity(
    age = age,
    sex = sex.name,
    heightCm = heightCm,
    bodyWeight = bodyWeight,
    unit = unit.name,
    experience = experience.name,
    equipment = equipment.joinToString(",") { it.name },
    trainingDays = trainingDays.sorted().joinToString(","),
    minutesPerSession = minutesPerSession,
    workoutHour = workoutHour,
    workoutMinute = workoutMinute,
    goalMode = goalMode.name,
    focus = focus.name,
    targetMonths = targetMonths,
    startEpochDay = startEpochDay,
)
