"""로그라인 -> 샷리스트(JSON). ANTHROPIC_API_KEY가 있으면 Claude로 생성, 없으면 템플릿."""
import json, urllib.request
from .config import env

SYSTEM = """당신은 BL 숏드라마 작가 겸 콘티 감독입니다. 완전한 가상 인물만 사용하고,
성인 등장인물만 쓰며, 성적 묘사 없이 감정선·시선·분위기 중심으로 씁니다.
반드시 아래 JSON 스키마만 출력합니다(설명 금지):
{"title":str,"characters":{"이름":"외형 묘사(영문, 고정 프롬프트)"},
 "shots":[{"id":int,"scene":str,"visual":"영문 장면 묘사","camera":"영문 카메라",
 "characters":["이름"],"dialogue":"한국어 대사(없으면 빈 문자열)","seconds":5}]}"""


def generate_shotlist(logline, total_seconds=180, clip_seconds=5, model=None):
    n = total_seconds // clip_seconds
    key = env("ANTHROPIC_API_KEY")
    if not key:
        return _template(logline, n, clip_seconds)
    body = {"model": model or env("CLAUDE_MODEL", "claude-sonnet-5-5"), "max_tokens": 16000,
            "system": SYSTEM,
            "messages": [{"role": "user", "content":
                          f"로그라인: {logline}\n컷 수: 정확히 {n}개, 컷당 {clip_seconds}초. "
                          "기승전결 구조, 마지막 컷은 여운 있는 엔딩."}]}
    r = urllib.request.Request("https://api.anthropic.com/v1/messages",
        data=json.dumps(body).encode(), method="POST",
        headers={"x-api-key": key, "anthropic-version": "2023-06-01", "content-type": "application/json"})
    with urllib.request.urlopen(r, timeout=300) as f:
        text = json.loads(f.read())["content"][0]["text"]
    return json.loads(text[text.index("{"): text.rindex("}") + 1])


def _template(logline, n, sec):
    return {"title": "Untitled (template)", "logline": logline,
            "characters": {"A": "tall man in his late 20s, black hair, white shirt",
                           "B": "slender man in his late 20s, brown hair, navy cardigan"},
            "shots": [{"id": i + 1, "scene": f"scene {i // 6 + 1}",
                       "visual": f"[TODO] describe shot {i + 1}", "camera": "medium shot",
                       "characters": ["A", "B"], "dialogue": "", "seconds": sec} for i in range(n)]}
