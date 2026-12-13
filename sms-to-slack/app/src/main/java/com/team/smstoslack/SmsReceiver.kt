package com.team.smstoslack

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (msgs.isEmpty()) return

        val hook = Prefs.getHook(ctx)
        if (hook.isBlank()) return

        val body = msgs.joinToString("") { it.messageBody ?: "" }
        val sender = msgs.first().originatingAddress ?: "알 수 없음"

        if (Prefs.getFilter(ctx) && !Forward.hasKeyword(body)) return

        val code = Forward.extractCode(body)
        val text = Forward.buildText("발신", sender, body)

        val pending = goAsync()
        val app = ctx.applicationContext
        Thread {
            try {
                val (ok, msg) = SlackSender.post(hook, text)
                Prefs.addLog(app, (if (ok) "✅ 전송 " else "❌ 실패($msg) ") + sender + " " + (code ?: ""))
            } finally {
                pending.finish()
            }
        }.start()
    }

}
