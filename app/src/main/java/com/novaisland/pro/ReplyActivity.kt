package com.novaisland.pro

import android.app.PendingIntent
import android.app.RemoteInput
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.novaisland.pro.ui.NovaTheme
import com.novaisland.pro.ui.tr

/**
 * Small dialog that answers a notification straight from the capsule using its RemoteInput.
 * The reply is delivered by the PendingIntent the posting app provided, so nothing is proxied.
 */
class ReplyActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val actionIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("replyActionIntent", PendingIntent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<PendingIntent>("replyActionIntent")
        }
        val inputs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra("replyInputs", RemoteInput::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra("replyInputs") as? Array<RemoteInput>
        }
        val resultKey = intent.getStringExtra("replyResultKey")
        val appLabel = intent.getStringExtra("appLabel") ?: "Répondre"

        if (actionIntent == null || inputs.isNullOrEmpty() || resultKey == null) {
            finish()
            return
        }

        setContent {
            NovaTheme {
                Dialog(onDismissRequest = { finish() }) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 6.dp
                    ) {
                        var text by remember { mutableStateOf("") }
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(appLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                placeholder = { Text(tr("Votre réponse")) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { finish() }) { Text(tr("Annuler")) }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        sendReply(actionIntent, inputs, resultKey, text)
                                        finish()
                                    },
                                    enabled = text.isNotBlank()
                                ) { Text(tr("Envoyer")) }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun sendReply(
        actionIntent: PendingIntent,
        inputs: Array<RemoteInput>,
        resultKey: String,
        text: String
    ) {
        val fillIn = android.content.Intent()
        val results = Bundle().apply { putCharSequence(resultKey, text) }
        RemoteInput.addResultsToIntent(inputs, fillIn, results)
        runCatching { actionIntent.send(this, 0, fillIn) }
    }
}

/** Convenience builder used by the overlay service. */
fun replyIntent(
    context: android.content.Context,
    actionIntent: PendingIntent,
    inputs: Array<RemoteInput>,
    resultKey: String,
    appLabel: String
) = android.content.Intent(context, ReplyActivity::class.java).apply {
    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
    putExtra("replyActionIntent", actionIntent)
    putExtra("replyInputs", inputs)
    putExtra("replyResultKey", resultKey)
    putExtra("appLabel", appLabel)
}
