@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.builttolast.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.builttolast.app.domain.Equipment
import com.builttolast.app.domain.Experience
import com.builttolast.app.domain.GoalFocus
import com.builttolast.app.domain.GoalMode
import com.builttolast.app.domain.OutlookCalculator
import com.builttolast.app.domain.PlanGenerator
import com.builttolast.app.domain.Profile
import com.builttolast.app.domain.Sex
import com.builttolast.app.domain.WeightUnit
import java.time.LocalDate
import kotlin.math.roundToInt

private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val existing = vm.profile.value
    var step by remember { mutableIntStateOf(0) }

    var unit by remember { mutableStateOf(existing?.unit ?: WeightUnit.LB) }
    var age by remember { mutableStateOf(existing?.age?.toString() ?: "") }
    var sex by remember { mutableStateOf(existing?.sex ?: Sex.MALE) }
    val totalInches = existing?.let { (it.heightCm / 2.54).roundToInt() }
    var feet by remember { mutableStateOf(totalInches?.let { (it / 12).toString() } ?: "") }
    var inches by remember { mutableStateOf(totalInches?.let { (it % 12).toString() } ?: "") }
    var cm by remember { mutableStateOf(existing?.heightCm?.roundToInt()?.toString() ?: "") }
    var weight by remember { mutableStateOf(existing?.bodyWeight?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "") }
    var experience by remember { mutableStateOf(existing?.experience ?: Experience.RETURNING) }
    var equipment by remember { mutableStateOf(existing?.equipment ?: setOf(Equipment.FLOOR_SPACE)) }
    var days by remember { mutableStateOf(existing?.trainingDays ?: setOf(1, 3, 5)) }
    var minutes by remember { mutableIntStateOf(existing?.minutesPerSession ?: 45) }
    var hour by remember { mutableIntStateOf(existing?.workoutHour ?: 7) }
    var minute by remember { mutableIntStateOf(existing?.workoutMinute ?: 0) }
    var mode by remember { mutableStateOf(existing?.goalMode ?: GoalMode.TIME_BASED) }
    var focus by remember { mutableStateOf(existing?.focus ?: GoalFocus.GENERAL_FITNESS) }
    var months by remember { mutableIntStateOf(existing?.targetMonths ?: 6) }

    fun heightCm(): Double? = if (unit == WeightUnit.LB) {
        val f = feet.toIntOrNull(); val i = inches.toIntOrNull() ?: 0
        if (f == null) null else (f * 12 + i) * 2.54
    } else cm.toDoubleOrNull()

    fun draft(): Profile? {
        val a = age.toIntOrNull() ?: return null
        val h = heightCm() ?: return null
        val w = weight.replace(',', '.').toDoubleOrNull() ?: return null
        if (a !in 13..100 || w <= 0 || days.isEmpty()) return null
        return Profile(
            age = a, sex = sex, heightCm = h, bodyWeight = w, unit = unit, experience = experience,
            equipment = equipment, trainingDays = days, minutesPerSession = minutes,
            workoutHour = hour, workoutMinute = minute, goalMode = mode, focus = focus,
            targetMonths = months, startEpochDay = existing?.startEpochDay ?: LocalDate.now().toEpochDay(),
        )
    }

    val steps = 5
    val canContinue = when (step) {
        0 -> age.toIntOrNull()?.let { it in 13..100 } == true && heightCm() != null && weight.replace(',', '.').toDoubleOrNull() != null
        2 -> days.isNotEmpty()
        else -> true
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(12.dp))
        Text(
            if (vm.editingProfile) "Edit your details" else "Built to Last",
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(progress = { (step + 1f) / steps }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(16.dp))

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            when (step) {
                0 -> {
                    Heading("About you", "Used to set starting weights and realistic goals. It stays on this phone.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Units:", Modifier.width(64.dp))
                        WeightUnit.entries.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(if (u == WeightUnit.LB) "lb / feet" else "kg / cm") })
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                    NumberField("Age", age) { age = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Sex.entries.forEach { s ->
                            RadioButton(selected = sex == s, onClick = { sex = s })
                            Text(s.label, Modifier.clickable { sex = s })
                            Spacer(Modifier.width(16.dp))
                        }
                    }
                    if (unit == WeightUnit.LB) {
                        Row {
                            NumberField("Height (ft)", feet, Modifier.weight(1f)) { feet = it }
                            Spacer(Modifier.width(12.dp))
                            NumberField("(in)", inches, Modifier.weight(1f)) { inches = it }
                        }
                    } else {
                        NumberField("Height (cm)", cm) { cm = it }
                    }
                    NumberField("Body weight (${unit.label})", weight, decimal = true) { weight = it }
                    Spacer(Modifier.height(12.dp))
                    Text("Lifting experience", style = MaterialTheme.typography.titleMedium)
                    Experience.entries.forEach { e ->
                        ChoiceRow(e.label, e.detail, experience == e) { experience = e }
                    }
                }

                1 -> {
                    Heading("Your equipment", "Tick everything you can use. Workouts only use what you have.")
                    Row {
                        OutlinedButton(onClick = { equipment = Equipment.entries.toSet() }) { Text("Full gym") }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { equipment = setOf(Equipment.FLOOR_SPACE) }) { Text("Bodyweight only") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Equipment.entries.forEach { e ->
                        val checked = e in equipment
                        val toggle = { equipment = if (checked) equipment - e else equipment + e }
                        Row(
                            Modifier.fillMaxWidth().clickable { toggle() }.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { toggle() })
                            Column {
                                Text(e.label)
                                if (e.hint.isNotEmpty()) Text(e.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                2 -> {
                    Heading("Your schedule", "Pick the days and time you'll train. A set time is what turns this into a habit.")
                    Text("Days", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        dayNames.forEachIndexed { i, name ->
                            val d = i + 1
                            FilterChip(selected = d in days, onClick = { days = if (d in days) days - d else days + d }, label = { Text(name) })
                        }
                    }
                    Text("${days.size} day${if (days.size == 1) "" else "s"} a week", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    Text("Minutes per workout: $minutes", style = MaterialTheme.typography.titleMedium)
                    Slider(value = minutes.toFloat(), onValueChange = { minutes = (it / 5).roundToInt() * 5 }, valueRange = 15f..90f, steps = 14)
                    Text(
                        "The first weeks start shorter and build up to this, so the habit sticks before the workload grows.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    var picking by remember { mutableStateOf(false) }
                    Text("Workout time", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = { picking = true }) { Text(formatTime(hour, minute)) }
                    if (picking) {
                        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = false)
                        AlertDialog(
                            onDismissRequest = { picking = false },
                            confirmButton = { TextButton(onClick = { hour = state.hour; minute = state.minute; picking = false }) { Text("OK") } },
                            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } },
                            text = { TimePicker(state = state) },
                        )
                    }
                }

                3 -> {
                    Heading("Your goal", "Two ways to set it. Either way you get an honest range, not a promise.")
                    ChoiceRow("I'll put in the time", "Build the best plan for my days and minutes", mode == GoalMode.TIME_BASED) { mode = GoalMode.TIME_BASED }
                    ChoiceRow("I have a target", "Tell me what's realistic by a date", mode == GoalMode.TARGET) { mode = GoalMode.TARGET }
                    Spacer(Modifier.height(12.dp))
                    Text("Main focus", style = MaterialTheme.typography.titleMedium)
                    GoalFocus.entries.forEach { f -> ChoiceRow(f.label, f.detail, focus == f) { focus = f } }
                    if (mode == GoalMode.TARGET) {
                        Spacer(Modifier.height(12.dp))
                        Text("Timeframe: $months months", style = MaterialTheme.typography.titleMedium)
                        Slider(value = months.toFloat(), onValueChange = { months = it.roundToInt() }, valueRange = 3f..24f, steps = 20)
                    }
                }

                else -> {
                    val p = draft()
                    if (p == null) {
                        Text("Something is missing. Go back and check your details.")
                    } else {
                        val outlook = OutlookCalculator.outlook(p)
                        Heading(outlook.headline, null)
                        outlook.points.forEach { Text("• $it", Modifier.padding(bottom = 6.dp)) }
                        Text("Sources: " + outlook.sources.joinToString("; "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("Your first week", style = MaterialTheme.typography.titleMedium)
                        val layout = PlanGenerator.weekLayout(p)
                        val sortedDays = p.trainingDays.sorted()
                        layout.indices.forEach { i ->
                            val s = PlanGenerator.session(p, i)
                            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("${dayNames[sortedDays[i] - 1]} · ${s.title} · ${s.minutes} min", fontWeight = FontWeight.SemiBold)
                                    Text(s.exercises.joinToString { it.exercise.name }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "This app gives general fitness information, not medical advice. Check with your doctor before starting a new exercise program, and stop if something hurts.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) OutlinedButton(onClick = { step-- }) { Text("Back") }
            else if (vm.editingProfile) OutlinedButton(onClick = { vm.go(Screen.HOME) }) { Text("Cancel") }
            else Spacer(Modifier.width(1.dp))
            if (step < steps - 1) {
                Button(onClick = { step++ }, enabled = canContinue) { Text("Next") }
            } else {
                Button(onClick = { draft()?.let { vm.saveProfile(it) } }, enabled = draft() != null) {
                    Text(if (vm.editingProfile) "Save" else "Start my plan")
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String, subtitle: String?) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), decimal: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.padding(vertical = 4.dp),
    )
}

@Composable
fun ChoiceRow(title: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(title)
            if (!detail.isNullOrEmpty()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun formatTime(hour: Int, minute: Int): String {
    val h = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(h, minute, if (hour < 12) "AM" else "PM")
}
