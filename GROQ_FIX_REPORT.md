# Groq integration defect report

Date: 2026-08-26

## Root cause

The HTTP 404 was caused by a stale model default in the Android runtime path. `MainActivity` constructed `GroqConfig(apiKey = key)` without passing the configured model, so the provider used its default `llama-3.3-70b-versatile`. Groq deprecated that model for free/developer usage on 2026-08-16. The supported `openai/gpt-oss-20b` value present in `.env.example` was not wired into the app at all.

This was not an authentication, path, method, header, content-type, or JSON-shape defect.

## Verified contract

| Item | MYRA | Groq current specification | Result |
|---|---|---|---|
| Base URL and path | `https://api.groq.com/openai/v1/chat/completions` | Same | PASS |
| Method | `POST` | `POST` | PASS |
| Authorization | `Authorization: Bearer <runtime key>` | Same | PASS |
| Content type | `application/json` | Same | PASS |
| Model | Now `openai/gpt-oss-20b` by default and build-configurable | Supported production model | PASS |
| Body | `model`, `messages`, `temperature` | `messages` and `model` required; temperature supported | PASS |
| Response extraction | `choices[0].message.content` equivalent field extraction | Same response shape | PASS |

## Fix

- Wired `GROQ_API_URL` and `GROQ_MODEL` from environment/Gradle properties into `BuildConfig`.
- Changed the provider default to `openai/gpt-oss-20b`.
- Passed the configured endpoint/model from `MainActivity` to `GroqConfig`.
- Replaced the template credential with a non-secret placeholder.
- Removed API-key injection from `BuildConfig`; the key is now entered at runtime and is not packaged in the APK.
- Removed API-key persistence from app preferences; the key is held only for the active request.
- Added bounded conversation history persistence plus charging/storage starter tools using app-private state and official Android APIs.
- Added a regression test for the current default endpoint/model contract.

## Evidence

- Independent development-environment request to the canonical endpoint with `openai/gpt-oss-20b`: HTTP 200; response marker `MYRA_GROQ_SMOKE_OK`.
- `test` and `assembleDebug`: PASS.
- Release lint and assemble: PASS; release output is unsigned because no production signing credentials are configured.
- Corrected debug APK installed on device `SKT89LVCPZGMONEY` (`RMX3785IN`).
- MYRA launched, runtime key entered, real prompt submitted, and an actual Groq response displayed in the UI.
- APK binary scan confirmed the runtime key is not present.
- Final clean build output was produced under the isolated Gradle directory; debug installation succeeded again, and the foreground activity was confirmed as `com.myra.app/.MainActivity` with no fatal exception or 401/404 log.
- Release packaging completed, but `app-release-unsigned.apk` intentionally does not verify because this workspace has no production keystore/signing credentials.
- Added and passed a local wire-contract regression test covering POST, bearer authorization, JSON content type, model, messages, temperature, and response extraction.
- Added bounded app-private notification summaries from the Android notification listener, with count clamping and UI review; the updated APK installed and launched cleanly on the authorized device.
- Added a bounded tool-result verification/final-response pass to the orchestrator and operation-bound confirmation continuation; domain regression coverage passes and the current debug APK launches cleanly on-device.
- Added reversible flashlight state and a distinct system-alarm handoff; current-source debug/release assembly and release lint pass, and the latest debug APK is installed with `com.myra.app/.MainActivity` foregrounded on the device.
- Added state-driven companion tinting for idle, listening, thinking, speaking, and error states; visual QA from the authorized device confirms the rendered surface and primary controls are legible.
- Added bounded mission event persistence for start, pause, cancel, and scheduled completion; the current build passes tests/lint, installs successfully, and launches foreground on the authorized device.
- Added deterministic local-server coverage for HTTP 401 mapping/no retry and malformed successful responses; the expanded domain suite passes.
- Enforced `ToolDefinition.requiredPermissions` at the orchestrator boundary and added regression coverage proving a missing Android permission prevents handler execution; current debug/release build and device launch pass.
- Wired the bounded persisted conversation history into the assistant request context; current debug/release build, release lint, and domain tests pass. The device was disconnected during this iteration, so installation of this newest artifact remains pending reconnection.
- Wired the Android runtime permission checker into the orchestrator and added a permission-gated `location_summary` handler; the full regression build, release lint, installation, and foreground launch now pass on `SKT89LVCPZGMONEY`.
- Hardened pending-action confirmation to fail closed: a mismatched operation ID returns `USER_CANCELLED` without re-querying Groq or executing a tool; regression coverage verifies the provider is not called again.
- Physical-device voice smoke test showed the real `LISTENING...` state, `CANCEL` control, microphone privacy indicator, and offline recognizer start without a crash. Full dictated speech-to-response still requires a reproducible spoken-input test.
- Final smoke artifact: debug APK installed successfully and `com.myra.app/.MainActivity` was foregrounded on `SKT89LVCPZGMONEY`; release APK SHA-256 is `23F6BD3D67AB4DF73D9A5294FDAA9BB55472A1A977642570E368615836452EFF`.
- Release signature verification remains intentionally negative because the generated release artifact is unsigned; no production keystore was present in the workspace.
- Added a dedicated Open-Meteo current-conditions slice using the documented `/v1/forecast` GET API; it labels model freshness and limitations. Build and install/startup pass; real-coordinate device fetch was not executed because sending device location to a public endpoint requires explicit sensitive-data authorization.

## Current backend contract evidence (2026-09-04)

The official Groq API reference was rechecked: MYRA uses `POST
https://api.groq.com/openai/v1/chat/completions`, `Authorization: Bearer`,
`Content-Type: application/json`, and a body containing `model` plus a
non-empty `messages` array. `openai/gpt-oss-20b` is currently listed as a
supported production model. The backend now also sends `Accept:
application/json` and `User-Agent: MYRA-backend/0.1`.

An independent local backend run validated health, registration, login,
authenticated chat through Groq, and logout/session invalidation. The chat
returned HTTP 200 with `provider: groq` and a non-empty response. The
provider-failure path was retained as a sanitized client error while logging
only upstream status/type server-side, never response bodies or credentials.
