package com.example.fittracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.fittracker.FitTrackerApplication

/** Триггер: срабатывает по расписанию, показывает уведомление и планирует следующее на завтра. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = (context.applicationContext as FitTrackerApplication).settings.state.value
        if (!settings.remindersEnabled) return
        ReminderNotifier.createChannel(context)
        ReminderNotifier.show(context)
        ReminderScheduler.schedule(context, settings.reminderHour, settings.reminderMinute)
    }
}
