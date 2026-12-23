package com.spendsense.app.sms

import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.spendsense.app.data.Transaction

data class RawSms(
    val address: String?,
    val body: String,
    val timestamp: Long
)

object SmsScanner {

    private const val MAX_MESSAGES = 8000

    /** Reads the SMS inbox newer than [sinceMillis]. Never throws; returns an empty list on failure. */
    fun readInbox(context: Context, sinceMillis: Long): List<RawSms> {
        val result = ArrayList<RawSms>()
        val uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        try {
            context.contentResolver.query(
                uri,
                projection,
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(sinceMillis.toString()),
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                while (cursor.moveToNext() && result.size < MAX_MESSAGES) {
                    val body = cursor.getString(bodyIdx) ?: continue
                    val address = if (cursor.isNull(addressIdx)) null else cursor.getString(addressIdx)
                    val date = cursor.getLong(dateIdx)
                    if (body.isNotBlank()) result.add(RawSms(address, body, date))
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        return result
    }

    /** Extracts and reassembles multipart SMS from an SMS_RECEIVED broadcast. */
    fun fromIntent(intent: Intent): List<RawSms> {
        val messages = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (_: Exception) {
            null
        } ?: return emptyList()
        if (messages.isEmpty()) return emptyList()
        return messages
            .filter { !it.messageBody.isNullOrBlank() }
            .groupBy { (it.originatingAddress ?: it.displayOriginatingAddress ?: "") to it.timestampMillis }
            .map { (key, parts) ->
                RawSms(
                    address = key.first.ifBlank { null },
                    body = parts.joinToString("") { it.messageBody ?: "" },
                    timestamp = key.second
                )
            }
            .sortedBy { it.timestamp }
    }

    fun parseAll(rawMessages: List<RawSms>): List<Transaction> =
        rawMessages.mapNotNull { SmsParser.parse(it.body, it.address, it.timestamp) }
}
