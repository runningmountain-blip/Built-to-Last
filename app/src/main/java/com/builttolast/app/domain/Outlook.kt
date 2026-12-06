package com.builttolast.app.domain

import kotlin.math.min
import kotlin.math.roundToInt

data class Outlook(val headline: String, val points: List<String>, val sources: List<String>)

/**
 * Honest, research-based ranges. They are averages from studies, not promises, and the app
 * says so. Sources:
 *  - Peterson MD et al. 2011, Med Sci Sports Exerc: adults 50+ gained about 1.1 kg of lean mass
 *    on average over about 20 weeks of resistance training.
 *  - Peterson MD et al. 2010, Ageing Res Rev: strength rose roughly 24–33% depending on the lift.
 *  - Fat loss of about 0.5–1% of body weight per week is a common guideline and needs a calorie
 *    deficit; long-term averages including slow weeks are lower, so the low end is used.
 */
object OutlookCalculator {

    val sources = listOf(
        "Peterson et al. 2011, Medicine & Science in Sports & Exercise (lean mass in adults 50+)",
        "Peterson et al. 2010, Ageing Research Reviews (strength in older adults)",
    )

    fun outlook(p: Profile): Outlook {
        val months = if (p.goalMode == GoalMode.TARGET) p.targetMonths.coerceIn(1, 36) else 6
        val weekly = p.daysPerWeek * p.minutesPerSession
        val consistency = when {
            p.daysPerWeek <= 1 -> 0.5
            p.daysPerWeek == 2 -> 0.85
            else -> 1.0
        }
        val unit = p.unit
        val kgToUnit = if (unit == WeightUnit.LB) 2.20462 else 1.0

        // Lean mass: about 0.15–0.4 kg a month for the first 6 months, half that afterward.
        val firstMonths = min(months, 6)
        val laterMonths = (months - 6).coerceAtLeast(0)
        val ageBoost = if (p.age < 50) 1.3 else 1.0
        val sexScale = if (p.sex == Sex.FEMALE) 0.7 else 1.0
        val leanLow = (0.15 * firstMonths + 0.07 * laterMonths) * consistency * sexScale * kgToUnit
        val leanHigh = (0.4 * firstMonths + 0.2 * laterMonths) * consistency * sexScale * ageBoost * kgToUnit

        val strength = when {
            months <= 3 -> "10–20%"
            months <= 6 -> "20–30%"
            months <= 12 -> "25–40%"
            else -> "30–50%"
        }

        val points = mutableListOf<String>()
        points += "Your plan: ${p.daysPerWeek} day${if (p.daysPerWeek == 1) "" else "s"} a week, ${p.minutesPerSession} minutes each, about $weekly minutes a week once the ramp-up is done."
        points += "Strength: main lifts typically $strength stronger in $months months. Returning lifters often land at the top end early, then gains slow."
        when (p.focus) {
            GoalFocus.BUILD_MUSCLE, GoalFocus.GENERAL_FITNESS, GoalFocus.GET_STRONGER ->
                points += "Muscle: roughly ${r(leanLow)}–${r(leanHigh)} ${unit.label} of lean mass in $months months. Adults over 50 averaged about 2.4 lb (1.1 kg) in 5 months in research. Visible change also comes from losing fat around it."
            GoalFocus.LOSE_FAT -> {
                val weeks = months * 4.33
                val low = p.bodyWeight * 0.0025 * weeks * consistency
                val high = p.bodyWeight * 0.0075 * weeks * consistency
                val cap = p.bodyWeight * 0.2
                points += "Fat loss: about ${r(min(low, cap))}–${r(min(high, cap))} ${unit.label} in $months months, but only with a steady calorie deficit. Training alone keeps muscle; eating less is what removes fat."
            }
        }
        if (p.daysPerWeek <= 1) points += "One day a week keeps what you have more than it builds. Expect the low end, and two days makes a big difference."
        if (p.age >= 50) points += "At ${p.age}, progress is slower than at 30, but strength training still works well. Recovery weeks and a slower ramp are built in."
        points += "These are typical ranges from studies, not promises. Sleep, protein and consistency move you within them."

        val headline = when (p.goalMode) {
            GoalMode.TARGET -> "What's realistic in $months months"
            GoalMode.TIME_BASED -> "What to expect in 6 months"
        }
        return Outlook(headline, points, sources)
    }

    private fun r(v: Double): String = if (v < 10) "%.1f".format(v) else v.roundToInt().toString()
}
