package com.team.smstoslack

/** SMS/카톡 공용: 인증번호 추출, 키워드 판별, 슬랙 메시지 조립 */
object Forward {
    val KEYWORDS = Regex("인증|확인번호|승인번호|보안|코드|비밀번호|OTP|verif|code|passcode", RegexOption.IGNORE_CASE)
    private val CODE = Regex("(?<![0-9])[0-9]{4,8}(?![0-9])")

    fun hasKeyword(body: String) = KEYWORDS.containsMatchIn(body)

    /**
     * 엄격 판정: '인증번호/승인번호/OTP' 같은 단어 바로 근처(30자 이내)에 4~8자리 숫자가 있을 때만 인정.
     * 카톡처럼 개인·업무 대화가 섞이는 경로에서 사용 (예: 'QR코드', '2027년' 같은 오탐 방지)
     */
    private val STRICT = Regex(
        "(?:인증|승인|확인|보안|일회용)\\s*(?:번호|코드)[^0-9]{0,30}(?<![0-9])([0-9]{4,8})(?![0-9])" +
        "|(?:otp|verification code|auth code|security code|passcode)[^0-9]{0,30}(?<![0-9])([0-9]{4,8})(?![0-9])" +
        "|(?<![0-9])([0-9]{4,8})(?![0-9])[^0-9]{0,6}(?:은|는|이|가)?\\s*(?:인증|승인)\\s*(?:번호|코드)",
        RegexOption.IGNORE_CASE
    )

    fun strictCode(body: String): String? {
        val m = STRICT.find(body) ?: return null
        return (1..3).map { m.groupValues[it] }.firstOrNull { it.isNotEmpty() }
    }

    fun extractCode(body: String): String? = strictCode(body) ?: CODE.find(body)?.value

    fun buildText(source: String, from: String, body: String): String {
        val code = extractCode(body)
        return buildString {
            if (code != null) append("🔑 *인증번호 ${SlackSender.esc(code)}*\n")
            append("$source: ${SlackSender.esc(from)}\n")
            append("```${SlackSender.esc(body.take(400))}```")
        }
    }
}
