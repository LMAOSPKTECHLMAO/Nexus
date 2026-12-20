package com.nexus.systemconsole

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Runs only after the user explicitly enables NEXUS in Android's notification access settings. */
class NexusNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString().orEmpty()
        val line = "${System.currentTimeMillis()}|${sbn.packageName}|${title.replace('|',' ')}|${body.replace('|',' ')}"
        val prefs = getSharedPreferences("nexus_notifications", MODE_PRIVATE)
        val old = prefs.getString("items", "").orEmpty().lines().filter { it.isNotBlank() }
        prefs.edit().putString("items", (listOf(line) + old).take(30).joinToString("\n")).apply()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) = Unit
}
