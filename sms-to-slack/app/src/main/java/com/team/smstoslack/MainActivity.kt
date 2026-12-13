package com.team.smstoslack

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var etHook: EditText
    private lateinit var etKakao: EditText
    private lateinit var tvStatus: TextView
    private lateinit var tvLog: TextView
    private val ui = Handler(Looper.getMainLooper())

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(24))
        }
        val scroll = ScrollView(this).apply { addView(root) }
        setContentView(scroll)

        fun label(t: String) = TextView(this).apply {
            text = t; textSize = 15f; setPadding(0, dp(14), 0, dp(4))
        }
        fun button(t: String, onClick: () -> Unit) = Button(this).apply {
            text = t; setOnClickListener { onClick() }
        }

        root.addView(TextView(this).apply {
            text = "📩 인증번호 → 슬랙 자동 전달"; textSize = 20f
        })

        tvStatus = TextView(this).apply { textSize = 15f; setPadding(0, dp(10), 0, 0) }
        root.addView(tvStatus)

        root.addView(label("① 슬랙 웹훅 주소 (https://hooks.slack.com/services/...)"))
        etHook = EditText(this).apply {
            setText(Prefs.getHook(this@MainActivity))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(false); minLines = 2
        }
        root.addView(etHook)
        root.addView(button("저장") { save() })

        root.addView(label("② 문자 읽기 권한"))
        root.addView(button("문자 권한 허용") {
            requestPermissions(arrayOf(Manifest.permission.RECEIVE_SMS), 1)
        })
        root.addView(button("앱 정보 열기 (권한이 막혔을 때)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        root.addView(label("③ 배터리 절약 예외 (꼭 하세요. 안 하면 문자가 누락될 수 있음)"))
        root.addView(button("배터리 최적화 제외") { askIgnoreBattery() })

        root.addView(label("④ 카카오톡 알림 읽기 (하나카드 등 알림톡용)"))
        root.addView(button("알림 접근 허용 (목록에서 이 앱을 켜세요)") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        })
        root.addView(label("카톡 발신자 이름 필터 (쉼표로 구분. 예: 하나카드)"))
        etKakao = EditText(this).apply {
            setText(Prefs.getKakaoSenders(this@MainActivity))
            inputType = InputType.TYPE_CLASS_TEXT
            hint = "비우면 인증 키워드가 있는 모든 카톡 알림 전달"
        }
        root.addView(etKakao)
        root.addView(button("카톡 필터 저장") {
            Prefs.setKakaoSenders(this, etKakao.text.toString())
            Toast.makeText(this, "저장되었습니다", Toast.LENGTH_SHORT).show()
        })

        root.addView(label("⑤ 문자 전달 옵션"))
        root.addView(CheckBox(this).apply {
            text = "인증/코드 관련 문자만 전달 (끄면 모든 문자를 전달)"
            isChecked = Prefs.getFilter(this@MainActivity)
            setOnCheckedChangeListener { _, c -> Prefs.setFilter(this@MainActivity, c) }
        })

        root.addView(label("⑥ 테스트"))
        root.addView(button("슬랙으로 테스트 메시지 보내기") { sendTest() })

        root.addView(label("최근 전달 기록"))
        tvLog = TextView(this).apply { textSize = 13f }
        root.addView(tvLog)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun save() {
        val v = etHook.text.toString().trim()
        if (!v.startsWith("https://hooks.slack.com/")) {
            Toast.makeText(this, "슬랙 웹훅 주소 형식이 아닙니다", Toast.LENGTH_LONG).show()
            return
        }
        Prefs.setHook(this, v)
        Toast.makeText(this, "저장되었습니다", Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun sendTest() {
        val hook = etHook.text.toString().trim().ifBlank { Prefs.getHook(this) }
        if (hook.isBlank()) {
            Toast.makeText(this, "먼저 웹훅 주소를 저장하세요", Toast.LENGTH_LONG).show(); return
        }
        Toast.makeText(this, "전송 중...", Toast.LENGTH_SHORT).show()
        Thread {
            val (ok, msg) = SlackSender.post(hook, "✅ 테스트 메시지입니다. 이 메시지가 보이면 연결 성공!")
            ui.post {
                Prefs.addLog(this, (if (ok) "✅ 테스트 성공" else "❌ 테스트 실패($msg)"))
                Toast.makeText(this, if (ok) "슬랙 채널을 확인하세요" else "실패: $msg", Toast.LENGTH_LONG).show()
                refresh()
            }
        }.start()
    }

    private fun askIgnoreBattery() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "이미 제외되어 있습니다", Toast.LENGTH_SHORT).show(); return
        }
        startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
        )
    }

    private fun refresh() {
        val perm = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
        val hook = Prefs.getHook(this).isNotBlank()
        val notifOk = (Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: "")
            .contains(packageName)
        val battery = (getSystemService(POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(packageName)
        tvStatus.text = buildString {
            append(if (hook) "✅ 웹훅 주소 저장됨\n" else "⬜ 웹훅 주소 미설정\n")
            append(if (perm) "✅ 문자 권한 허용됨\n" else "⬜ 문자 권한 필요\n")
            append(if (battery) "✅ 배터리 최적화 제외됨\n" else "⬜ 배터리 최적화 제외 필요\n")
            append(if (notifOk) "✅ 카톡 알림 접근 허용됨" else "⬜ 카톡 알림 접근 필요 (카톡 인증번호용)")
        }
        val log = Prefs.getLog(this)
        tvLog.text = if (log.isEmpty()) "(아직 없음)" else log.joinToString("\n")
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
        if (grantResults.firstOrNull() != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "권한이 막혔다면 '앱 정보 열기' → ⋮ → '제한된 설정 허용' 후 다시 시도", Toast.LENGTH_LONG).show()
        }
    }
}
