# MYRA production-readiness audit — 2026-09-11

## Decision

**Not production ready.** This repository contains a working Android assistant foundation and a hardened reference backend, but it does not yet contain the end-to-end modules, instrumented tests, deployment credentials, or device validation required for a production release.

## Architecture observed

- Android: a Kotlin Activity UI, Android Keystore AES-GCM session storage, platform speech recognition/TTS, direct Android intent helpers, and an Open-Meteo current-conditions client.
- Domain: `AIOrchestrator` routes model plans through `JsonPlanParser`, `ToolRegistry`, permission checks, and a risk policy before a registered handler may run.
- Backend: Python standard-library HTTP service with opaque HMAC-hashed sessions and server-only Groq credentials.

## Verified in this audit

- Python backend security tests: pass (`python -m unittest backend.test_server -v`). They cover response security headers, invalid/bounded auth input, message bounds/schema validation, and authentication throttling.
- Backend hardening added in this audit: request-size limits, message schema/aggregate limits, response security headers, process-local fixed-window authentication/chat rate limits, and deterministic SQLite connection closure.
- Secret scan: no committed credential value found. Matches are configuration templates, environment-variable reads, and the Android debug keystore's documented default password.

## Material gaps

- No Android unit/UI/instrumentation test suite exists. Domain tests exist, but do not validate the Activity's direct device actions or navigation.
- Device actions are not uniformly tool-registered. Several helpers can be invoked directly from UI, so the intended central policy boundary is incomplete.
- There is no compliant, on-device wake-word engine or foreground microphone/assistant-role architecture. `SpeechRecognizer` is push-to-talk only.
- Phone Manager, MYRA Defense, Alert Center, Trust Center, device health history, and satellite alert pipeline are not implemented as dedicated modules/dashboards.
- Satellite data is Open-Meteo weather data, not satellite imagery or a satellite-derived data product.
- Scheduled work is currently a one-off AlarmManager mission, not user-configurable compliant periodic diagnostics. Android does not guarantee a five-minute background cadence.
- The Python rate limiter is process-local and suitable only for this one-instance reference service; horizontally scaled production needs a shared limiter and managed database.
- A real HTTPS deployment, production signing key, consented physical device validation, performance/battery measurements, and release/upgrade test evidence are absent.

## Client-only blockers

- Production signing credentials and the release distribution account.
- A deployed HTTPS backend domain and production secret provisioning.
- Explicit user consent for Android runtime permissions, notification access, assistant role, and battery-optimization exceptions where applicable.
- Physical-device validation for speech recognition, TTS, background behavior, and battery impact.

## Implementation order

1. Move every action to a typed command/tool module with a single permission and confirmation gateway; add Android tests for those modules.
2. Implement a compliant foreground voice session and a user-consented assistant-role flow; document that continuous wake word is unavailable unless an audited on-device engine is integrated.
3. Add Phone Manager, Defense, Alert Center, and Trust Center with explicit capability limits and persisted event/history models.
4. Add WorkManager-based deferred diagnostics and notification preferences; never promise exact five-minute execution.
5. Deploy the backend behind HTTPS with a managed database/shared rate limiter, then conduct instrumented, device, performance, battery, and release validation.

## Continuation update — 2026-09-11

- The generated-build root now defaults outside OneDrive. This fixes Gradle snapshot failures caused by cloud placeholder files; a Gradle property can still override the location for CI.
- Tool contracts now include stable IDs, input/output metadata, risk, required permissions, and an explicit confirmation flag. Policy denies execution until confirmation where that flag is set, even for a low-risk tool.
- `AndroidActionExecutor` is the centralized allowlisted Intent gateway for camera, maps, browser, installed social apps, dialer/message drafts, contacts, and Android settings. It validates the action, checks that a compatible activity exists, and returns a typed result. Calls and messages only open the system UI for user review; MYRA does not directly send or place them.
- The central Tools screen routes Maps, Camera, and WhatsApp through that gateway. The AI tool registry exposes the same gateway, rather than adding arbitrary Android operations.
- The domain layer now has a deduplicating Alert Engine, constrained Phone Health evaluator, best-effort Defense configuration evaluator, and weather/environment threshold evaluator. These are pure policy components; platform data collection, persistent history, notifications, and dashboards are still required adapters.
- New domain tests passed: classifier/metadata policy (4) and intelligence rules (4). Existing backend security tests and Python compilation also pass.

## Voice platform limitation

The present `SpeechRecognizer` path is user-initiated, push-to-talk voice input. It is not an always-on wake word implementation. Android reserves the always-running global-interactor model for the user-selected `VoiceInteractionService`; microphone foreground services also have background-start and while-in-use permission constraints. MYRA must not advertise always-on “Hey MYRA” until a lightweight on-device detector is integrated with that user-consented assistant architecture and verified on supported physical devices.

## Product integration update — 2026-09-11

- Phone Manager, MYRA Defense, MYRA Alert Center, and MYRA Trust Center are now dedicated Android dashboards reachable from Tools/navigation.
- Phone scans measure shared data-volume capacity, battery state, and Android memory availability, then use the domain health rules and persist a bounded local alert history. They do not inspect other apps' private caches or delete data.
- Defense scans inspect only accessible configuration signals: enabled accessibility service count, patch-age where parseable, and the legacy global unknown-sources setting only on Android versions where it is legitimately readable. Output is explicitly diagnostic, not malware detection.
- Environment refresh now evaluates the actual Open-Meteo temperature/wind result into the same alert center and presents it as weather/environment intelligence, not satellite imagery.
- Scheduled diagnostics are user-configurable from Off through daily using inexact platform alarms, beginning at 15 minutes. Android may defer alarms under Doze/battery policy; no cadence guarantee is made. Background scans are intentionally lightweight and have no microphone, location, or file-inspection behavior.
- Browser, timer, and dialer AI tools were migrated to the central Android action executor. The remaining legacy direct UI helpers require migration or removal before the all-actions policy gate can be considered complete.

## Device-validation blocker — 2026-09-11

**BLOCKER:** no physical-device transport is available from this build host. `adb` is not installed or on `PATH`; `ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset; no Android device surface is exposed to the desktop automation provider.

**Why client action is required:** Android USB debugging authorization and the physical device connection are controlled outside the repository. Engineering cannot install or launch an APK on an unavailable/unauthorized device.

**Exact action required:** connect the authorized Android device by USB, enable USB debugging, approve the computer's debugging key on-device, and install Android SDK Platform Tools (or expose an already-running authorized `adb` server) to this host. The full non-claimed validation procedure is in `DEVICE_VALIDATION.md`.
