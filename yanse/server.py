#!/usr/bin/env python3
"""
本地测试服务器 — 模拟 PHP 环境。
无需安装 PHP，直接运行此文件即可测试 yanse 文件夹所有功能。

用法:
  cd yanse
  python3 server.py

然后访问:
  http://127.0.0.1:8080/          → 颜色 JSON (App 拉取)
  http://127.0.0.1:8080/admin.html → 可视化编辑器
"""
import json
import os
import mimetypes
from http.server import HTTPServer, BaseHTTPRequestHandler

DATA_FILE = os.path.join(os.path.dirname(__file__), "data.json")


class Handler(BaseHTTPRequestHandler):

    def do_GET(self):
        path = self.path.rstrip("/") or "/index.php"

        # /index.php → 返回 data.json
        if path == "/index.php":
            return self._serve_json()

        # 静态文件
        file_path = os.path.join(os.path.dirname(__file__), path.lstrip("/"))
        if os.path.isfile(file_path):
            return self._serve_static(file_path)

        # 404
        self.send_response(404)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps({"error": "Not Found"}).encode())

    def do_POST(self):
        if self.path == "/save.php":
            return self._handle_save()

        self.send_response(404)
        self.end_headers()

    def _serve_json(self):
        if not os.path.exists(DATA_FILE):
            self.send_response(500)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(json.dumps({"error": "data.json not found"}).encode())
            return

        with open(DATA_FILE, "r", encoding="utf-8") as f:
            content = f.read()

        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(content.encode())

    def _serve_static(self, file_path):
        content_type, _ = mimetypes.guess_type(file_path)
        if content_type is None:
            content_type = "application/octet-stream"

        with open(file_path, "rb") as f:
            data = f.read()

        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(data)

    def _handle_save(self):
        content_length = int(self.headers.get("Content-Length", 0))
        raw = self.rfile.read(content_length)

        # 解析并校验 JSON
        try:
            data = json.loads(raw)
            assert "version" in data and "light" in data and "dark" in data
        except (json.JSONDecodeError, AssertionError):
            self.send_response(400)
            self.send_header("Content-Type", "application/json")
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()
            self.wfile.write(json.dumps({"success": False, "error": "无效的 JSON"}).encode())
            return

        # 写入 data.json
        formatted = json.dumps(data, indent=2, ensure_ascii=False) + "\n"
        with open(DATA_FILE, "w", encoding="utf-8") as f:
            f.write(formatted)

        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(json.dumps({"success": True, "version": data["version"]}).encode())

    def log_message(self, format, *args):
        print(f"[{self.address_string()}] {args[0]} {args[1]} {args[2]}")


if __name__ == "__main__":
    port = 8080
    print(f"🚀 颜色管理服务器已启动")
    print(f"   📱 App 拉取: http://127.0.0.1:{port}/")
    print(f"   🎨 管理页面: http://127.0.0.1:{port}/admin.html")
    print(f"   ⏹  按 Ctrl+C 停止")
    print()
    HTTPServer(("0.0.0.0", port), Handler).serve_forever()
