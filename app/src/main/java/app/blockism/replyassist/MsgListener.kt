package app.blockism.replyassist

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** Remembers only the latest incoming chat message, in memory, so the keyboard can suggest replies automatically. */
class MsgListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification
        if (n.category != Notification.CATEGORY_MESSAGE) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val t = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        Store.lastMessage = t
        Store.lastAt = System.currentTimeMillis()
    }
}
