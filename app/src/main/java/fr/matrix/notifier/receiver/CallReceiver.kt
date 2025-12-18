package fr.matrix.notifier.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import fr.matrix.notifier.MatrixSessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
            if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                val contactName = getContactName(context, incomingNumber)
                val message = "<b>Incoming call</b><br/>From: ${contactName ?: incomingNumber}"
                sendMessage(context, message) {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun getContactName(context: Context, phoneNumber: String?): String? {
        if (phoneNumber == null) return null
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val selection = "${ContactsContract.CommonDataKinds.Phone.NUMBER} = ?"
        val selectionArgs = arrayOf(phoneNumber)
        val cursor = context.contentResolver.query(uri, projection, selection, selectionArgs, null)
        cursor?.use {
            if (it.moveToFirst()) {
                return it.getString(0)
            }
        }
        return null
    }

    private fun sendMessage(context: Context, message: String, onFinished: () -> Unit) {
        scope.launch {
            try {
                val session = MatrixSessionManager.getSession()
                if (session != null) {
                    val rooms = session.roomService().getRooms()
                    for (room in rooms) {
                        if (room.isDirect) {
                            room.sendService().sendFormattedTextMessage(message, message)
                        }
                    }
                    MatrixSessionManager.scheduleStopSync()
                }
            } finally {
                onFinished()
            }
        }
    }
}