package com.team.smstoslack

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 설정(웹훅 주소, 필터)과 최근 전송 기록을 저장합니다. */
object Prefs {
    private const val NAME = "cfg"
    private const val KEY_HOOK = "hook"
    private const val KEY_FILTER = "filter"
    private const val KEY_KAKAO = "kakao_senders"
    private const val KEY_LOG = "log"
    private const val MAX_LOG = 20

    private fun sp(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getHook(ctx: Context): String = sp(ctx).getString(KEY_HOOK, "") ?: ""
    fun setHook(ctx: Context, v: String) = sp(ctx).edit().putString(KEY_HOOK, v.trim()).apply()

    /** true면 '인증/코드' 등 키워드가 있는 문자만 전달 */
    fun getFilter(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_FILTER, true)
    fun setFilter(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean(KEY_FILTER, v).apply()

    /** 카톡 알림 제목(발신 채널명)에 포함되어야 하는 단어들(쉼표 구분). 비우면 키워드만으로 판단 */
    fun getKakaoSenders(ctx: Context): String = sp(ctx).getString(KEY_KAKAO, "하나카드") ?: "하나카드"
    fun setKakaoSenders(ctx: Context, v: String) = sp(ctx).edit().putString(KEY_KAKAO, v.trim()).apply()

    @Synchronized
    fun addLog(ctx: Context, line: String) {
        val ts = SimpleDateFormat("MM-dd HH:mm:ss", Locale.KOREA).format(Date())
        val old = getLog(ctx).toMutableList()
        old.add(0, "$ts  $line")
        sp(ctx).edit().putString(KEY_LOG, old.take(MAX_LOG).joinToString("\u0001")).apply()
    }

    fun getLog(ctx: Context): List<String> =
        (sp(ctx).getString(KEY_LOG, "") ?: "").split("\u0001").filter { it.isNotBlank() }
}
