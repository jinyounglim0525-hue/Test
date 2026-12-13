import subprocess
from .base import VideoProvider

SIZES = {"9:16": (720, 1280), "16:9": (1280, 720), "1:1": (720, 720)}


class MockProvider(VideoProvider):
    """API 없이 파이프라인 전체를 검증하기 위한 더미 클립(컬러 + 프롬프트 문구)."""
    name = "mock"

    def generate_clip(self, prompt, out_path, *, seconds, aspect_ratio, resolution, image_path=None):
        w, h = SIZES.get(aspect_ratio, (720, 1280))
        hue = abs(hash(prompt)) % 360
        subprocess.run([
            "ffmpeg", "-y", "-loglevel", "error",
            "-f", "lavfi", "-i", f"color=c=0x203040:s={w}x{h}:d={seconds}:r=24",
            "-vf", f"hue=h={hue}",
            "-pix_fmt", "yuv420p", out_path], check=True)
        return out_path
