package com.team.smstoslack

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** 카카오톡 알림(알림톡 포함)을 읽어 인증번호를 슬랙으로 전달 */
class KakaoListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != KAKAO_PKG) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val app0 = applicationContext

        val ex = n.extras
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: ""
        if (text.isBlank()) { diag(app0, title, "본문 비어있음"); return }

        // 개인·업무 대화 유출 방지: 카톡은 '인증번호 + 숫자'가 붙어 있는 알림만 통과 (끌 수 없음)
        if (Forward.strictCode("$title $text") == null) { diag(app0, title, "'인증번호+숫자' 형식 아님"); return }

        val senders = Prefs.getKakaoSenders(this).split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (senders.isNotEmpty() && senders.none { title.contains(it, ignoreCase = true) }) {
            diag(app0, title, "발신자 필터 불일치(필터=${senders.joinToString("/")})"); return
        }

        // 같은 알림이 갱신되며 반복되는 경우 60초 내 중복 제거
        val key = "$title|$text"
        val now = System.currentTimeMillis()
        synchronized(recent) {
            recent.entries.removeAll { now - it.value > 60_000 }
            if (recent.containsKey(key)) return
            recent[key] = now
        }

        val hook = Prefs.getHook(this)
        if (hook.isBlank()) return

        val app = applicationContext
        val msg = Forward.buildText("카톡", title.ifBlank { "알 수 없음" }, text)
        Thread {
            val (ok, err) = SlackSender.post(hook, msg)
            Prefs.addLog(app, (if (ok) "✅ 카톡 전송 " else "❌ 카톡 실패($err) ") + title + " " + (Forward.extractCode(text) ?: ""))
        }.start()
    }

    override fun onListenerConnected() {
        Prefs.addLog(applicationContext, "🔌 카톡 알림 읽기 연결됨")
    }

    private fun diag(ctx: android.content.Context, title: String, reason: String) {
        // 진단용: 본문은 저장하지 않고 제목과 제외 사유만 기록 (폰 안에만 저장됨)
        Prefs.addLog(ctx, "🔍 카톡 제외[$reason] 제목=$title")
    }

    override fun onListenerDisconnected() {
        Prefs.addLog(applicationContext, "⚠️ 카톡 알림 읽기 연결 끊김 → 재연결 시도")
        // 시스템이 연결을 끊으면 재연결 요청
        requestRebind(ComponentName(this, KakaoListener::class.java))
    }

    companion object {
        private const val KAKAO_PKG = "com.kakao.talk"
        private val recent = HashMap<String, Long>()
    }
}
