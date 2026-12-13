class VideoProvider:
    """영상 생성 엔진 교체용 인터페이스. 새 엔진은 이것만 구현하면 됩니다."""
    name = "base"

    def generate_clip(self, prompt: str, out_path: str, *, seconds: int,
                      aspect_ratio: str, resolution: str,
                      image_path: str | None = None) -> str:
        """prompt(+선택 첫 프레임 이미지)로 클립을 만들어 out_path에 저장."""
        raise NotImplementedError
