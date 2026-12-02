package com.novaisland.pro.notifications

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.IslandSettingsStore

/**
 * Receives what the capsule sends back for the test notifications: an inline reply, a regular
 * action, or "hang up". The reply text is kept so the app can show it under Diagnostic système,
 * which proves the RemoteInput round-trip works end to end.
 */
class TestReplyReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_REPLY = "com.novaisland.pro.test.REPLY"
        const val ACTION_MARK_READ = "com.novaisland.pro.test.MARK_READ"
        const val ACTION_HANG_UP = "com.novaisland.pro.test.HANG_UP"
        const val KEY_REPLY = "reply_text"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notifications = NotificationManagerCompat.from(context)
        val message = when (intent.action) {
            ACTION_REPLY -> {
                val reply = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_REPLY)?.toString().orEmpty()
                IslandSettingsStore.diagnostics(context).edit {
                    putString(IslandSettings.KEY_LAST_TEST_REPLY, reply.ifBlank { "(vide)" })
                }
                notifications.cancel(TestNotifier.ID_ACTIONS)
                "Réponse reçue : $reply"
            }
            ACTION_MARK_READ -> {
                notifications.cancel(TestNotifier.ID_ACTIONS)
                "Action « marquer comme lu » reçue"
            }
            ACTION_HANG_UP -> {
                notifications.cancel(TestNotifier.ID_CALL)
                "Action « raccrocher » reçue"
            }
            else -> return
        }
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }
}
