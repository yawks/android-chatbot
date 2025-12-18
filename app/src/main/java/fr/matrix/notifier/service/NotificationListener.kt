package fr.matrix.notifier.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import fr.matrix.notifier.MatrixSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val sharedPrefs = getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        val selectedApps = sharedPrefs.getStringSet("selected_apps", emptySet()) ?: emptySet()

        if (selectedApps.contains(packageName)) {
            val notification = sbn.notification
            val title = notification.extras.getString("android.title")
            val text = notification.extras.getString("android.text")
            val appIcon = getAppIcon(packageName)

            scope.launch {
                val mxcUrl = uploadIcon(appIcon)
                val htmlMessage = if (mxcUrl != null) {
                    "<img src=\"$mxcUrl\" width=\"32\"/> <b>$title</b><br/>$text"
                } else {
                    "<b>$title</b><br/>$text"
                }
                val textMessage = "$title\n$text"
                sendMessage(htmlMessage, textMessage)
            }
        }
    }

    private suspend fun uploadIcon(icon: Drawable?): String? {
        if (icon == null) return null
        val session = MatrixSessionManager.getSession() ?: return null
        val bitmap = icon.toBitmap()
        val byteArrayOutputStream = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        return session.contentUploadService().uploadByteArray(byteArray, "icon.png", "image/png")
    }

    private fun getAppIcon(packageName: String): Drawable? {
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            null
        }
    }

    private fun sendMessage(htmlMessage: String, textMessage: String) {
        scope.launch {
            val session = MatrixSessionManager.getSession()
            if (session != null) {
                val rooms = session.roomService().getRooms()
                for (room in rooms) {
                    if (room.isDirect) {
                        room.sendService().sendFormattedTextMessage(htmlMessage, textMessage)
                    }
                }
                MatrixSessionManager.scheduleStopSync()
            }
        }
    }
}