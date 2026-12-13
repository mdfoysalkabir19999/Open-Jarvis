package com.mdfoysalkabir.openjarvis.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mdfoysalkabir.openjarvis.data.ReminderStore

/** Re-schedules future reminders after the phone restarts. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = ReminderStore(context)
        val now = System.currentTimeMillis()
        val future = store.load().filter { it.triggerAtMillis > now }
        store.save(future)
        future.forEach { ReminderScheduler.schedule(context, it) }
    }
}
