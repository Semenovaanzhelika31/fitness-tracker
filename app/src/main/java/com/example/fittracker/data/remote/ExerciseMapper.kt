package com.example.fittracker.data.remote

import androidx.core.text.HtmlCompat
import com.example.fittracker.data.model.Exercise
import com.example.fittracker.data.model.ExerciseCategory

private val categoryNames = mapOf(
    "abs" to "Пресс",
    "arms" to "Руки",
    "back" to "Спина",
    "calves" to "Икры",
    "cardio" to "Кардио",
    "chest" to "Грудь",
    "legs" to "Ноги",
    "shoulders" to "Плечи"
)

private val muscleNames = mapOf(
    "abs" to "Пресс",
    "biceps" to "Бицепс",
    "biceps brachii" to "Бицепс",
    "brachialis" to "Брахиалис",
    "calves" to "Икры",
    "chest" to "Грудь",
    "glutes" to "Ягодицы",
    "hamstrings" to "Бицепс бедра",
    "lats" to "Широчайшие",
    "obliquus externus abdominis" to "Косые мышцы живота",
    "quads" to "Квадрицепс",
    "serratus anterior" to "Зубчатая мышца",
    "shoulders" to "Плечи",
    "soleus" to "Камбаловидная мышца",
    "traps" to "Трапеции",
    "triceps" to "Трицепс",
    "triceps brachii" to "Трицепс"
)

/**
 * Преобразует ответ сервера в Entity. Перевод выбирается по списку предпочтительных
 * языков [preferredLanguages] (например, русский, затем английский).
 * Возвращает null, если подходящего перевода с названием нет.
 */
fun ExerciseInfoDto.toExercise(preferredLanguages: List<Int>): Exercise? {
    val named = translations.orEmpty().filter { !it.name.isNullOrBlank() }
    val translation = preferredLanguages.firstNotNullOfOrNull { lang ->
        named.firstOrNull { it.language == lang }
    } ?: return null

    val name = translation.name.orEmpty().trim()
    val categoryName = category?.name.orEmpty()

    val muscle = muscles
        ?.firstNotNullOfOrNull { m ->
            val en = m.nameEn?.takeIf(String::isNotBlank) ?: m.name?.takeIf(String::isNotBlank)
            en?.let { muscleNames[it.lowercase()] ?: it }
        }
        ?: categoryNames[categoryName.lowercase()]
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
