package com.example.fittracker.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val WORKOUT_REMINDERS = "workout_reminders"

    /** Создаёт канал уведомлений. Повторный вызов безопасен. */
    fun create(context: Context) {
        val channel = NotificationChannel(
            WORKOUT_REMINDERS,
            "Напоминания о тренировках",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Напоминание о запланированной тренировке в выбранное время"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
