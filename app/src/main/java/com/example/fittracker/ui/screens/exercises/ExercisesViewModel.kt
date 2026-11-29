package com.example.fittracker.ui.screens.exercises

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittracker.FitTrackerApplication
import com.example.fittracker.data.EmptyCatalogException
import com.example.fittracker.data.model.Exercise
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** Состояние загрузки каталога из сети. */
sealed interface NetworkState {
    data object Idle : NetworkState
    data object Loading : NetworkState
    data class Success(val message: String) : NetworkState
    data class Error(val message: String) : NetworkState
}

class ExercisesViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = (app as FitTrackerApplication).repository

    val exercises: StateFlow<List<Exercise>> = repository.exercises
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _network = MutableStateFlow<NetworkState>(NetworkState.Idle)
    val network: StateFlow<NetworkState> = _network.asStateFlow()

    fun save(exercise: Exercise) {
        viewModelScope.launch { repository.save(exercise) }
    }

    fun delete(exercise: Exercise) {
        viewModelScope.launch { repository.delete(exercise) }
    }

    /** Загружает каталог упражнений из сети; повторный запрос во время загрузки игнорируется. */
    fun loadFromNetwork() {
        if (_network.value is NetworkState.Loading) return
        _network.value = NetworkState.Loading
        viewModelScope.launch {
            _network.value = try {
                val result = repository.refreshExercisesFromNetwork()
                NetworkState.Success(
                    if (result.added == 0) "Новых упражнений нет: каталог уже загружен"
                    else "Добавлено упражнений: ${result.added}"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: EmptyCatalogException) {
                NetworkState.Error("Сервер вернул пустой каталог")
            } catch (e: HttpException) {
                NetworkState.Error("Ошибка сервера (код ${e.code()}). Попробуйте позже")
            } catch (e: IOException) {
                NetworkState.Error("Нет соединения с интернетом")
            } catch (e: Exception) {
                NetworkState.Error("Не удалось загрузить упражнения")
            }
        }
    }

    /** Сообщение показано пользователю: возвращаем состояние в исходное. */
    fun consumeNetworkMessage() {
        if (_network.value is NetworkState.Success || _network.value is NetworkState.Error) {
            _network.value = NetworkState.Idle
        }
    }
}
