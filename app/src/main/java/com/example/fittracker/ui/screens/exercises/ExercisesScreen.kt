package com.example.fittracker.ui.screens.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fittracker.R
import com.example.fittracker.data.model.Exercise
import com.example.fittracker.data.model.ExerciseCategory
import com.example.fittracker.ui.components.ConfirmDeleteDialog
import com.example.fittracker.ui.components.EditDeleteButtons
import com.example.fittracker.ui.components.OptionChips
import com.example.fittracker.ui.components.ScreenTitle

@Composable
fun ExercisesScreen(viewModel: ExercisesViewModel = viewModel()) {
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val network by viewModel.network.collectAsStateWithLifecycle()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Exercise?>(null) }
    var deleting by remember { mutableStateOf<Exercise?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val isLoading = network is NetworkState.Loading

    // Успех показываем коротким сообщением; ошибка остаётся на экране с кнопкой «Повторить».
    LaunchedEffect(network) {
        val state = network
        if (state is NetworkState.Success) {
            snackbarHostState.showSnackbar(state.message)
            viewModel.consumeNetworkMessage()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showForm = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.exercises_add_cd))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenTitle(stringResource(R.string.exercises_title)) }
            item {
                OutlinedButton(
                    onClick = viewModel::loadFromNetwork,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Text(stringResource(R.string.exercises_load_network), modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (isLoading) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.exercises_loading), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            (network as? NetworkState.Error)?.let { error ->
                item {
                    ErrorBanner(
                        message = error.message,
                        onRetry = viewModel::loadFromNetwork,
                        onDismiss = viewModel::consumeNetworkMessage
                    )
                }
            }
            if (exercises.isEmpty() && !isLoading) {
                item {
                    Text(
                        stringResource(R.string.exercises_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
            items(exercises, key = { it.id }) { exercise ->
                ExerciseCard(
                    exercise = exercise,
                    onEdit = { editing = exercise; showForm = true },
                    onDelete = { deleting = exercise }
                )
            }
        }
    }

    if (showForm) {
        ExerciseFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = {
                viewModel.save(it)
                showForm = false
            }
        )
    }
    deleting?.let { exercise ->
        ConfirmDeleteDialog(
            message = stringResource(R.string.exercises_delete_confirm, exercise.name),
            onConfirm = { viewModel.delete(exercise); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_hide)) }
            }
        }
    }
}

@Composable
private fun ExerciseCard(exercise: Exercise, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                val details = listOf(
                    stringResource(exercise.category.titleRes),
                    exercise.muscleGroup,
                    stringResource(R.string.exercise_difficulty_label, exercise.difficulty)
                ).filter { it.isNotBlank() }.joinToString(" · ")
                Text(details, style = MaterialTheme.typography.bodySmall)
                if (exercise.description.isNotBlank()) {
                    Text(
                        exercise.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            EditDeleteButtons(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun ExerciseFormDialog(
    initial: Exercise?,
    onDismiss: () -> Unit,
    onSave: (Exercise) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: ExerciseCategory.STRENGTH) }
    var muscleGroup by remember { mutableStateOf(initial?.muscleGroup ?: "") }
    var difficulty by remember { mutableStateOf(initial?.difficulty ?: 1) }
    var animationUrl by remember { mutableStateOf(initial?.animationUrl ?: "") }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) stringResource(R.string.exercise_form_new) else stringResource(R.string.exercise_form_edit)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_name)) }, singleLine = true,
                    isError = name.isBlank(), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description, onValueChange = { description = it },
                    label = { Text(stringResource(R.string.field_description)) }, modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.field_category), style = MaterialTheme.typography.labelLarge)
                OptionChips(
                    options = ExerciseCategory.entries.toList(),
                    selected = category,
                    label = { stringResource(it.titleRes) },
                    onSelect = { category = it }
                )
                OutlinedTextField(
                    value = muscleGroup, onValueChange = { muscleGroup = it },
                    label = { Text(stringResource(R.string.field_muscle_group)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.field_difficulty), style = MaterialTheme.typography.labelLarge)
                OptionChips(
                    options = listOf(1, 2, 3, 4, 5),
                    selected = difficulty,
                    label = { it.toString() },
                    onSelect = { difficulty = it }
                )
                OutlinedTextField(
                    value = animationUrl, onValueChange = { animationUrl = it },
                    label = { Text(stringResource(R.string.field_animation_url)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = videoUrl, onValueChange = { videoUrl = it },
                    label = { Text(stringResource(R.string.field_video_url)) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Exercise(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            description = description.trim(),
                            category = category,
                            muscleGroup = muscleGroup.trim(),
                            difficulty = difficulty,
                            animationUrl = animationUrl.trim(),
                            videoUrl = videoUrl.trim()
                        )
                    )
                }
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
