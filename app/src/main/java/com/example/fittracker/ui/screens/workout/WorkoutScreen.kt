package com.example.fittracker.ui.screens.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fittracker.R
import com.example.fittracker.data.model.WorkoutSet
import com.example.fittracker.ui.components.NumberField
import com.example.fittracker.ui.components.ScreenTitle
import com.example.fittracker.ui.util.formatKg
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(viewModel: WorkoutViewModel = viewModel()) {
    val active by viewModel.active.collectAsStateWithLifecycle()
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val sets by viewModel.sets.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var reps by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }

    val workout = active
    val selected = exercises.firstOrNull { it.id == selectedId } ?: exercises.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ScreenTitle(stringResource(R.string.workout_title)) }

        message?.let { text ->
            item {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text, Modifier.weight(1f))
                        OutlinedButton(onClick = viewModel::clearMessage) { Text(stringResource(R.string.action_ok)) }
                    }
                }
            }
        }

        if (workout == null) {
            item {
                Text(
                    stringResource(R.string.workout_intro),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            item {
                Button(onClick = viewModel::start, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.workout_start))
                }
            }
        } else {
            item {
                val elapsed by produceState(0L, workout.startTime) {
                    while (true) {
                        value = (System.currentTimeMillis() - workout.startTime) / 1000
                        delay(1000)
                    }
                }
                Text(
                    stringResource(R.string.workout_elapsed, elapsed / 60, elapsed % 60),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (exercises.isEmpty()) {
                item { Text(stringResource(R.string.workout_no_exercises)) }
            } else {
                item {
                    Text(stringResource(R.string.workout_pick_exercise), style = MaterialTheme.typography.labelLarge)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        items(exercises, key = { it.id }) { exercise ->
                            FilterChip(
                                selected = exercise.id == selected?.id,
                                onClick = { selectedId = exercise.id },
                                label = { Text(exercise.name) }
                            )
                        }
                    }
                }
                item {
                    CountdownTimer(
                        totalSeconds = settings.countdownSeconds,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(stringResource(R.string.field_reps), reps, { reps = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f))
                        NumberField(
                            stringResource(R.string.field_weight), weight,
                            { weight = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                            Modifier.weight(1f), decimal = true
                        )
                    }
                    if (showError) {
                        Text(
                            stringResource(R.string.workout_input_error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val r = reps.toIntOrNull()
                            val w = weight.replace(',', '.').toDoubleOrNull() ?: if (weight.isBlank()) 0.0 else null
                            if (selected != null && r != null && r > 0 && w != null) {
                                viewModel.recordSet(selected, r, w)
                                reps = ""
                                showError = false
                            } else {
                                showError = true
                            }
                        }
                    ) { Text(stringResource(R.string.workout_record_set)) }
                }
            }

            if (sets.isNotEmpty()) {
                item { Text(stringResource(R.string.workout_sets_done, sets.size), style = MaterialTheme.typography.titleMedium) }
                items(items, key = { it.workoutExercise.id }) { item ->
                    val itemSets = sets.filter { it.workoutExerciseId == item.workoutExercise.id }
                    if (itemSets.isNotEmpty()) {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)) {
                                Text(item.exercise.name, style = MaterialTheme.typography.titleSmall)
                                itemSets.forEach { set ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(describe(set), Modifier.weight(1f))
                                        IconButton(onClick = { viewModel.deleteSet(set) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.set_delete_cd))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(onClick = viewModel::finish, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.workout_finish))
                }
            }
        }
    }
}

@Composable
private fun describe(set: WorkoutSet): String =
    if (set.weightKg > 0) {
        stringResource(R.string.workout_set_summary_weight, set.setNumber, set.reps, formatKg(set.weightKg))
    } else {
        stringResource(R.string.workout_set_summary, set.setNumber, set.reps)
    }
