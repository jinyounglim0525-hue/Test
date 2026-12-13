"""클립 이어붙이기 + 자막(SRT 번인) + 선택 BGM -> final.mp4"""
import subprocess
from pathlib import Path


def _ts(t):
    h, m, s = int(t // 3600), int(t % 3600 // 60), t % 60
    return f"{h:02d}:{m:02d}:{s:06.3f}".replace(".", ",")


def write_srt(shotlist, path):
    t, lines, n = 0.0, [], 1
    for s in shotlist["shots"]:
        d = s.get("seconds", 5)
        if s.get("dialogue"):
            lines += [str(n), f"{_ts(t + 0.3)} --> {_ts(t + d - 0.2)}", s["dialogue"], ""]; n += 1
        t += d
    Path(path).write_text("\n".join(lines), encoding="utf-8")


def assemble(proj_dir, shotlist, style, bgm=None):
    proj = Path(proj_dir)
    clips = [proj / "clips" / f"{s['id']:03d}.mp4" for s in shotlist["shots"]]
    missing = [c.name for c in clips if not c.exists()]
    if missing:
        raise SystemExit(f"클립 누락: {missing[:5]}... 먼저 render 하세요.")
    lst = proj / "concat.txt"
    lst.write_text("".join(f"file '{c.resolve()}'\n" for c in clips))
    srt = proj / "subs.srt"; write_srt(shotlist, srt)
    sub = style.get("subtitle", {})
    vf = (f"subtitles={srt.name}:force_style='FontSize={sub.get('font_size', 44)},"
          f"MarginV={sub.get('margin_v', 120)},PrimaryColour={sub.get('color', '&H00FFFFFF')},"
          "Outline=2,Alignment=2'")
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "concat", "-safe", "0", "-i", str(lst)]
    if bgm:
        cmd += ["-stream_loop", "-1", "-i", bgm]
    if srt.stat().st_size > 0:
        cmd += ["-vf", vf]
    if bgm:
        cmd += ["-filter:a", f"volume={style.get('bgm_volume', 0.25)}", "-map", "0:v", "-map", "1:a", "-shortest"]
    cmd += ["-c:v", "libx264", "-pix_fmt", "yuv420p", "final.mp4"]
    subprocess.run(cmd, check=True, cwd=proj)
    return proj / "final.mp4"
