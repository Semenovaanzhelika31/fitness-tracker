package com.example.fittracker.ui.screens.workout

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.FitTrackerApplication
import com.example.fittracker.data.model.Exercise
import com.example.fittracker.data.model.Workout
import com.example.fittracker.data.model.WorkoutExercise
import com.example.fittracker.data.model.WorkoutExerciseWithExercise
import com.example.fittracker.data.model.WorkoutSet
import com.example.fittracker.data.prefs.SettingsState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import com.example.fittracker.R

/** Экран тренировки: начало, запись подходов в БД и завершение. */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModel(app: Application) : AndroidViewModel(app) {
    private val application = app as FitTrackerApplication
    private val repository = application.repository

    val settings: StateFlow<SettingsState> = application.settings.state

    val exercises: StateFlow<List<Exercise>> = repository.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Текущая (ещё не завершённая) тренировка или null. */
    private val _active = MutableStateFlow<Workout?>(null)
    val active: StateFlow<Workout?> = _active.asStateFlow()

    val items: StateFlow<List<WorkoutExerciseWithExercise>> = _active
        .flatMapLatest { w -> if (w == null) flowOf(emptyList()) else repository.workoutExercises(w.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val sets: StateFlow<List<WorkoutSet>> = _active
        .flatMapLatest { w -> if (w == null) flowOf(emptyList()) else repository.sets(w.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() { _message.value = null }

    fun start() {
        val userId = settings.value.currentUserId
        viewModelScope.launch {
            // Список пользователей читаем напрямую из БД: StateFlow без подписчика был бы пустым.
            if (repository.users.first().none { it.id == userId }) {
                _message.value = getApplication<Application>().getString(R.string.workout_need_user)
                return@launch
            }
            val now = System.currentTimeMillis()
            val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val workout = Workout(
                userId = userId, date = dayStart,
                startTime = now, endTime = now, durationSeconds = 0
            )
            _active.value = workout.copy(id = repository.save(workout))
        }
    }

    /** Записывает подход: при первом подходе упражнение добавляется в тренировку. */
    fun recordSet(exercise: Exercise, reps: Int, weightKg: Double) {
        val workout = _active.value ?: return
        viewModelScope.launch {
            val existing = items.value.firstOrNull { it.exercise.id == exercise.id }?.workoutExercise
            val workoutExerciseId = existing?.id ?: repository.save(
                WorkoutExercise(
                    workoutId = workout.id,
                    exerciseId = exercise.id,
                    orderIndex = (items.value.maxOfOrNull { it.workoutExercise.orderIndex } ?: 0) + 1
                )
            )
            val number = sets.value.count { it.workoutExerciseId == workoutExerciseId } + 1
            repository.save(
                WorkoutSet(workoutExerciseId = workoutExerciseId, setNumber = number, reps = reps, weightKg = weightKg)
            )
        }
    }

    fun deleteSet(set: WorkoutSet) {
        viewModelScope.launch { repository.delete(set) }
    }

    fun finish() {
        val workout = _active.value ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.save(workout.copy(endTime = now, durationSeconds = (now - workout.startTime) / 1000))
            _active.value = null
            _message.value = getApplication<Application>().getString(R.string.workout_saved)
        }
    }
}
