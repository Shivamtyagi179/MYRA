"""Standard-library verification for MYRA backend request guards."""
import importlib.util
import json
import os
import tempfile
import threading
import unittest
from http.client import HTTPConnection
from http.server import ThreadingHTTPServer
from pathlib import Path


def load_server():
    spec = importlib.util.spec_from_file_location("myra_server", Path(__file__).with_name("server.py"))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class BackendSecurityTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.server_module = load_server()
        self.server_module.DB = os.path.join(self.temp.name, "test.sqlite3")
        self.server_module.SESSION_SECRET = "test-session-secret"
        self.server_module.GROQ_API_KEY = None
        self.server_module.rate_limiter = self.server_module.FixedWindowRateLimiter()
        self.httpd = ThreadingHTTPServer(("127.0.0.1", 0), self.server_module.Handler)
        self.thread = threading.Thread(target=self.httpd.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self):
        self.httpd.shutdown()
        self.thread.join()
        self.httpd.server_close()
        self.temp.cleanup()

    def request(self, method, path, payload=None, token=None):
        connection = HTTPConnection("127.0.0.1", self.httpd.server_address[1])
        headers = {"Content-Type": "application/json"}
        if token: headers["Authorization"] = f"Bearer {token}"
        body = json.dumps(payload).encode() if payload is not None else None
        connection.request(method, path, body=body, headers=headers)
        response = connection.getresponse()
        result = response.status, dict(response.getheaders()), response.read()
        connection.close()
        return result

    def register(self):
        status, _, body = self.request("POST", "/v1/auth/register", {"email": "user@example.com", "password": "CorrectHorse1"})
        self.assertEqual(200, status)
        return json.loads(body)["token"]

    def test_security_headers_and_input_bounds(self):
        status, headers, _ = self.request("GET", "/health")
        self.assertEqual(200, status)
        self.assertEqual("DENY", headers["X-Frame-Options"])
        self.assertEqual("nosniff", headers["X-Content-Type-Options"])
        status, _, body = self.request("POST", "/v1/auth/register", {"email": "a@b.com", "password": "x" * 257})
        self.assertEqual(400, status)
        self.assertEqual("invalid_credentials", json.loads(body)["error"])

    def test_chat_rejects_unbounded_or_invalid_messages_before_provider(self):
        token = self.register()
        status, _, body = self.request("POST", "/v1/chat", {"messages": [{"role": "user", "content": "x" * 8001}]}, token)
        self.assertEqual(400, status)
        self.assertEqual("invalid_messages", json.loads(body)["error"])
        status, _, body = self.request("POST", "/v1/chat", {"messages": [{"role": "attacker", "content": "hello"}]}, token)
        self.assertEqual(400, status)
        self.assertEqual("invalid_messages", json.loads(body)["error"])

    def test_auth_is_rate_limited(self):
        for _ in range(10):
            self.request("POST", "/v1/auth/login", {"email": "nobody@example.com", "password": "CorrectHorse1"})
        status, _, body = self.request("POST", "/v1/auth/login", {"email": "nobody@example.com", "password": "CorrectHorse1"})
        self.assertEqual(429, status)
        self.assertEqual("rate_limited", json.loads(body)["error"])


if __name__ == "__main__":
    unittest.main()
