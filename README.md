# MYRA

**MYRA** is a secure, permission-aware Android AI assistant. It combines natural-language interaction with explicitly controlled device capabilities, so an AI response never receives unrestricted access to a user's phone.

The project separates the Android client, backend credential boundary, AI orchestration layer, and device-tool policy layer. This design keeps provider credentials out of the mobile application and makes every device action subject to allowlisting, runtime permissions, and—where required—user confirmation.

> **Project status:** Engineering prototype. MYRA is not a production-hardened service or a substitute for independent security testing.

## Highlights

- Secure backend-mediated LLM access through Groq
- Registration, sign-in, logout, session revocation, and encrypted session persistence
- Android Keystore-backed AES-GCM protection for local session data
- Policy-controlled, allowlisted Android tools with permission enforcement
- Text conversation, voice-input foundation, text-to-speech, and optional local wake-word foundation
- Location-aware current-weather intelligence using Open-Meteo
- Native reminders, privacy-minimal notification review, and bounded local history
- State-aware companion interface for idle, listening, thinking, speaking, and error states

## Architecture

```text
User
  │
  ▼
Android client ── authenticated request ──► MYRA backend ──► Groq LLM
  │                                              │
  │                                              └── credential boundary
  ▼
Policy + permission checks ──► allowlisted Android tools ──► verified result
```

The Android client never contains the Groq API key. A model-proposed tool call must pass the registered-tool allowlist, risk policy, Android permission check, and any required user confirmation before it can be executed.

## Features and Scope

| Capability | Current scope |
| --- | --- |
| Text assistant | Authenticated backend-mediated request path |
| Session security | Android Keystore-backed AES-GCM persistence |
| Voice | Permission-aware speech-recognition and TTS foundations |
| Wake word | Optional, user-enabled local foundation with foreground disclosure |
| Device tools | Allowlisted utilities such as battery, storage, browser, maps, camera launch, timer, alarm handoff, and reversible torch |
| Environment intelligence | Permission-gated location plus Open-Meteo current conditions |
| Reminders and notifications | AlarmManager reminders and privacy-minimal notification review |
| Companion UI | Procedural state-aware companion surface |

Some features depend on device services, permissions, or explicit user configuration. See [FEATURE_MATRIX.md](FEATURE_MATRIX.md) for the implementation status and boundaries of each capability.

## Repository Layout

```text
MYRA/
├── app/                 # Android application, UI, Android integrations
├── backend/             # Python backend and deployment blueprint
├── domain/              # Orchestration, policy, tools, and unit tests
├── gradle/              # Gradle wrapper configuration
├── .env.example         # Safe local-environment template
├── FEATURE_MATRIX.md    # Feature status and validation evidence
└── MYRA_IEEE_Updated.tex# IEEE conference-paper source
```

## Prerequisites

- Android Studio with Android SDK Platform 35
- JDK compatible with Android Gradle Plugin 8.7.3
- Python 3.12+ for the backend
- A Groq API key configured only on the backend or deployment platform

## Run the Android App

1. Open the repository in Android Studio.
2. Ensure the Android SDK is configured in your local `local.properties` file.
3. Set the backend base URL in the app's local configuration appropriate for your development environment.
4. Build and run on an Android device or emulator:

   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```

5. Install the resulting debug APK through Android Studio or ADB.

## Run the Backend Locally

Create a local, untracked `backend/.env` file from the template. Use a real long random session secret and your server-side Groq key; never put those values in Git.

```env
MYRA_HOST=127.0.0.1
MYRA_PORT=8080
MYRA_DB=myra.sqlite3
MYRA_SESSION_SECRET=replace-with-a-long-random-secret
GROQ_API_KEY=your-server-side-key
GROQ_API_URL=https://api.groq.com/openai/v1/chat/completions
GROQ_MODEL=openai/gpt-oss-20b
```

Then start the service:

```powershell
cd backend
python server.py
```

Verify it locally:

```text
GET http://127.0.0.1:8080/health
```

The included [Render blueprint](backend/render.yaml) deploys the backend as a single Docker service with persistent SQLite storage. For a horizontally scaled or production deployment, replace SQLite with managed PostgreSQL and add operational controls such as monitoring, rate limiting, secret rotation, and independent security review.

## Security

- Never commit `.env`, API keys, session secrets, databases, APKs, logs, or local build output.
- Commit only `.env.example` files with placeholders.
- Keep `GROQ_API_KEY` exclusively on the backend or in the hosting provider's secret manager.
- Use HTTPS for deployed backend traffic.
- Treat microphone, location, camera, notification, and wake-word access as user-controlled permissions.

The repository's `.gitignore` is configured to exclude local credentials, databases, build artifacts, caches, logs, screenshots, and large local asset workspaces.

## Testing

Run the domain-layer test suite:

```powershell
.\gradlew.bat :domain:test
```

Validation evidence and feature boundaries are documented in [DEVICE_VALIDATION.md](DEVICE_VALIDATION.md), [BUILD_STATUS.md](BUILD_STATUS.md), and [FEATURE_MATRIX.md](FEATURE_MATRIX.md).

## Documentation

- [Feature matrix](FEATURE_MATRIX.md)
- [Production readiness audit](PRODUCTION_READINESS_AUDIT.md)
- [Voice/wake-word validation](VOICE_WAKE_VALIDATION_2026-10-05.md)
- [IEEE paper source](MYRA_IEEE_Updated.tex)

## Contributors

- Shivam Tyagi
- Vardan Sharma
- Vidhi
- Ritvi

## License

No license has been declared yet. Add a license file before distributing, reusing, or accepting external contributions.

