#!/usr/bin/env python3
"""일일 업무 관리 + 직원 회신 추적 로컬 웹앱 서버.

의존성 없이 파이썬 표준 라이브러리만 사용합니다.
실행: python3 server.py  →  http://localhost:8765
데이터는 같은 폴더의 data.json 에 저장됩니다.
"""
import json
import os
import tempfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DATA_FILE = os.path.join(BASE_DIR, "data.json")
INDEX_FILE = os.path.join(BASE_DIR, "index.html")
PORT = 8765

DEFAULT_DATA = {"tasks": [], "replies": []}


def load_data():
    if not os.path.exists(DATA_FILE):
        return DEFAULT_DATA
    try:
        with open(DATA_FILE, encoding="utf-8") as f:
            return json.load(f)
    except (json.JSONDecodeError, OSError):
        return DEFAULT_DATA


def save_data(data):
    # 임시 파일에 쓴 뒤 교체하여 저장 중 프로세스가 죽어도 파일이 깨지지 않게 함
    fd, tmp_path = tempfile.mkstemp(dir=BASE_DIR, suffix=".tmp")
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False, indent=2)
        os.replace(tmp_path, DATA_FILE)
    finally:
        if os.path.exists(tmp_path):
            os.unlink(tmp_path)


class Handler(BaseHTTPRequestHandler):
    def _send(self, status, body, content_type):
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path in ("/", "/index.html"):
            with open(INDEX_FILE, "rb") as f:
                self._send(200, f.read(), "text/html; charset=utf-8")
        elif self.path == "/api/data":
            body = json.dumps(load_data(), ensure_ascii=False).encode("utf-8")
            self._send(200, body, "application/json; charset=utf-8")
        else:
            self._send(404, b"Not Found", "text/plain")

    def do_POST(self):
        if self.path == "/api/data":
            length = int(self.headers.get("Content-Length", 0))
            try:
                data = json.loads(self.rfile.read(length).decode("utf-8"))
                assert isinstance(data.get("tasks"), list)
                assert isinstance(data.get("replies"), list)
            except (json.JSONDecodeError, AssertionError, UnicodeDecodeError):
                self._send(400, b'{"ok": false}', "application/json")
                return
            save_data(data)
            self._send(200, b'{"ok": true}', "application/json")
        else:
            self._send(404, b"Not Found", "text/plain")

    def log_message(self, fmt, *args):
        pass  # 콘솔 로그 소음 제거


if __name__ == "__main__":
    server = ThreadingHTTPServer(("127.0.0.1", PORT), Handler)
    print(f"업무 관리 앱 실행 중: http://localhost:{PORT}  (종료: Ctrl+C)")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n종료합니다.")
