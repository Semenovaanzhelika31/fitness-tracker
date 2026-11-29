package com.example.fittracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.fittracker.FitTrackerApplication

/** После перезагрузки телефона будильники сбрасываются, поэтому расписание ставится заново. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val settings = (context.applicationContext as FitTrackerApplication).settings.state.value
        if (settings.remindersEnabled) {
            ReminderScheduler.schedule(context, settings.reminderHour, settings.reminderMinute)
        }
    }
}
