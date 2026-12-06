package com.builttolast.app.domain

import com.builttolast.app.domain.Equipment.*

enum class Pattern(val label: String) {
    SQUAT("Squat"),
    HINGE("Hip hinge"),
    LUNGE("Single leg"),
    LEG_CURL("Hamstrings"),
    HORIZONTAL_PUSH("Chest press"),
    VERTICAL_PUSH("Overhead press"),
    HORIZONTAL_PULL("Row"),
    VERTICAL_PULL("Pull-down"),
    BICEPS("Biceps"),
    TRICEPS("Triceps"),
    CALVES("Calves"),
    CORE("Core"),
    CARDIO("Cardio"),
}

enum class LoadType {
    /** Total bar weight. */
    BARBELL,
    /** Weight of one dumbbell (one in each hand, or one held in both hands). */
    DUMBBELL,
    MACHINE,
    KETTLEBELL,
    /** Reps only. */
    BODYWEIGHT,
    /** Held for time, logged in seconds. */
    TIMED,
    /** Logged in minutes. */
    CARDIO,
}

enum class Muscle(val label: String) {
    LEGS("Legs"), GLUTES_HAMSTRINGS("Glutes & hamstrings"), CHEST("Chest"), SHOULDERS("Shoulders"),
    BACK("Back"), ARMS("Arms"), CORE("Core"), CARDIO("Cardio"),
}

data class Exercise(
    val id: String,
    val name: String,
    val pattern: Pattern,
    val muscle: Muscle,
    val load: LoadType,
    /** All of these are needed. Empty means no equipment at all. */
    val requires: Set<Equipment>,
    /** Rough starting load as a fraction of body weight for a trained man; scaled down elsewhere. */
    val startFactor: Double = 0.0,
    val howTo: String,
    val cues: List<String>,
    /** A compound lift gets fewer reps and longer rest. */
    val compound: Boolean = false,
) {
    /** A YouTube search for a form demo. It always works, unlike a single video link that can disappear. */
    val videoUrl: String
        get() = "https://www.youtube.com/results?search_query=" +
            ("how to " + name + " proper form").replace(" ", "+")
}

object ExerciseCatalog {

    /** In each pattern, earlier exercises are preferred: they are the more joint-friendly choices. */
    val all: List<Exercise> = listOf(
        // ---------- Squat ----------
        Exercise(
            "goblet_squat", "Goblet squat", Pattern.SQUAT, Muscle.LEGS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.22,
            "Hold one dumbbell upright against your chest. Sit down between your heels as deep as is comfortable, then stand back up.",
            listOf("Chest up, elbows inside the knees", "Knees track over the toes", "Push the floor away to stand"),
            compound = true,
        ),
        Exercise(
            "leg_press", "Leg press", Pattern.SQUAT, Muscle.LEGS, LoadType.MACHINE, setOf(LEG_MACHINES), 0.9,
            "Feet shoulder-width on the platform. Lower until your knees are near 90 degrees, then press back up without locking the knees hard.",
            listOf("Keep your lower back on the pad", "Don't let the knees cave in", "Smooth, controlled lowering"),
            compound = true,
        ),
        Exercise(
            "back_squat", "Barbell back squat", Pattern.SQUAT, Muscle.LEGS, LoadType.BARBELL, setOf(BARBELL, SQUAT_RACK), 0.55,
            "Bar across your upper back, feet about shoulder-width. Sit down and back to a depth you control, then drive up.",
            listOf("Brace your stomach before each rep", "Knees follow the toes", "Use the rack safety bars"),
            compound = true,
        ),
        Exercise(
            "kb_goblet_squat", "Kettlebell goblet squat", Pattern.SQUAT, Muscle.LEGS, LoadType.KETTLEBELL, setOf(KETTLEBELL), 0.2,
            "Hold the kettlebell by the horns at your chest and squat between your heels.",
            listOf("Chest up", "Heels down", "Stand tall at the top"),
            compound = true,
        ),
        Exercise(
            "box_squat_bw", "Bodyweight squat to a chair", Pattern.SQUAT, Muscle.LEGS, LoadType.BODYWEIGHT, emptySet(),
            howTo = "Stand in front of a chair. Sit back until you lightly touch it, then stand up without using your hands.",
            cues = listOf("Arms forward for balance", "Touch, don't plop", "Lower the chair height as you improve"),
            compound = true,
        ),

        // ---------- Hinge ----------
        Exercise(
            "db_rdl", "Dumbbell Romanian deadlift", Pattern.HINGE, Muscle.GLUTES_HAMSTRINGS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.2,
            "Hold dumbbells in front of your thighs. With soft knees, push your hips back and slide the weights down your legs until you feel a hamstring stretch, then stand up.",
            listOf("Flat back the whole time", "Hips go back, not down", "Weights stay close to the legs"),
            compound = true,
        ),
        Exercise(
            "bb_rdl", "Barbell Romanian deadlift", Pattern.HINGE, Muscle.GLUTES_HAMSTRINGS, LoadType.BARBELL, setOf(BARBELL), 0.5,
            "Start standing with the bar. Push your hips back, slide the bar to just below the knees, then squeeze your glutes to stand.",
            listOf("Flat back", "Bar touches the legs", "Stop when the hamstrings are tight"),
            compound = true,
        ),
        Exercise(
            "kb_deadlift", "Kettlebell deadlift", Pattern.HINGE, Muscle.GLUTES_HAMSTRINGS, LoadType.KETTLEBELL, setOf(KETTLEBELL), 0.3,
            "Kettlebell between your feet. Hinge down, grab the handle with a flat back and stand up tall.",
            listOf("Hips back first", "Arms are just hooks", "Squeeze the glutes at the top"),
            compound = true,
        ),
        Exercise(
            "glute_bridge", "Glute bridge", Pattern.HINGE, Muscle.GLUTES_HAMSTRINGS, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "Lie on your back with knees bent and feet flat. Push through your heels to lift your hips, pause, and lower.",
            cues = listOf("Squeeze the glutes at the top", "Ribs down, don't arch", "Pause one second"),
            compound = true,
        ),

        // ---------- Single leg ----------
        Exercise(
            "db_split_squat", "Dumbbell split squat", Pattern.LUNGE, Muscle.LEGS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.1,
            "One foot forward, one back. Lower the back knee toward the floor, then push up through the front foot. Do all reps, then switch legs.",
            listOf("Hold something for balance if needed", "Front knee over the foot", "Torso tall"),
        ),
        Exercise(
            "reverse_lunge", "Reverse lunge", Pattern.LUNGE, Muscle.LEGS, LoadType.BODYWEIGHT, emptySet(),
            howTo = "Step one foot back and lower the back knee toward the floor. Push through the front foot to return. Alternate legs.",
            cues = listOf("Stepping back is easier on the knees than forward", "Short, controlled steps", "Use a wall for balance"),
        ),
        Exercise(
            "step_up", "Step-up onto a bench", Pattern.LUNGE, Muscle.LEGS, LoadType.BODYWEIGHT, setOf(BENCH),
            howTo = "Place one foot on a sturdy bench and step up by pushing through that foot. Step down slowly. Do all reps, then switch.",
            cues = listOf("Drive through the heel on the bench", "Don't push off the back foot", "Start with a low step"),
        ),

        // ---------- Hamstrings ----------
        Exercise(
            "leg_curl", "Leg curl machine", Pattern.LEG_CURL, Muscle.GLUTES_HAMSTRINGS, LoadType.MACHINE, setOf(LEG_MACHINES), 0.22,
            "Set the pad just above your heels. Curl your heels toward your glutes, then lower slowly.",
            listOf("Slow on the way down", "Hips stay on the pad", "Full range"),
        ),
        Exercise(
            "band_leg_curl", "Band leg curl", Pattern.LEG_CURL, Muscle.GLUTES_HAMSTRINGS, LoadType.BODYWEIGHT, setOf(RESISTANCE_BANDS, FLOOR_SPACE),
            howTo = "Anchor a band low, loop it around your ankles while lying face down, and curl your heels toward your glutes.",
            cues = listOf("Hips pressed into the floor", "Slow lowering"),
        ),

        // ---------- Horizontal push ----------
        Exercise(
            "db_bench", "Dumbbell bench press", Pattern.HORIZONTAL_PUSH, Muscle.CHEST, LoadType.DUMBBELL, setOf(DUMBBELLS, BENCH), 0.18,
            "Lie on the bench with a dumbbell in each hand over your chest. Lower them to the sides of your chest, then press up.",
            listOf("Elbows about 45 degrees from your body", "Shoulder blades pinched back", "Feet planted"),
            compound = true,
        ),
        Exercise(
            "machine_chest_press", "Machine chest press", Pattern.HORIZONTAL_PUSH, Muscle.CHEST, LoadType.MACHINE, setOf(UPPER_MACHINES), 0.4,
            "Set the seat so the handles are at mid-chest. Press forward, then return slowly.",
            listOf("Shoulders back and down", "Don't lock the elbows hard", "Slow return"),
            compound = true,
        ),
        Exercise(
            "bb_bench", "Barbell bench press", Pattern.HORIZONTAL_PUSH, Muscle.CHEST, LoadType.BARBELL, setOf(BARBELL, BENCH_PRESS), 0.5,
            "Lie under the bar with eyes beneath it. Lower the bar to mid-chest with control, then press it back up.",
            listOf("Use a spotter or safety arms", "Elbows tucked a little", "Feet planted, glutes on the bench"),
            compound = true,
        ),
        Exercise(
            "pushup", "Push-up", Pattern.HORIZONTAL_PUSH, Muscle.CHEST, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "Hands a little wider than your shoulders, body in a straight line. Lower your chest toward the floor and push back up. Use a bench or counter for hands-elevated push-ups if needed.",
            cues = listOf("Straight line from head to heels", "Elbows angle back, not out", "Raise the hands to make it easier"),
            compound = true,
        ),
        Exercise(
            "dips", "Dips", Pattern.HORIZONTAL_PUSH, Muscle.CHEST, LoadType.BODYWEIGHT, setOf(DIP_BARS),
            howTo = "Support yourself on the bars with straight arms. Lower until your upper arms are about level with the floor, then press up.",
            cues = listOf("Stop before the shoulders feel strained", "Slight forward lean", "Use your feet for help if needed"),
            compound = true,
        ),

        // ---------- Vertical push ----------
        Exercise(
            "db_shoulder_press", "Seated dumbbell shoulder press", Pattern.VERTICAL_PUSH, Muscle.SHOULDERS, LoadType.DUMBBELL, setOf(DUMBBELLS, BENCH), 0.11,
            "Sit on a bench with the back upright. Press the dumbbells from shoulder height to overhead, then lower.",
            listOf("Ribs down, don't arch your back", "Palms can face each other if that feels better", "Press slightly in front of your head"),
            compound = true,
        ),
        Exercise(
            "machine_shoulder_press", "Machine shoulder press", Pattern.VERTICAL_PUSH, Muscle.SHOULDERS, LoadType.MACHINE, setOf(UPPER_MACHINES), 0.28,
            "Set the seat so the handles start at shoulder height. Press up and lower with control.",
            listOf("Back against the pad", "Smooth reps"),
            compound = true,
        ),
        Exercise(
            "standing_db_press", "Standing dumbbell press", Pattern.VERTICAL_PUSH, Muscle.SHOULDERS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.1,
            "Stand tall and press the dumbbells from your shoulders to overhead.",
            listOf("Squeeze the glutes and brace", "Don't lean back"),
            compound = true,
        ),
        Exercise(
            "pike_pushup", "Pike push-up", Pattern.VERTICAL_PUSH, Muscle.SHOULDERS, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "From a push-up position, walk your feet in so your hips are high. Bend the elbows to bring your head toward the floor, then press back.",
            cues = listOf("Hips high", "Head moves forward of the hands"),
        ),
        Exercise(
            "band_press", "Band overhead press", Pattern.VERTICAL_PUSH, Muscle.SHOULDERS, LoadType.BODYWEIGHT, setOf(RESISTANCE_BANDS),
            howTo = "Stand on a band and press the handles overhead.",
            cues = listOf("Brace your stomach", "Full lockout overhead"),
        ),

        // ---------- Horizontal pull ----------
        Exercise(
            "one_arm_db_row", "One-arm dumbbell row", Pattern.HORIZONTAL_PULL, Muscle.BACK, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.2,
            "Support one hand and knee on a bench (or a hand on a chair). Pull the dumbbell toward your hip, then lower.",
            listOf("Flat back", "Pull the elbow to the hip", "Don't twist"),
            compound = true,
        ),
        Exercise(
            "cable_row", "Seated cable row", Pattern.HORIZONTAL_PULL, Muscle.BACK, LoadType.MACHINE, setOf(CABLE_MACHINE), 0.4,
            "Sit tall, pull the handle to your stomach while squeezing your shoulder blades, then let it go forward slowly.",
            listOf("Chest up", "Squeeze the shoulder blades", "Don't rock back"),
            compound = true,
        ),
        Exercise(
            "machine_row", "Machine row", Pattern.HORIZONTAL_PULL, Muscle.BACK, LoadType.MACHINE, setOf(UPPER_MACHINES), 0.4,
            "Chest against the pad, pull the handles back and squeeze, then return slowly.",
            listOf("Elbows back", "Pause at the squeeze"),
            compound = true,
        ),
        Exercise(
            "band_row", "Band row", Pattern.HORIZONTAL_PULL, Muscle.BACK, LoadType.BODYWEIGHT, setOf(RESISTANCE_BANDS),
            howTo = "Anchor a band at chest height and pull the handles to your ribs.",
            cues = listOf("Squeeze the shoulder blades", "Slow return"),
            compound = true,
        ),

        // ---------- Vertical pull ----------
        Exercise(
            "lat_pulldown", "Lat pulldown", Pattern.VERTICAL_PULL, Muscle.BACK, LoadType.MACHINE, setOf(CABLE_MACHINE), 0.45,
            "Grip the bar a little wider than your shoulders. Pull it to your upper chest, then let it rise with control.",
            listOf("Lean back only slightly", "Lead with the elbows", "Don't pull behind your neck"),
            compound = true,
        ),
        Exercise(
            "pullup", "Pull-up (or slow negatives)", Pattern.VERTICAL_PULL, Muscle.BACK, LoadType.BODYWEIGHT, setOf(PULLUP_BAR),
            howTo = "Hang from the bar and pull your chest toward it. If you can't do full reps yet, jump or step up and lower yourself slowly over 3 to 5 seconds.",
            cues = listOf("Shoulders down before pulling", "Full hang at the bottom", "Negatives count as reps"),
            compound = true,
        ),
        Exercise(
            "band_pulldown", "Band pulldown", Pattern.VERTICAL_PULL, Muscle.BACK, LoadType.BODYWEIGHT, setOf(RESISTANCE_BANDS),
            howTo = "Anchor a band high and pull it down toward your chest, kneeling or seated.",
            cues = listOf("Elbows down to your sides", "Slow return"),
            compound = true,
        ),

        // ---------- Biceps ----------
        Exercise(
            "db_curl", "Dumbbell curl", Pattern.BICEPS, Muscle.ARMS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.09,
            "Stand with a dumbbell in each hand, palms forward. Curl them up, then lower slowly.",
            listOf("Elbows stay at your sides", "No swinging", "Slow on the way down"),
        ),
        Exercise(
            "cable_curl", "Cable curl", Pattern.BICEPS, Muscle.ARMS, LoadType.MACHINE, setOf(CABLE_MACHINE), 0.15,
            "Attach a bar to the low pulley and curl it up.",
            listOf("Elbows still", "Squeeze at the top"),
        ),
        Exercise(
            "band_curl", "Band curl", Pattern.BICEPS, Muscle.ARMS, LoadType.BODYWEIGHT, setOf(RESISTANCE_BANDS),
            howTo = "Stand on a band and curl the handles up.",
            cues = listOf("Elbows still", "Slow lowering"),
        ),

        // ---------- Triceps ----------
        Exercise(
            "cable_pushdown", "Cable triceps pushdown", Pattern.TRICEPS, Muscle.ARMS, LoadType.MACHINE, setOf(CABLE_MACHINE), 0.18,
            "With a rope or bar on the high pulley, push down until your arms are straight, then let it rise slowly.",
            listOf("Elbows pinned to your sides", "Full straightening at the bottom"),
        ),
        Exercise(
            "db_overhead_extension", "Dumbbell overhead triceps extension", Pattern.TRICEPS, Muscle.ARMS, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.12,
            "Hold one dumbbell with both hands overhead. Lower it behind your head by bending the elbows, then straighten.",
            listOf("Sit for more support", "Elbows point forward", "Go only as deep as the elbows like"),
        ),
        Exercise(
            "bench_dip", "Bench dip", Pattern.TRICEPS, Muscle.ARMS, LoadType.BODYWEIGHT, setOf(BENCH),
            howTo = "Hands on the edge of a bench behind you, feet on the floor. Bend the elbows to lower a few inches, then press up.",
            cues = listOf("Short range if the shoulders complain", "Keep your hips close to the bench"),
        ),
        Exercise(
            "close_pushup", "Close-grip push-up", Pattern.TRICEPS, Muscle.ARMS, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "A push-up with hands under your shoulders and elbows close to your body.",
            cues = listOf("Elbows brush your sides", "Raise the hands to make it easier"),
        ),

        // ---------- Calves ----------
        Exercise(
            "calf_raise", "Standing calf raise", Pattern.CALVES, Muscle.LEGS, LoadType.BODYWEIGHT, emptySet(),
            howTo = "Stand on the edge of a step holding something for balance. Rise onto your toes, pause, then lower your heels below the step.",
            cues = listOf("Pause at the top", "Full stretch at the bottom", "Hold a dumbbell to make it harder"),
        ),

        // ---------- Core ----------
        Exercise(
            "dead_bug", "Dead bug", Pattern.CORE, Muscle.CORE, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "Lie on your back with arms up and knees over hips. Slowly lower the opposite arm and leg toward the floor, return, and switch.",
            cues = listOf("Lower back stays pressed down", "Breathe out as you reach", "Slow is better"),
        ),
        Exercise(
            "plank", "Plank", Pattern.CORE, Muscle.CORE, LoadType.TIMED, setOf(FLOOR_SPACE),
            howTo = "Forearms on the floor, body in a straight line from head to heels. Hold.",
            cues = listOf("Squeeze the glutes", "Don't let the hips sag", "Drop to your knees if needed"),
        ),
        Exercise(
            "ab_wheel", "Ab wheel rollout", Pattern.CORE, Muscle.CORE, LoadType.BODYWEIGHT, setOf(AB_WHEEL, FLOOR_SPACE),
            howTo = "Kneel holding the wheel. Roll forward as far as you can control without your lower back sagging, then pull back.",
            cues = listOf("Start with short rollouts", "Round the upper back slightly", "Stop before the back arches"),
        ),
        Exercise(
            "hanging_knee_raise", "Hanging knee raise", Pattern.CORE, Muscle.CORE, LoadType.BODYWEIGHT, setOf(PULLUP_BAR),
            howTo = "Hang from the bar and bring your knees up toward your chest, then lower slowly.",
            cues = listOf("No swinging", "Curl the pelvis up"),
        ),
        Exercise(
            "crunch", "Crunch", Pattern.CORE, Muscle.CORE, LoadType.BODYWEIGHT, setOf(FLOOR_SPACE),
            howTo = "Lie on your back with knees bent. Curl your shoulders off the floor, pause, then lower.",
            cues = listOf("Hands lightly at the temples, don't pull the neck", "Breathe out on the way up"),
        ),
        Exercise(
            "suitcase_carry", "Suitcase carry", Pattern.CORE, Muscle.CORE, LoadType.DUMBBELL, setOf(DUMBBELLS), 0.25,
            howTo = "Hold one heavy dumbbell at your side and walk tall for about 30 to 40 steps, then switch hands.",
            cues = listOf("Don't lean toward the weight", "Shoulders level", "Log reps as steps per side"),
        ),

        // ---------- Cardio ----------
        Exercise(
            "cardio_machine", "Easy cardio (machine)", Pattern.CARDIO, Muscle.CARDIO, LoadType.CARDIO, setOf(CARDIO),
            howTo = "Steady, easy pace on a bike, treadmill, rower or elliptical. You should be able to talk in full sentences.",
            cues = listOf("Conversational pace", "Bike and rower are easiest on the knees"),
        ),
        Exercise(
            "brisk_walk", "Brisk walk", Pattern.CARDIO, Muscle.CARDIO, LoadType.CARDIO, emptySet(),
            howTo = "Walk at a pace that raises your breathing but still lets you talk.",
            cues = listOf("Hills make it harder without running"),
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Exercise? = byId[id]

    fun available(pattern: Pattern, equipment: Set<Equipment>): List<Exercise> =
        all.filter { it.pattern == pattern && equipment.containsAll(it.requires) }
}
