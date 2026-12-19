package com.said.island.service

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * WhatsApp, Instagram, Telegram ve SMS bildirimlerini yakalayıp
 * IslandOverlayService'e gönderen servis.
 */
class IslandNotifListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val extras = notification.extras ?: return

        val pkg = sbn.packageName ?: return
        // Kendi servis bildirimimizi yoksay
        if (pkg == packageName) return

        val appName = when {
            pkg.contains("whatsapp") -> "WhatsApp"
            pkg.contains("instagram") -> "Instagram"
            pkg.contains("telegram") -> "Telegram"
            pkg.contains("messaging") || pkg.contains("mms") -> "SMS"
            else -> return
        }

        val sender = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (sender.isEmpty() && text.isEmpty()) return

        val intent = Intent(IslandOverlayService.ACTION_ISLAND_NOTIF).apply {
            setPackage(packageName)
            putExtra("app", appName)
            putExtra("sender", sender)
            putExtra("text", text)
        }
        sendBroadcast(intent)
    }
}
