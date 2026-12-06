package com.builttolast.app.ui

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.builttolast.app.data.AppDatabase
import com.builttolast.app.data.SessionEntity
import com.builttolast.app.data.SetEntity
import com.builttolast.app.data.SwapEntity
import com.builttolast.app.data.toDomain
import com.builttolast.app.data.toEntity
import com.builttolast.app.domain.Exercise
import com.builttolast.app.domain.ExerciseCatalog
import com.builttolast.app.domain.Habit
import com.builttolast.app.domain.LoadType
import com.builttolast.app.domain.LoggedSet
import com.builttolast.app.domain.Phase
import com.builttolast.app.domain.PlanGenerator
import com.builttolast.app.domain.PlannedExercise
import com.builttolast.app.domain.PlannedSession
import com.builttolast.app.domain.Profile
import com.builttolast.app.domain.Progression
import com.builttolast.app.domain.Suggestion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class Screen { LOADING, ONBOARDING, HOME, WORKOUT, HISTORY, PLAN }

data class SetRow(val number: Int, val weight: String, val reps: String, val done: Boolean)

data class WorkoutExercise(
    val planned: PlannedExercise,
    /** The exercise the plan chose, before any swap. */
    val originalId: String,
    val suggestion: Suggestion,
    val sets: List<SetRow>,
) {
    val complete: Boolean get() = sets.isNotEmpty() && sets.all { it.done }
}

data class ActiveWorkout(
    val sessionId: Long,
    val plan: PlannedSession,
    val lighter: Boolean,
    val lighterReason: String?,
    val exercises: List<WorkoutExercise>,
)

data class RestTimer(val endsAtElapsed: Long, val totalSeconds: Int)

/** Everything the home screen shows. */
data class HomeState(
    val profile: Profile,
    val next: PlannedSession,
    val finished: Int,
    val streakWeeks: Int,
    val thisWeek: Int,
    val weeklyTarget: Int,
    val comeback: Boolean,
    val trainedToday: Boolean,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).dao()

    var screen by mutableStateOf(Screen.LOADING)
        private set

    /** Set when the details screen is opened from settings rather than at first launch. */
    var editingProfile by mutableStateOf(false)
        private set

    val profile: StateFlow<Profile?> = dao.profile().map { it?.toDomain() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sessions: StateFlow<List<SessionEntity>> = dao.sessions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sets: StateFlow<List<SetEntity>> = dao.allSets()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val swaps: StateFlow<Map<String, String>> = dao.swaps()
        .map { list -> list.associate { it.originalId to it.replacementId } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val home: StateFlow<HomeState?> = combine(profile, sessions, swaps) { p, all, sw ->
        if (p == null) return@combine null
        val done = all.filter { it.finishedAt != null }
        val today = LocalDate.now().toEpochDay()
        val days = done.map { it.epochDay }
        HomeState(
            profile = p,
            next = PlanGenerator.session(p, done.size, sw),
            finished = done.size,
            streakWeeks = Habit.weeklyStreak(days, p.daysPerWeek, today),
            thisWeek = Habit.workoutsThisWeek(days, today),
            weeklyTarget = p.daysPerWeek,
            comeback = Habit.isComeback(days.maxOrNull(), today),
            trainedToday = days.contains(today),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _active = MutableStateFlow<ActiveWorkout?>(null)
    val active: StateFlow<ActiveWorkout?> = _active.asStateFlow()

    private val _rest = MutableStateFlow<RestTimer?>(null)
    val rest: StateFlow<RestTimer?> = _rest.asStateFlow()

    init {
        viewModelScope.launch {
            val p = dao.profile().first()
            if (p == null) {
                screen = Screen.ONBOARDING
                return@launch
            }
            val open = dao.openSession()
            if (open != null) {
                resume(open, p.toDomain())
                screen = Screen.WORKOUT
            } else {
                screen = Screen.HOME
            }
        }
    }

    fun go(to: Screen) {
        if (to == Screen.ONBOARDING) editingProfile = profile.value != null
        screen = to
    }

    fun saveProfile(p: Profile) {
        viewModelScope.launch {
            val keepStart = profile.value?.startEpochDay ?: LocalDate.now().toEpochDay()
            dao.saveProfile(p.copy(startEpochDay = keepStart).toEntity())
            editingProfile = false
            screen = Screen.HOME
        }
    }

    // ---------------- Workout ----------------

    /** Energy 1–5 (5 = great), soreness 1–5 (5 = very sore). */
    fun startWorkout(energy: Int, soreness: Int) {
        val p = profile.value ?: return
        val state = home.value ?: return
        viewModelScope.launch {
            val plan = state.next
            val reason = when {
                plan.phase == Phase.DELOAD -> "Recovery week: about 10% lighter, fewer sets."
                state.comeback -> "Welcome back. Today is about 10% lighter to ease in. No catching up needed."
                energy <= 2 || soreness >= 4 -> "Easy day based on your check-in: about 10% lighter. Showing up is the win."
                else -> null
            }
            val session = SessionEntity(
                sequence = plan.sequence,
                title = plan.title,
                week = plan.week,
                phase = plan.phase.name,
                epochDay = LocalDate.now().toEpochDay(),
                startedAt = System.currentTimeMillis(),
                energy = energy,
                soreness = soreness,
                lighter = reason != null,
            )
            val id = dao.insertSession(session)
            _active.value = ActiveWorkout(
                sessionId = id,
                plan = plan,
                lighter = reason != null,
                lighterReason = reason,
                exercises = plan.exercises.map { build(it, it.exercise.id, p, reason != null, emptyList()) },
            )
            screen = Screen.WORKOUT
        }
    }

    private suspend fun resume(open: SessionEntity, p: Profile) {
        val plan = PlanGenerator.session(p, open.sequence, dao.swapsNow().associate { it.originalId to it.replacementId })
        val logged = dao.setsFor(open.id)
        // Exercises swapped during the session show up in the logged sets but not the plan.
        val exercises = plan.exercises.map { pe ->
            build(pe, pe.exercise.id, p, open.lighter, logged.filter { it.exerciseId == pe.exercise.id })
        }
        _active.value = ActiveWorkout(open.id, plan, open.lighter, if (open.lighter) "Lighter session." else null, exercises)
    }

    private suspend fun build(
        pe: PlannedExercise,
        originalId: String,
        p: Profile,
        lighter: Boolean,
        logged: List<SetEntity>,
    ): WorkoutExercise {
        val history = dao.historyFor(pe.exercise.id)
            .map { LoggedSet(it.sessionId, it.exerciseId, it.weight, it.reps) }
            .groupBy { it.sessionId }.values.toList() // query is newest session first, groupBy keeps order
        val suggestion = Progression.suggest(pe, p, history, lighter)
        val weightText = suggestion.weight?.let { Progression.fmt(it) } ?: ""
        val defaultReps = when (pe.exercise.load) {
            LoadType.CARDIO -> pe.duration.toString()
            else -> ""
        }
        val count = maxOf(pe.sets, logged.maxOfOrNull { it.setNumber } ?: 0)
        val rows = (1..count).map { n ->
            val l = logged.firstOrNull { it.setNumber == n }
            if (l != null) SetRow(n, l.weight?.let { Progression.fmt(it) } ?: "", l.reps?.toString() ?: "", true)
            else SetRow(n, weightText, defaultReps, false)
        }
        return WorkoutExercise(pe, originalId, suggestion, rows)
    }

    fun editSet(ex: Int, set: Int, weight: String? = null, reps: String? = null) = updateRow(ex, set) { row ->
        row.copy(weight = weight ?: row.weight, reps = reps ?: row.reps)
    }

    fun toggleSet(ex: Int, set: Int) {
        val a = _active.value ?: return
        val we = a.exercises.getOrNull(ex) ?: return
        val row = we.sets.getOrNull(set) ?: return
        val unit = profile.value?.unit?.name ?: "LB"
        viewModelScope.launch {
            if (row.done) {
                dao.deleteSet(a.sessionId, we.planned.exercise.id, row.number)
                updateRow(ex, set) { it.copy(done = false) }
            } else {
                val reps = row.reps.trim().toIntOrNull()
                val weight = row.weight.trim().replace(',', '.').toDoubleOrNull()
                dao.insertSet(
                    SetEntity(
                        sessionId = a.sessionId,
                        exerciseId = we.planned.exercise.id,
                        setNumber = row.number,
                        weight = if (Progression.isWeighted(we.planned.exercise)) weight else null,
                        reps = reps,
                        unit = unit,
                        loggedAt = System.currentTimeMillis(),
                    )
                )
                updateRow(ex, set) { it.copy(done = true) }
                // Carry the weight forward to the next empty set so you don't retype it.
                val next = we.sets.getOrNull(set + 1)
                if (next != null && !next.done && row.weight.isNotBlank()) {
                    updateRow(ex, set + 1) { it.copy(weight = row.weight) }
                }
                if (we.planned.restSeconds > 0) startRest(we.planned.restSeconds)
            }
        }
    }

    fun addSet(ex: Int) {
        val a = _active.value ?: return
        _active.value = a.copy(exercises = a.exercises.mapIndexed { i, we ->
            if (i != ex) we else {
                val last = we.sets.lastOrNull()
                we.copy(sets = we.sets + SetRow((last?.number ?: 0) + 1, last?.weight ?: "", "", false))
            }
        })
    }

    /** Swap one exercise for another. With `always`, the plan uses the new one from now on. */
    fun swap(ex: Int, replacement: Exercise, always: Boolean) {
        val a = _active.value ?: return
        val p = profile.value ?: return
        val old = a.exercises.getOrNull(ex) ?: return
        viewModelScope.launch {
            old.sets.filter { it.done }.forEach { dao.deleteSet(a.sessionId, old.planned.exercise.id, it.number) }
            if (always) {
                if (replacement.id == old.originalId) dao.clearSwap(old.originalId)
                else dao.saveSwap(SwapEntity(old.originalId, replacement.id))
            }
            val rx = PlanGenerator.prescription(p, replacement, a.plan.phase)
            val pe = PlannedExercise(replacement, rx.sets, rx.repMin, rx.repMax, rx.rest, old.planned.duration)
            val rebuilt = build(pe, old.originalId, p, a.lighter, emptyList())
            val current = _active.value ?: return@launch
            _active.value = current.copy(exercises = current.exercises.mapIndexed { i, we -> if (i == ex) rebuilt else we })
        }
    }

    fun alternatives(ex: Int): List<Exercise> {
        val p = profile.value ?: return emptyList()
        val we = _active.value?.exercises?.getOrNull(ex) ?: return emptyList()
        val used = _active.value?.exercises?.map { it.planned.exercise.id }.orEmpty().toSet()
        return PlanGenerator.alternatives(we.planned.exercise, p).filter { it.id !in used }
    }

    fun finishWorkout(notes: String) {
        val a = _active.value ?: return
        viewModelScope.launch {
            val s = dao.session(a.sessionId)
            if (s != null) dao.updateSession(s.copy(finishedAt = System.currentTimeMillis(), notes = notes))
            _active.value = null
            _rest.value = null
            screen = Screen.HOME
        }
    }

    fun discardWorkout() {
        val a = _active.value ?: return
        viewModelScope.launch {
            dao.deleteSetsFor(a.sessionId)
            dao.deleteSession(a.sessionId)
            _active.value = null
            _rest.value = null
            screen = Screen.HOME
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            dao.deleteSetsFor(id)
            dao.deleteSession(id)
        }
    }

    // ---------------- Rest timer ----------------

    fun startRest(seconds: Int) {
        _rest.value = RestTimer(SystemClock.elapsedRealtime() + seconds * 1000L, seconds)
    }

    fun addRest(seconds: Int) {
        val r = _rest.value ?: return
        _rest.value = r.copy(endsAtElapsed = r.endsAtElapsed + seconds * 1000L, totalSeconds = r.totalSeconds + seconds)
    }

    fun stopRest() {
        _rest.value = null
    }

    private fun updateRow(ex: Int, set: Int, change: (SetRow) -> SetRow) {
        val a = _active.value ?: return
        _active.value = a.copy(exercises = a.exercises.mapIndexed { i, we ->
            if (i != ex) we else we.copy(sets = we.sets.mapIndexed { j, r -> if (j == set) change(r) else r })
        })
    }
}
