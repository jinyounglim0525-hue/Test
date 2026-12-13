"""샷리스트 + 스타일 -> 컷별 클립 생성(재개 가능, 컷 단위 재생성 지원)."""
from pathlib import Path
from .providers import get_provider


def build_prompt(shot, shotlist, style):
    chars = ", ".join(f"{n}: {shotlist['characters'][n]}"
                      for n in shot.get("characters", []) if n in shotlist.get("characters", {}))
    parts = [style.get("prompt_prefix", ""), shot["visual"], f"camera: {shot.get('camera', '')}",
             chars, style.get("prompt_suffix", "")]
    p = ". ".join(x for x in parts if x)
    if style.get("negative"):
        p += f" | avoid: {style['negative']}"
    return p


def render_clips(proj_dir, shotlist, style, provider_name, only=None, force=False):
    proj = Path(proj_dir); (proj / "clips").mkdir(parents=True, exist_ok=True)
    prov = get_provider(provider_name)
    for shot in shotlist["shots"]:
        if only and shot["id"] not in only:
            continue
        out = proj / "clips" / f"{shot['id']:03d}.mp4"
        if out.exists() and not force:
            print(f"skip {out.name}"); continue
        img = proj / "refs" / f"{shot['id']:03d}.png"   # 선택: 첫 프레임 이미지(i2v)
        print(f"gen  {out.name} via {prov.name}")
        prov.generate_clip(build_prompt(shot, shotlist, style), str(out),
                           seconds=shot.get("seconds", style.get("clip_seconds", 5)),
                           aspect_ratio=style.get("aspect_ratio", "9:16"),
                           resolution=style.get("resolution", "720p"),
                           image_path=str(img) if img.exists() else None)
