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

        if (Prefs.getFilter(ctx) && !KEYWORDS.containsMatchIn(body)) return

        val code = CODE.find(body)?.value
        val text = buildString {
            if (code != null) append("🔑 *인증번호 ${SlackSender.esc(code)}*\n")
            append("발신: ${SlackSender.esc(sender)}\n")
            append("```${SlackSender.esc(body)}```")
        }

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

    companion object {
        private val KEYWORDS = Regex("인증|확인번호|승인번호|보안|코드|비밀번호|OTP|verif|code|passcode", RegexOption.IGNORE_CASE)
        private val CODE = Regex("(?<![0-9])[0-9]{4,8}(?![0-9])")
    }
}
