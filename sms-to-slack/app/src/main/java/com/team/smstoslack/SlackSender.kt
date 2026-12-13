package com.team.smstoslack

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object SlackSender {

    /** Slack 웹훅에 POST. 실패 시 최대 3회 재시도. 성공 여부 반환. (반드시 백그라운드 스레드에서 호출) */
    fun post(hookUrl: String, text: String): Pair<Boolean, String> {
        var last = "알 수 없는 오류"
        repeat(3) { attempt ->
            try {
                val conn = URL(hookUrl).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                val body = JSONObject().put("text", text).toString()
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) return true to "OK"
                last = "HTTP $code"
            } catch (e: Exception) {
                last = e.javaClass.simpleName + ": " + (e.message ?: "")
            }
            if (attempt < 2) Thread.sleep(2000L * (attempt + 1))
        }
        return false to last
    }

    /** Slack 특수문자 이스케이프 */
    fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
