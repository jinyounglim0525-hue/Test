package com.team.smstoslack

/** SMS/카톡 공용: 인증번호 추출, 키워드 판별, 슬랙 메시지 조립 */
object Forward {
    val KEYWORDS = Regex("인증|확인번호|승인번호|보안|코드|비밀번호|OTP|verif|code|passcode", RegexOption.IGNORE_CASE)
    private val CODE = Regex("(?<![0-9])[0-9]{4,8}(?![0-9])")

    fun hasKeyword(body: String) = KEYWORDS.containsMatchIn(body)
    fun extractCode(body: String): String? = CODE.find(body)?.value

    fun buildText(source: String, from: String, body: String): String {
        val code = extractCode(body)
        return buildString {
            if (code != null) append("🔑 *인증번호 ${SlackSender.esc(code)}*\n")
            append("$source: ${SlackSender.esc(from)}\n")
            append("```${SlackSender.esc(body)}```")
        }
    }
}
