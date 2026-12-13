package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.PasargadWalletApp
import com.example.sms.PasargadSmsParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsBroadcastReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

    val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
    if (messages.isNullOrEmpty()) return

    // Group multipart SMS messages by originating address
    val grouped = LinkedHashMap<String, Pair<StringBuilder, Long>>()
    for (sms in messages) {
      val sender = sms.displayOriginatingAddress ?: sms.originatingAddress.orEmpty()
      val body = sms.displayMessageBody ?: sms.messageBody.orEmpty()
      val timestamp = sms.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
      val entry = grouped.getOrPut(sender) { StringBuilder() to timestamp }
      entry.first.append(body)
    }

    val pasargadEntries =
      grouped.entries.filter { (sender, pair) ->
        PasargadSmsParser.isPasargadMessage(sender, pair.first.toString())
      }
    if (pasargadEntries.isEmpty()) return

    val app = context.applicationContext as? PasargadWalletApp ?: return
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        withTimeoutOrNull(8_000L) {
          val prefs = app.repository.getCurrentPreferences()
          if (!prefs.autoSyncEnabled) return@withTimeoutOrNull
          for ((sender, pair) in pasargadEntries) {
            app.repository.processIncomingSms(
              senderAddress = sender,
              rawBody = pair.first.toString(),
              receivedAtMillis = pair.second,
            )
          }
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
