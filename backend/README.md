# MYRA backend

This service is the credential boundary for production MYRA. Android should
call `/v1/auth/register`, `/v1/auth/login`, and authenticated `/v1/chat`; only
this service calls Groq. Deploy behind HTTPS and supply `MYRA_SESSION_SECRET`
and `GROQ_API_KEY` through the hosting provider's secret manager. Never put
either value in Android, Git, or client-visible logs.

Local health check: `GET /health`. The service uses SQLite with persistent
storage for a single Render instance. The Render blueprint provisions a
persistent disk and sets `MYRA_DB` there; do not scale this service horizontally
without moving user/session tables to managed PostgreSQL. Passwords are
PBKDF2-HMAC-SHA256 hashes with per-user salts, and opaque session tokens are
stored only as HMAC digests with expiry/revocation state.
