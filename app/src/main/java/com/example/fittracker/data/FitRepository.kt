package com.example.fittracker.data

import com.example.fittracker.data.db.AppDatabase
import com.example.fittracker.data.model.Exercise
import com.example.fittracker.data.model.User
import com.example.fittracker.data.model.Workout
import com.example.fittracker.data.model.WorkoutExercise
import com.example.fittracker.data.model.WorkoutExerciseWithExercise
import com.example.fittracker.data.model.WorkoutPhoto
import com.example.fittracker.data.model.WorkoutSet
import com.example.fittracker.data.remote.ExerciseApi
import com.example.fittracker.data.remote.toExercise
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.File
import com.example.fittracker.data.remote.ExerciseNames

/** Результат загрузки каталога из сети. */
data class ImportResult(val total: Int, val added: Int)

/** Сервер вернул корректный ответ, но без упражнений. */
class EmptyCatalogException : Exception("Empty exercise catalog")

/** Единая точка доступа к данным: ViewModel не знает про DAO и Retrofit напрямую. */
class FitRepository(
    db: AppDatabase,
    private val exerciseApi: ExerciseApi,
    private val names: ExerciseNames
) {
    private val userDao = db.userDao()
    private val exerciseDao = db.exerciseDao()
    private val workoutDao = db.workoutDao()
    private val workoutExerciseDao = db.workoutExerciseDao()
    private val setDao = db.workoutSetDao()
    private val photoDao = db.workoutPhotoDao()

    // ---- Read ----
    val users: Flow<List<User>> = userDao.observeAll()
    val exercises: Flow<List<Exercise>> = exerciseDao.observeAll()
    fun workoutsOf(userId: Long): Flow<List<Workout>> = workoutDao.observeByUser(userId)
    fun workout(id: Long): Flow<Workout?> = workoutDao.observeById(id)
    fun workoutExercises(workoutId: Long): Flow<List<WorkoutExerciseWithExercise>> =
        workoutExerciseDao.observeByWorkout(workoutId)
    fun sets(workoutId: Long): Flow<List<WorkoutSet>> = setDao.observeByWorkout(workoutId)
    fun photos(workoutId: Long): Flow<List<WorkoutPhoto>> = photoDao.observeByWorkout(workoutId)

    // ---- Сеть ----
    /**
     * Загружает каталог упражнений с сервера и добавляет в локальную БД те,
     * которых там ещё нет (сравнение по названию). Исключения сети пробрасываются наверх.
     */
    suspend fun refreshExercisesFromNetwork(): ImportResult {
        val russianId = findRussianLanguageId()
        var remote = exerciseApi.getExercises(language = russianId).results.orEmpty()
            .mapNotNull { it.toExercise(listOf(russianId), names) }
        // Если русских переводов нет, показываем английские.
        if (remote.isEmpty()) {
            remote = exerciseApi.getExercises(language = ExerciseApi.LANGUAGE_ENGLISH).results.orEmpty()
                .mapNotNull { it.toExercise(listOf(ExerciseApi.LANGUAGE_ENGLISH), names) }
        }
        if (remote.isEmpty()) throw EmptyCatalogException()

        val existing = exerciseDao.getAllNames().map { it.lowercase() }.toHashSet()
        val fresh = remote
            .distinctBy { it.name.lowercase() }
            .filter { it.name.lowercase() !in existing }
        fresh.forEach { exerciseDao.insert(it) }
        return ImportResult(total = remote.size, added = fresh.size)
    }

    /** id русского языка на сервере; при ошибке запроса используется значение по умолчанию. */
    private suspend fun findRussianLanguageId(): Int = try {
        exerciseApi.getLanguages().results.orEmpty()
            .firstOrNull { it.shortName.equals("ru", ignoreCase = true) }?.id
            ?: ExerciseApi.LANGUAGE_RUSSIAN_DEFAULT
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ExerciseApi.LANGUAGE_RUSSIAN_DEFAULT
    }

    // ---- Create / Update (id == 0 -> новая запись) ----
    suspend fun save(user: User): Long =
        if (user.id == 0L) userDao.insert(user) else { userDao.update(user); user.id }

    suspend fun save(exercise: Exercise): Long =
        if (exercise.id == 0L) exerciseDao.insert(exercise) else { exerciseDao.update(exercise); exercise.id }

    suspend fun save(workout: Workout): Long =
        if (workout.id == 0L) workoutDao.insert(workout) else { workoutDao.update(workout); workout.id }

    suspend fun save(item: WorkoutExercise): Long =
        if (item.id == 0L) workoutExerciseDao.insert(item) else { workoutExerciseDao.update(item); item.id }

    suspend fun save(set: WorkoutSet): Long =
        if (set.id == 0L) setDao.insert(set) else { setDao.update(set); set.id }

    // ---- Фотоотчёты ----
    suspend fun addPhoto(workoutId: Long, file: File): Long =
        photoDao.insert(
            WorkoutPhoto(workoutId = workoutId, filePath = file.absolutePath, createdAt = System.currentTimeMillis())
        )

    suspend fun delete(photo: WorkoutPhoto) {
        File(photo.filePath).delete()
        photoDao.delete(photo)
    }

    // ---- Delete ----
    suspend fun delete(user: User) = userDao.delete(user)
    suspend fun delete(exercise: Exercise) = exerciseDao.delete(exercise)
    suspend fun delete(workout: Workout) {
        // Файлы фотоотчётов удаляем вместе с тренировкой, строки в БД удалятся каскадом.
        photoDao.getByWorkout(workout.id).forEach { File(it.filePath).delete() }
        workoutDao.delete(workout)
    }
    suspend fun delete(item: WorkoutExercise) = workoutExerciseDao.delete(item)
    suspend fun delete(set: WorkoutSet) = setDao.delete(set)
}
