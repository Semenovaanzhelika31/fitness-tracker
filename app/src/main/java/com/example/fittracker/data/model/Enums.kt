package com.example.fittracker.data.model
import androidx.annotation.StringRes
import com.example.fittracker.R

/** Цель пользователя. Room сохраняет enum как строку (имя константы). */
enum class Goal(@StringRes val titleRes: Int) {
    WEIGHT_LOSS(R.string.goal_weight_loss),
    MUSCLE_GAIN(R.string.goal_muscle_gain),
    MAINTENANCE(R.string.goal_maintenance)
}

/** Категория упражнения. */
enum class ExerciseCategory(@StringRes val titleRes: Int) {
    STRENGTH(R.string.category_strength),
    CARDIO(R.string.category_cardio),
    STRETCHING(R.string.category_stretching)
}
