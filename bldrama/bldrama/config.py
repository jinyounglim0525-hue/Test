"""간단 YAML 서브셋 로더(의존성 없음) + 스타일 로딩."""
import json, os, re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def _scalar(v):
    v = v.strip()
    if v.startswith('"') and v.endswith('"'):
        return v[1:-1]
    if re.fullmatch(r"-?\d+", v):
        return int(v)
    if re.fullmatch(r"-?\d+\.\d+", v):
        return float(v)
    return v


def load_yaml(path):
    """key: value 와 1단계 중첩 매핑만 지원하는 최소 파서."""
    out, cur = {}, None
    for raw in Path(path).read_text(encoding="utf-8").splitlines():
        if not raw.strip() or raw.lstrip().startswith("#"):
            continue
        indent = len(raw) - len(raw.lstrip())
        k, _, v = raw.strip().partition(":")
        if indent == 0:
            if v.strip() == "":
                out[k] = cur = {}
            else:
                out[k] = _scalar(v); cur = None
        elif cur is not None:
            cur[k] = _scalar(v)
    return out


def load_style(name):
    p = ROOT / "styles" / f"{name}.yaml"
    if not p.exists():
        avail = ", ".join(x.stem for x in (ROOT / "styles").glob("*.yaml"))
        raise SystemExit(f"스타일 '{name}' 없음. 사용 가능: {avail}")
    return load_yaml(p)


def load_json(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def save_json(path, data):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


def env(name, default=None):
    return os.environ.get(name, default)
