package com.spendsense.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.spendsense.app.SpendSenseApplication
import kotlinx.coroutines.launch

/** Captures new bank / UPI SMS alerts while the app is installed and auto-tracking is on. */
class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val app = context.applicationContext as? SpendSenseApplication
        if (app == null || !app.settings.autoTrack) return

        val rawMessages = SmsScanner.fromIntent(intent)
        if (rawMessages.isEmpty()) return

        val pendingResult = goAsync()
        app.applicationScope.launch {
            try {
                val parsed = SmsScanner.parseAll(rawMessages)
                if (parsed.isNotEmpty()) app.repository.insertAll(parsed)
            } catch (_: Exception) {
                // Never crash the SMS pipeline; the next inbox sync will retry.
            } finally {
                pendingResult.finish()
            }
        }
    }
}
