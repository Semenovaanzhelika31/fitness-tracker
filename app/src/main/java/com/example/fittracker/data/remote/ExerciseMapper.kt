package com.example.fittracker.data.remote

import androidx.core.text.HtmlCompat
import com.example.fittracker.data.model.Exercise
import com.example.fittracker.data.model.ExerciseCategory
import android.content.res.Resources
import com.example.fittracker.R

/**
 * Названия мышц и категорий каталога на языке интерфейса. Ключи — латинские названия из API,
 * значения берутся из ресурсов (массивы muscle_names и api_category_names в том же порядке).
 */
class ExerciseNames(resources: Resources) {
    val muscles: Map<String, String> =
        MUSCLE_KEYS.zip(resources.getStringArray(R.array.muscle_names).toList()).toMap()
    val categories: Map<String, String> =
        CATEGORY_KEYS.zip(resources.getStringArray(R.array.api_category_names).toList()).toMap()

    private companion object {
        val MUSCLE_KEYS = listOf(
            "abs", "biceps", "biceps brachii", "brachialis", "calves", "chest", "glutes", "hamstrings",
            "lats", "obliquus externus abdominis", "quads", "serratus anterior", "shoulders", "soleus",
            "traps", "triceps", "triceps brachii"
        )
        val CATEGORY_KEYS = listOf("abs", "arms", "back", "calves", "cardio", "chest", "legs", "shoulders")
    }
}

/**
 * Преобразует ответ сервера в Entity. Перевод выбирается по списку предпочтительных
 * языков [preferredLanguages] (например, русский, затем английский).
 * Возвращает null, если подходящего перевода с названием нет.
 */
fun ExerciseInfoDto.toExercise(preferredLanguages: List<Int>, names: ExerciseNames): Exercise? {
    val named = translations.orEmpty().filter { !it.name.isNullOrBlank() }
    val translation = preferredLanguages.firstNotNullOfOrNull { lang ->
        named.firstOrNull { it.language == lang }
    } ?: return null

    val name = translation.name.orEmpty().trim()
    val categoryName = category?.name.orEmpty()

    val muscle = muscles
        ?.firstNotNullOfOrNull { m ->
            val en = m.nameEn?.takeIf(String::isNotBlank) ?: m.name?.takeIf(String::isNotBlank)
            en?.let { names.muscles[it.lowercase()] ?: it }
        }
        ?: names.categories[categoryName.lowercase()]
        ?: categoryName

    // Описание приходит в виде HTML — превращаем в обычный текст.
    val description = HtmlCompat
        .fromHtml(translation.description.orEmpty(), HtmlCompat.FROM_HTML_MODE_COMPACT)
        .toString()
        .trim()
        .take(500)

    val imageUrl = images?.firstOrNull { it.isMain == true && !it.image.isNullOrBlank() }?.image
        ?: images?.firstOrNull { !it.image.isNullOrBlank() }?.image
        ?: ""

    return Exercise(
        name = name,
        description = description,
        category = if (categoryName.equals("Cardio", ignoreCase = true)) {
            ExerciseCategory.CARDIO
        } else {
            ExerciseCategory.STRENGTH
        },
        muscleGroup = muscle,
        difficulty = 2,
        animationUrl = imageUrl,
        videoUrl = videos?.firstNotNullOfOrNull { it.video?.takeIf(String::isNotBlank) } ?: ""
    )
}
