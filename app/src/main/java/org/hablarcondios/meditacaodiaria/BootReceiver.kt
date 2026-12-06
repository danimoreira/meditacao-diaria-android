package org.hablarcondios.meditacaodiaria

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences(ReminderReceiver.PREFERENCES, Context.MODE_PRIVATE)
        if (prefs.getBoolean(ReminderReceiver.KEY_ENABLED, false)) {
            ReminderReceiver.schedule(
                context,
                prefs.getInt(ReminderReceiver.KEY_HOUR, 20),
                prefs.getInt(ReminderReceiver.KEY_MINUTE, 0)
            )
        }
    }
}
