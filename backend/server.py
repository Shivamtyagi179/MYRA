"""Minimal MYRA backend reference service.

Run with GROQ_API_KEY and MYRA_SESSION_SECRET supplied by the deployment
environment. Secrets are never accepted from or returned to Android clients.
"""
import hashlib, hmac, json, os, secrets, sqlite3, sys, threading, time
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.request import Request, urlopen

DB = os.environ.get("MYRA_DB", "myra.sqlite3")
SESSION_SECRET = os.environ.get("MYRA_SESSION_SECRET")
GROQ_API_KEY = os.environ.get("GROQ_API_KEY")
GROQ_URL = os.environ.get("GROQ_API_URL", "https://api.groq.com/openai/v1/chat/completions")
GROQ_MODEL = os.environ.get("GROQ_MODEL", "openai/gpt-oss-20b")
TOKEN_TTL_SECONDS = 86400 * 7
MAX_BODY_BYTES = 65_536
MAX_MESSAGES = 40
MAX_MESSAGE_CHARS = 8_000
MAX_CONVERSATION_CHARS = 32_000


class FixedWindowRateLimiter:
    """Small, process-local abuse guard for this single-instance reference service.

    This deliberately is not presented as a distributed production rate limiter:
    deployments that scale horizontally must replace it with a shared store.
    """
    def __init__(self, clock=time.time):
        self.clock = clock
        self._entries = {}
        self._lock = threading.Lock()

    def allow(self, key, limit, window_seconds=60):
        now = self.clock()
        with self._lock:
            started, count = self._entries.get(key, (now, 0))
            if now - started >= window_seconds:
                started, count = now, 0
            if count >= limit:
                self._entries[key] = (started, count)
                return False
            self._entries[key] = (started, count + 1)
            return True


rate_limiter = FixedWindowRateLimiter()

@contextmanager
def db():
    parent = os.path.dirname(os.path.abspath(DB))
    os.makedirs(parent, exist_ok=True)
    conn = sqlite3.connect(DB, timeout=10)
    try:
        conn.execute("PRAGMA foreign_keys=ON")
        conn.execute("PRAGMA journal_mode=WAL")
        conn.execute("CREATE TABLE IF NOT EXISTS users (id INTEGER PRIMARY KEY, email TEXT UNIQUE NOT NULL, display_name TEXT NOT NULL DEFAULT '', salt BLOB NOT NULL, digest BLOB NOT NULL, created_at INTEGER NOT NULL)")
        columns = {row[1] for row in conn.execute("PRAGMA table_info(users)").fetchall()}
        if "display_name" not in columns: conn.execute("ALTER TABLE users ADD COLUMN display_name TEXT NOT NULL DEFAULT ''")
        conn.execute("CREATE TABLE IF NOT EXISTS sessions (token_hash BLOB PRIMARY KEY, user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE, expires_at INTEGER NOT NULL, revoked_at INTEGER)")
        conn.execute("CREATE INDEX IF NOT EXISTS sessions_user_idx ON sessions(user_id)")
        yield conn
        conn.commit()
    finally:
        conn.close()

def password_digest(password, salt):
    return hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 210000)

def token_hash(token):
    return hmac.new(SESSION_SECRET.encode(), token.encode(), hashlib.sha256).digest()

def token_for(user_id):
    token = secrets.token_urlsafe(48)
    with db() as conn:
        conn.execute("INSERT INTO sessions(token_hash,user_id,expires_at) VALUES (?,?,?)", (token_hash(token), user_id, int(time.time()) + TOKEN_TTL_SECONDS))
    return token

def verify_token(value):
    if not value: return None
    with db() as conn:
        row = conn.execute("SELECT users.email FROM sessions JOIN users ON users.id=sessions.user_id WHERE sessions.token_hash=? AND sessions.revoked_at IS NULL AND sessions.expires_at>?", (token_hash(value), int(time.time()))).fetchone()
    return row[0] if row else None

class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, payload):
        if status == 204:
            self.send_response(status)
            self.send_header("Cache-Control", "no-store")
            self.send_header("Content-Length", "0")
            self.end_headers()
            return
        body = json.dumps(payload).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Pragma", "no-cache")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("X-Frame-Options", "DENY")
        self.send_header("Referrer-Policy", "no-referrer")
        self.send_header("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'; base-uri 'none'")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def read_json(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            raise ValueError("invalid_content_length")
        if length < 1: raise ValueError("request_body_required")
        if length > MAX_BODY_BYTES: raise ValueError("request_too_large")
        return json.loads(self.rfile.read(length))

    def client_key(self):
        # Do not trust forwarded headers unless a deployment-specific trusted
        # proxy configuration has been added.
        return self.client_address[0]

    def rate_limit(self, scope, subject, limit):
        if not rate_limiter.allow(f"{scope}:{subject}", limit):
            self.send_json(429, {"error": "rate_limited"})
            return True
        return False

    def do_GET(self):
        if self.path == "/health": self.send_json(200, {"status": "ok", "groqConfigured": bool(GROQ_API_KEY)}); return
        if self.path == "/v1/auth/session":
            auth = self.headers.get("Authorization", "")
            email = verify_token(auth[7:]) if auth.startswith("Bearer ") else None
            self.send_json(200 if email else 401, {"email": email} if email else {"error": "invalid_session"}); return
        self.send_json(404, {"error": "not_found"})

    def do_POST(self):
        try: data = self.read_json()
        except (ValueError, json.JSONDecodeError): self.send_json(400, {"error": "invalid_json"}); return
        if self.path in ("/v1/auth/register", "/v1/auth/login"):
            email, password = str(data.get("email", "")).strip().lower(), str(data.get("password", ""))
            display_name = str(data.get("name", "")).strip()[:80]
            if self.rate_limit("auth", self.client_key(), 10): return
            if "@" not in email or len(email) > 254 or len(password) < 10 or len(password) > 256:
                self.send_json(400, {"error": "invalid_credentials"}); return
            with db() as conn:
                row = conn.execute("SELECT id,salt,digest FROM users WHERE email=?", (email,)).fetchone()
                if self.path.endswith("register"):
                    if row: self.send_json(409, {"error": "account_exists"}); return
                    salt = secrets.token_bytes(16); cursor = conn.execute("INSERT INTO users(email,display_name,salt,digest,created_at) VALUES (?,?,?,?,?)", (email, display_name, salt, password_digest(password, salt), int(time.time()))); user_id = cursor.lastrowid
                elif not row or not hmac.compare_digest(row[2], password_digest(password, row[1])):
                    self.send_json(401, {"error": "invalid_credentials"}); return
                else: user_id = row[0]
            self.send_json(200, {"token": token_for(user_id), "email": email}); return
        if self.path == "/v1/chat":
            auth = self.headers.get("Authorization", "")
            email = verify_token(auth[7:]) if auth.startswith("Bearer ") else None
            if not email: self.send_json(401, {"error": "invalid_session"}); return
            if self.rate_limit("chat", email, 30): return
            messages = data.get("messages")
            if not isinstance(messages, list) or not messages or len(messages) > MAX_MESSAGES:
                self.send_json(400, {"error": "messages_required"}); return
            if any(not isinstance(message, dict) or message.get("role") not in {"system", "user", "assistant", "tool"} or not isinstance(message.get("content"), str) or len(message["content"]) > MAX_MESSAGE_CHARS for message in messages):
                self.send_json(400, {"error": "invalid_messages"}); return
            if sum(len(message["content"]) for message in messages) > MAX_CONVERSATION_CHARS:
                self.send_json(400, {"error": "conversation_too_large"}); return
            if not GROQ_API_KEY: self.send_json(503, {"error": "provider_unconfigured"}); return
            request = Request(
                GROQ_URL,
                data=json.dumps({"model": GROQ_MODEL, "messages": messages, "temperature": 0.2}).encode(),
                headers={
                    "Authorization": f"Bearer {GROQ_API_KEY}",
                    "Content-Type": "application/json",
                    "Accept": "application/json",
                    "User-Agent": "MYRA-backend/0.1",
                },
                method="POST",
            )
            try:
                with urlopen(request, timeout=20) as response: result = json.load(response)
                content = result["choices"][0]["message"]["content"]
                self.send_json(200, {"message": content, "provider": "groq"})
            except Exception as error:
                # Keep provider details out of client responses, but retain a
                # non-secret diagnostic in deployment logs for operations.
                status = getattr(error, "code", "unknown")
                print(f"groq_provider_failure status={status} type={type(error).__name__}", file=sys.stderr, flush=True)
                self.send_json(502, {"error": "provider_failure"})
            return
        if self.path == "/v1/auth/logout":
            auth = self.headers.get("Authorization", "")
            if auth.startswith("Bearer ") and verify_token(auth[7:]):
                with db() as conn: conn.execute("UPDATE sessions SET revoked_at=? WHERE token_hash=?", (int(time.time()), token_hash(auth[7:])))
            self.send_json(204, {}); return
        self.send_json(404, {"error": "not_found"})

if __name__ == "__main__":
    if not SESSION_SECRET: raise SystemExit("MYRA_SESSION_SECRET is required")
    ThreadingHTTPServer((os.environ.get("MYRA_HOST", "127.0.0.1"), int(os.environ.get("MYRA_PORT", "8080"))), Handler).serve_forever()
