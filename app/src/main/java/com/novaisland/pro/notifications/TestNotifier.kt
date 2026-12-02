package com.novaisland.pro.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.novaisland.pro.MainActivity
import com.novaisland.pro.R

/**
 * Posts real system notifications so the whole chain can be exercised: the listener reads them and
 * the overlay shows them. Handing the overlay a ready-made event would only test the drawing.
 */
object TestNotifier {
    const val CHANNEL_ID = "tests"
    const val ID_PLAIN = 4101
    const val ID_MULTILINE = 4102
    const val ID_ACTIONS = 4103
    const val ID_PROGRESS = 4104
    const val ID_CALL = 4105

    private val main = Handler(Looper.getMainLooper())

    private fun manager(context: Context): NotificationManagerCompat {
        val channel = NotificationChannel(CHANNEL_ID, "Tests de l'île", NotificationManager.IMPORTANCE_DEFAULT)
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        return NotificationManagerCompat.from(context)
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun builder(context: Context, title: String, text: String) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)

    fun sendPlain(context: Context) {
        manager(context).notify(ID_PLAIN, builder(context, "Message de test", "Ceci passe par le vrai chemin des notifications").build())
    }

    fun sendMultiline(context: Context) {
        val style = NotificationCompat.InboxStyle()
            .addLine("Première ligne")
            .addLine("Deuxième ligne")
            .addLine("Troisième ligne")
            .setSummaryText("3 messages")
        manager(context).notify(
            ID_MULTILINE,
            builder(context, "Conversation de test", "3 nouveaux messages").setStyle(style).build()
        )
    }

    /** One regular action plus an inline reply, which is what the capsule's reply row uses. */
    fun sendWithActions(context: Context) {
        val markRead = PendingIntent.getBroadcast(
            context,
            10,
            Intent(context, TestReplyReceiver::class.java).setAction(TestReplyReceiver.ACTION_MARK_READ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val reply = PendingIntent.getBroadcast(
            context,
            11,
            Intent(context, TestReplyReceiver::class.java).setAction(TestReplyReceiver.ACTION_REPLY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val input = RemoteInput.Builder(TestReplyReceiver.KEY_REPLY)
            .setLabel("Répondre")
            .build()

        val notification = builder(context, "Sofia", "Tu viens ce soir ?")
            .addAction(0, "Marquer comme lu", markRead)
            .addAction(
                NotificationCompat.Action.Builder(0, "Répondre", reply)
                    .addRemoteInput(input)
                    .setAllowGeneratedReplies(true)
                    .build()
            )
            .build()
        manager(context).notify(ID_ACTIONS, notification)
    }

    /** Mirrors a download: the same key is updated, which must refresh one slot, not stack. */
    fun sendProgress(context: Context) {
        var step = 10
        val notifications = manager(context)
        val tick = object : Runnable {
            override fun run() {
                notifications.notify(
                    ID_PROGRESS,
                    builder(context, "Téléchargement", "archive.zip — $step %")
                        .setProgress(100, step, false)
                        .setOnlyAlertOnce(true)
                        .setOngoing(step < 100)
                        .build()
                )
                if (step >= 100) {
                    main.postDelayed({ notifications.cancel(ID_PROGRESS) }, 1500L)
                    return
                }
                step += 15
                main.postDelayed(this, 800L)
            }
        }
        main.post(tick)
    }

    /** Two notifications in a row, to see how the capsule queues them. */
    fun sendPair(context: Context) {
        sendPlain(context)
        main.postDelayed({ sendMultiline(context) }, 2000L)
    }

    fun sendOngoingCall(context: Context) {
        val hangUp = PendingIntent.getBroadcast(
            context,
            12,
            Intent(context, TestReplyReceiver::class.java).setAction(TestReplyReceiver.ACTION_HANG_UP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = builder(context, "Maman", "Appel en cours")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "Raccrocher", hangUp)
            .build()
        manager(context).notify(ID_CALL, notification)
    }

    fun sendIncomingCall(context: Context) {
        val answer = PendingIntent.getActivity(
            context,
            13,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val decline = PendingIntent.getBroadcast(
            context,
            14,
            Intent(context, TestReplyReceiver::class.java).setAction(TestReplyReceiver.ACTION_HANG_UP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = builder(context, "Papa", "Appel entrant")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .addAction(0, "Répondre", answer)
            .addAction(0, "Refuser", decline)
            .build()
        manager(context).notify(ID_CALL, notification)
    }

    fun cancelAll(context: Context) {
        NotificationManagerCompat.from(context).cancelAll()
    }
}
