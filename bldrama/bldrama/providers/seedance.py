"""Seedance (BytePlus ModelArk) 연동.

확인 필요: 엔드포인트/모델 ID/파라미터 표기는 BytePlus 콘솔 최신 문서와 대조하세요.
환경변수:
  ARK_API_KEY   (필수)
  ARK_BASE_URL  (기본 https://ark.ap-southeast.bytepluses.com/api/v3)
  SEEDANCE_MODEL(기본 seedance-1-0-lite-i2v-250428 등, 계정에서 활성화된 모델 ID)
"""
import base64, json, mimetypes, time, urllib.request
from .base import VideoProvider
from ..config import env


class SeedanceProvider(VideoProvider):
    name = "seedance"

    def __init__(self):
        self.key = env("ARK_API_KEY")
        if not self.key:
            raise SystemExit("ARK_API_KEY 환경변수가 필요합니다.")
        self.base = env("ARK_BASE_URL", "https://ark.ap-southeast.bytepluses.com/api/v3")
        self.model = env("SEEDANCE_MODEL", "seedance-1-0-lite-i2v-250428")

    def _req(self, method, path, body=None):
        r = urllib.request.Request(
            self.base + path, method=method,
            data=json.dumps(body).encode() if body else None,
            headers={"Authorization": f"Bearer {self.key}", "Content-Type": "application/json"})
        with urllib.request.urlopen(r, timeout=60) as f:
            return json.loads(f.read())

    def generate_clip(self, prompt, out_path, *, seconds, aspect_ratio, resolution, image_path=None):
        text = f"{prompt} --resolution {resolution} --duration {seconds} --ratio {aspect_ratio}"
        content = [{"type": "text", "text": text}]
        if image_path:
            mime = mimetypes.guess_type(image_path)[0] or "image/png"
            b64 = base64.b64encode(open(image_path, "rb").read()).decode()
            content.append({"type": "image_url", "image_url": {"url": f"data:{mime};base64,{b64}"}})
        task = self._req("POST", "/contents/generations/tasks", {"model": self.model, "content": content})
        tid = task["id"]
        for _ in range(120):  # 최대 약 10분 폴링
            time.sleep(5)
            st = self._req("GET", f"/contents/generations/tasks/{tid}")
            if st.get("status") == "succeeded":
                urllib.request.urlretrieve(st["content"]["video_url"], out_path)
                return out_path
            if st.get("status") in ("failed", "cancelled"):
                raise RuntimeError(f"Seedance 실패: {st}")
        raise TimeoutError(f"Seedance 시간 초과: {tid}")
