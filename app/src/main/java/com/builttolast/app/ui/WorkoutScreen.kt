@file:OptIn(ExperimentalMaterial3Api::class)

package com.builttolast.app.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.builttolast.app.domain.Exercise
import com.builttolast.app.domain.LoadType
import com.builttolast.app.domain.PlanGenerator
import com.builttolast.app.domain.Progression
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(vm: AppViewModel) {
    val activeState by vm.active.collectAsState()
    val a = activeState ?: return
    val profile by vm.profile.collectAsState()
    val unit = profile?.unit?.label ?: "lb"
    val rest by vm.rest.collectAsState()

    var expanded by remember { mutableStateOf(a.exercises.indexOfFirst { !it.complete }.coerceAtLeast(0)) }
    var info by remember { mutableStateOf<Exercise?>(null) }
    var swapFor by remember { mutableStateOf<Int?>(null) }
    var finishing by remember { mutableStateOf(false) }

    // Keep the screen awake during a workout.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { finishing = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(a.plan.title)
                        Text("Week ${a.plan.week} · ${a.plan.phase.label}", style = MaterialTheme.typography.bodySmall)
                    }
                },
                actions = { TextButton(onClick = { finishing = true }) { Text("Finish") } },
            )
        },
        bottomBar = { rest?.let { RestBar(it, vm) } },
    ) { pad ->
        LazyColumn(Modifier.padding(pad).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                if (a.lighterReason != null) Text(a.lighterReason, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(4.dp))
                Text(
                    "Warm up for ${PlanGenerator.WARM_UP_MINUTES} minutes first: easy cardio, then a light set of your first exercise. Do the exercises in any order. Tap one to open it.",
                    style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(4.dp),
                )
            }
            itemsIndexed(a.exercises) { i, we ->
                val ex = we.planned.exercise
                val open = expanded == i
                Card(
                    Modifier.fillMaxWidth(),
                    colors = if (we.complete) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer) else CardDefaults.cardColors(),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth().clickable { expanded = if (open) -1 else i }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(ex.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                                val w = we.suggestion.weight?.let { " · ${Progression.fmt(it)} $unit" + if (ex.load == LoadType.DUMBBELL) " each" else "" } ?: ""
                                Text("${we.planned.targetText}$w · rest ${we.planned.restSeconds}s".replace(" · rest 0s", ""), style = MaterialTheme.typography.bodySmall)
                            }
                            if (we.complete) Icon(Icons.Filled.Check, "Done")
                            IconButton(onClick = { info = ex }) { Icon(Icons.Filled.Info, "About this exercise") }
                            Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
                        }
                        if (open) {
                            Text(we.suggestion.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            val weighted = Progression.isWeighted(ex)
                            val repsLabel = when (ex.load) {
                                LoadType.TIMED -> "Seconds"
                                LoadType.CARDIO -> "Minutes"
                                else -> "Reps"
                            }
                            we.sets.forEachIndexed { j, row ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                    Text("${row.number}", Modifier.width(24.dp), fontWeight = FontWeight.SemiBold)
                                    if (weighted) {
                                        OutlinedTextField(
                                            value = row.weight, onValueChange = { v -> vm.editSet(i, j, weight = v.filter { it.isDigit() || it == '.' || it == ',' }) },
                                            label = { Text(unit) }, singleLine = true, enabled = !row.done,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    OutlinedTextField(
                                        value = row.reps, onValueChange = { v -> vm.editSet(i, j, reps = v.filter { it.isDigit() }) },
                                        label = { Text(repsLabel) }, singleLine = true, enabled = !row.done,
                                        placeholder = { Text("${we.planned.repMin}–${we.planned.repMax}") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    FilledIconToggleButton(
                                        checked = row.done,
                                        onCheckedChange = { vm.toggleSet(i, j) },
                                        enabled = row.done || row.reps.isNotBlank(),
                                    ) { Icon(Icons.Filled.Check, if (row.done) "Undo set" else "Log set") }
                                }
                            }
                            Row {
                                TextButton(onClick = { vm.addSet(i) }) { Text("+ Add set") }
                                TextButton(onClick = { swapFor = i }) {
                                    Icon(Icons.Filled.Refresh, null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Swap")
                                }
                                if (we.planned.restSeconds > 0) TextButton(onClick = { vm.startRest(we.planned.restSeconds) }) { Text("Rest timer") }
                            }
                        }
                    }
                }
            }
            item {
                Button(onClick = { finishing = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Text("Finish workout") }
            }
        }
    }

    info?.let { ExerciseInfoDialog(it) { info = null } }

    swapFor?.let { idx ->
        val options = vm.alternatives(idx)
        var always by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { swapFor = null },
            title = { Text("Swap exercise") },
            text = {
                Column {
                    if (options.isEmpty()) Text("No other exercise for this movement with your equipment. You can skip it, or come back to it later in the workout.")
                    options.forEach { ex ->
                        Text(
                            ex.name,
                            Modifier.fillMaxWidth().clickable { vm.swap(idx, ex, always); swapFor = null }.padding(vertical = 10.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { always = !always }) {
                        Checkbox(checked = always, onCheckedChange = { always = it })
                        Text("Use it from now on, not just today")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { swapFor = null }) { Text("Cancel") } },
        )
    }

    if (finishing) {
        var notes by remember { mutableStateOf("") }
        val logged = a.exercises.sumOf { we -> we.sets.count { it.done } }
        AlertDialog(
            onDismissRequest = { finishing = false },
            title = { Text(if (logged > 0) "Finish workout?" else "No sets logged yet") },
            text = {
                Column {
                    Text(
                        if (logged > 0) "$logged sets logged. Anything left undone is fine: showing up is what builds the habit."
                        else "Log at least one set to save this workout, or discard it.",
                    )
                    if (logged > 0) OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.padding(top = 8.dp))
                }
            },
            confirmButton = {
                if (logged > 0) Button(onClick = { finishing = false; vm.finishWorkout(notes) }) { Text("Save") }
                else TextButton(onClick = { finishing = false }) { Text("Keep going") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { finishing = false; vm.discardWorkout() }) { Text("Discard") }
                    if (logged > 0) TextButton(onClick = { finishing = false }) { Text("Keep going") }
                }
            },
        )
    }
}

@Composable
private fun RestBar(timer: RestTimer, vm: AppViewModel) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(timer) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            if (now >= timer.endsAtElapsed) {
                alert(context)
                vm.stopRest()
                break
            }
            delay(200)
        }
    }
    val left = ((timer.endsAtElapsed - now) / 1000).coerceAtLeast(0)
    BottomAppBar {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Rest  %d:%02d".format(left / 60, left % 60), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { vm.addRest(15) }) { Text("+15s") }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { vm.stopRest() }) { Text("Skip") }
            }
            LinearProgressIndicator(
                progress = { (left.toFloat() / timer.totalSeconds).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun alert(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
    } catch (_: Exception) {
    }
    try {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tone.release() }, 800)
    } catch (_: Exception) {
    }
}

@Composable
fun ExerciseInfoDialog(ex: Exercise, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(ex.name) },
        text = {
            Column {
                Text("Works: ${ex.muscle.label}", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Text(ex.howTo)
                Spacer(Modifier.height(8.dp))
                Text("Key points", fontWeight = FontWeight.SemiBold)
                ex.cues.forEach { Text("• $it") }
                if (ex.requires.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Needs: " + ex.requires.joinToString { it.label }, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ex.videoUrl)))
            }) { Text("Watch a demo") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
