import argparse
from pathlib import Path
from .config import ROOT, load_json, save_json, load_style
from .story import generate_shotlist
from .render import render_clips, build_prompt
from .assemble import assemble


def main():
    ap = argparse.ArgumentParser(prog="bldrama", description="BL 숏드라마 생성 파이프라인")
    sub = ap.add_subparsers(dest="cmd", required=True)

    p = sub.add_parser("plan", help="로그라인 -> shotlist.json")
    p.add_argument("project"); p.add_argument("--logline", required=True)
    p.add_argument("--seconds", type=int, default=180); p.add_argument("--clip", type=int, default=5)

    p = sub.add_parser("render", help="shotlist -> 컷별 클립")
    p.add_argument("project"); p.add_argument("--style", required=True)
    p.add_argument("--provider", default="mock"); p.add_argument("--only", type=int, nargs="*")
    p.add_argument("--force", action="store_true")

    p = sub.add_parser("assemble", help="클립 -> final.mp4")
    p.add_argument("project"); p.add_argument("--style", required=True); p.add_argument("--bgm")

    p = sub.add_parser("prompts", help="컷별 최종 프롬프트 미리보기(과금 없음)")
    p.add_argument("project"); p.add_argument("--style", required=True)

    a = ap.parse_args()
    proj = ROOT / "projects" / a.project
    sl_path = proj / "shotlist.json"
    if a.cmd == "plan":
        save_json(sl_path, generate_shotlist(a.logline, a.seconds, a.clip)); print(f"saved {sl_path}")
        return
    sl, style = load_json(sl_path), load_style(a.style)
    if a.cmd == "prompts":
        for s in sl["shots"]:
            print(f"[{s['id']:03d}] {build_prompt(s, sl, style)}\n")
    elif a.cmd == "render":
        render_clips(proj, sl, style, a.provider, set(a.only) if a.only else None, a.force)
    elif a.cmd == "assemble":
        print(assemble(proj, sl, style, a.bgm))


if __name__ == "__main__":
    main()
