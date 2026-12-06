@file:OptIn(ExperimentalMaterial3Api::class)

package com.builttolast.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.builttolast.app.domain.ExerciseCatalog
import com.builttolast.app.domain.Habit
import com.builttolast.app.domain.OutlookCalculator
import com.builttolast.app.domain.Phase
import com.builttolast.app.domain.PlanGenerator
import com.builttolast.app.domain.Progression
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun HomeScreen(vm: AppViewModel) {
    val state by vm.home.collectAsState()
    val s = state
    if (s == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    var checkIn by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text("Built to Last", fontWeight = FontWeight.Bold) }) }) { pad ->
        Column(
            Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat("Week streak", s.streakWeeks.toString(), Modifier.weight(1f))
                Stat("This week", "${s.thisWeek} / ${s.weeklyTarget}", Modifier.weight(1f))
                Stat("Workouts", s.finished.toString(), Modifier.weight(1f))
            }
            Text(
                "A week counts toward your streak at ${Habit.weeklyTarget(s.profile.daysPerWeek)} workouts, so one missed day never breaks it.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val next = s.next
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (s.trainedToday) "Done for today. Up next:" else "Next workout", style = MaterialTheme.typography.labelLarge)
                    Text(next.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Week ${next.week} · ${next.phase.label} · about ${next.minutes} min · usual time ${formatTime(s.profile.workoutHour, s.profile.workoutMinute)}")
                    Spacer(Modifier.height(8.dp))
                    Text(next.phase.detail, style = MaterialTheme.typography.bodySmall)
                    if (s.comeback) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Welcome back. You pick up right where you left off, with a lighter first session. No catching up needed.",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Warm-up: ${PlanGenerator.WARM_UP_MINUTES} minutes of easy movement", style = MaterialTheme.typography.bodySmall)
                    next.exercises.forEach { Text("• ${it.exercise.name}  ${it.targetText}") }
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { checkIn = true }, modifier = Modifier.fillMaxWidth()) { Text("Start workout") }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.go(Screen.PLAN) }, modifier = Modifier.weight(1f)) { Text("My plan") }
                OutlinedButton(onClick = { vm.go(Screen.HISTORY) }, modifier = Modifier.weight(1f)) { Text("History") }
                OutlinedButton(onClick = { vm.go(Screen.ONBOARDING) }, modifier = Modifier.weight(1f)) { Text("My details") }
            }
            Text(
                "Missed a day? The plan doesn't move on without you. The next workout waits until you do it.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (checkIn) CheckInDialog(onDismiss = { checkIn = false }) { energy, soreness ->
        checkIn = false
        vm.startWorkout(energy, soreness)
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CheckInDialog(onDismiss: () -> Unit, onStart: (Int, Int) -> Unit) {
    var energy by remember { mutableFloatStateOf(3f) }
    var soreness by remember { mutableFloatStateOf(2f) }
    val energyWords = listOf("Very low", "Low", "Normal", "Good", "Great")
    val soreWords = listOf("None", "A little", "Some", "Quite sore", "Very sore")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick check-in") },
        text = {
            Column {
                Text("Energy: ${energyWords[energy.roundToInt() - 1]}")
                Slider(value = energy, onValueChange = { energy = it }, valueRange = 1f..5f, steps = 3)
                Text("Soreness: ${soreWords[soreness.roundToInt() - 1]}")
                Slider(value = soreness, onValueChange = { soreness = it }, valueRange = 1f..5f, steps = 3)
                Text(
                    "Low energy or a lot of soreness makes today a lighter session. Sharp or joint pain is different: skip that exercise.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { Button(onClick = { onStart(energy.roundToInt(), soreness.roundToInt()) }) { Text("Let's go") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}

@Composable
private fun BackBar(title: String, vm: AppViewModel) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { IconButton(onClick = { vm.go(Screen.HOME) }) { Icon(Icons.Filled.ArrowBack, "Back") } },
    )
}

@Composable
fun PlanScreen(vm: AppViewModel) {
    val state by vm.home.collectAsState()
    val s = state ?: return
    val p = s.profile
    val outlook = OutlookCalculator.outlook(p)
    Scaffold(topBar = { BackBar("My plan", vm) }) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Text(outlook.headline, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            outlook.points.forEach { Text("• $it", Modifier.padding(bottom = 6.dp)) }
            Text("Sources: " + outlook.sources.joinToString("; "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(Modifier.height(16.dp))
            Text("How the plan works", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val ramp = PlanGenerator.rampWeeks(p)
            val every = PlanGenerator.deloadEvery(p)
            Text("• Weeks 1 to $ramp build the habit: sessions start at about half your time and grow to the full ${p.minutesPerSession} minutes.")
            Text("• After that, every ${every}th week is a recovery week: fewer sets and about 10% lighter. That's when the body catches up.")
            Text("• Weights go up when you reach the top of the rep range on every set. Small steps, so joints keep up with muscles.")
            Text("• Exercises rotate every 4 weeks for variety, slowly enough to measure progress.")
            Text("• The plan follows workouts done, not the calendar. Miss a day and the next workout simply waits.")

            Spacer(Modifier.height(16.dp))
            Text("Coming weeks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            val layout = PlanGenerator.weekLayout(p)
            val currentWeek = s.next.week
            (currentWeek until currentWeek + 8).forEach { w ->
                val phase = PlanGenerator.phaseFor(p, w)
                val marker = if (w == currentWeek) "  ← you are here" else ""
                Text(
                    "Week $w: ${phase.label}, ${PlanGenerator.minutesFor(p, w)} min × ${layout.size}$marker",
                    fontWeight = if (phase == Phase.DELOAD) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun HistoryScreen(vm: AppViewModel) {
    val sessions by vm.sessions.collectAsState()
    val sets by vm.sets.collectAsState()
    val profile by vm.profile.collectAsState()
    val unit = profile?.unit?.label ?: "lb"
    val finished = sessions.filter { it.finishedAt != null }
    var confirmDelete by remember { mutableStateOf<Long?>(null) }
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy")

    Scaffold(topBar = { BackBar("History", vm) }) { pad ->
        if (finished.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No workouts yet. Your first one will show up here.")
            }
        } else {
            LazyColumn(Modifier.padding(pad).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(finished, key = { it.id }) { session ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(session.title, fontWeight = FontWeight.SemiBold)
                                    val date = Instant.ofEpochMilli(session.startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
                                    val mins = ((session.finishedAt!! - session.startedAt) / 60000).toInt()
                                    Text("${fmt.format(date)} · week ${session.week} · $mins min" + if (session.lighter) " · lighter" else "",
                                        style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { confirmDelete = session.id }) { Icon(Icons.Filled.Delete, "Delete") }
                            }
                            sets.filter { it.sessionId == session.id }.groupBy { it.exerciseId }.forEach { (id, list) ->
                                val ex = ExerciseCatalog.get(id)
                                val desc = list.sortedBy { it.setNumber }.joinToString(", ") { s ->
                                    if (s.weight != null) "${Progression.fmt(s.weight)}×${s.reps ?: 0}" else "${s.reps ?: 0}"
                                }
                                Text("${ex?.name ?: id}: $desc" + if (list.any { it.weight != null }) " ($unit)" else "",
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                            if (session.notes.isNotBlank()) Text("Notes: ${session.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    confirmDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this workout?") },
            text = { Text("Its sets are deleted too. This can't be undone.") },
            confirmButton = { TextButton(onClick = { vm.deleteSession(id); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}
