package com.example.fittracker

import android.app.Application
import com.example.fittracker.data.FitRepository
import com.example.fittracker.data.db.AppDatabase
import com.example.fittracker.data.prefs.UserSettings
import com.example.fittracker.data.remote.ApiClient
import com.example.fittracker.notifications.ReminderNotifier
import com.example.fittracker.notifications.ReminderScheduler
import com.example.fittracker.data.remote.ExerciseNames

/** Простой контейнер зависимостей приложения. */
class FitTrackerApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val repository: FitRepository by lazy { FitRepository(database, ApiClient.exerciseApi, ExerciseNames(resources)) }
    val settings: UserSettings by lazy { UserSettings(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.createChannel(this)
        // Если напоминания включены, восстанавливаем расписание при каждом запуске.
        val s = settings.state.value
        if (s.remindersEnabled) ReminderScheduler.schedule(this, s.reminderHour, s.reminderMinute)
    }
}
