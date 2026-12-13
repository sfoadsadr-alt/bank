package com.example.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

data class RawSmsMessage(
  val address: String,
  val body: String,
  val dateMillis: Long,
)

interface SmsInboxDataSource {
  fun hasReadSmsPermission(): Boolean
  fun readRecentInboxMessages(limit: Int = 500): List<RawSmsMessage>
}

class AndroidSmsInboxDataSource(private val context: Context) : SmsInboxDataSource {

  override fun hasReadSmsPermission(): Boolean {
    return ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
      PackageManager.PERMISSION_GRANTED
  }

  override fun readRecentInboxMessages(limit: Int): List<RawSmsMessage> {
    if (!hasReadSmsPermission()) return emptyList()

    val messages = mutableListOf<RawSmsMessage>()
    val projection = arrayOf(
      Telephony.Sms.Inbox.ADDRESS,
      Telephony.Sms.Inbox.BODY,
      Telephony.Sms.Inbox.DATE,
    )
    val sortOrder = "${Telephony.Sms.Inbox.DATE} DESC"

    try {
      context.contentResolver.query(
        Telephony.Sms.Inbox.CONTENT_URI,
        projection,
        null,
        null,
        sortOrder,
      )?.use { cursor ->
        val addressCol = cursor.getColumnIndex(Telephony.Sms.Inbox.ADDRESS)
        val bodyCol = cursor.getColumnIndex(Telephony.Sms.Inbox.BODY)
        val dateCol = cursor.getColumnIndex(Telephony.Sms.Inbox.DATE)

        while (cursor.moveToNext() && messages.size < limit) {
          val address = if (addressCol >= 0) cursor.getString(addressCol).orEmpty() else ""
          val body = if (bodyCol >= 0) cursor.getString(bodyCol).orEmpty() else ""
          val dateMillis =
            if (dateCol >= 0) cursor.getLong(dateCol) else System.currentTimeMillis()
          if (body.isNotBlank()) {
            messages.add(RawSmsMessage(address = address, body = body, dateMillis = dateMillis))
          }
        }
      }
    } catch (_: SecurityException) {
      return emptyList()
    }
    return messages
  }
}
