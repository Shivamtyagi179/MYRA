# MYRA wake-word rebuild — implementation/build report

**Report date:** 2026-09-19  
**Scope:** source rebuild and locally executable validation only. This is not a functional-completion or production-readiness report. The acceptance tests requiring a provisioned model, selected Assistant role, and spoken Realme-device interaction remain blocked and are not represented as passes.

## Required acceptance-status table

| Requirement | Status | Evidence | Test Method | Result |
|---|---|---|---|---|
| Build | TESTED | Gradle build log; debug APK | `:app:assembleDebug` | Succeeded; artifact is reported below. |
| Account creation | BLOCKED | No fresh-device run | Not executable without authorized device/backend setup | No actual account was created in this validation cycle. |
| Login | BLOCKED | No fresh-device run | Not executable without authorized device/backend setup | No actual login was performed in this validation cycle. |
| Backend authentication | BLOCKED | Security tests verify rejection/rate limiting only | No authenticated physical-client flow executed | No fresh-client authenticated session was observed. |
| AI | BLOCKED | No production backend/Groq request observed from this APK | No physical-client flow executed | No real Android-to-backend-to-Groq response was observed. |
| Ambient Hey MYRA | BLOCKED | AccessKey and custom `hey_myra.ppn` are absent; no device | Physical spoken test not executable | No actual wake detection is claimed. |
| Wake popup | BLOCKED | Source wiring only | Physical wake-triggered UI test not executed | No popup caused by a real wake word was observed. |
| STT | BLOCKED | Source wiring only | Physical speech test not executed | No actual speech transcription was observed. |
| TTS | BLOCKED | Source wiring only | Physical audio test not executed | No actual spoken response was observed. |
| Android actions | BLOCKED | No physical action execution | Device test not executed | No camera, Maps, or app launch result was observed. |
| Phone Manager | BLOCKED | No device data capture | Device test not executed | No actual device data was verified. |
| Defense | BLOCKED | No device scan/status run | Device test not executed | No actual security result was verified. |
| Satellite | BLOCKED | No location/API flow run from physical client | Device/network test not executed | No actual weather result was verified. |
| Alerts | BLOCKED | No actual alert generation/persistence test | Device test not executed | No actual alert state was verified. |
| Trust Center | BLOCKED | Source wiring only | Device permission/role test not executed | No actual Assistant role or permission state was verified. |
| Cross-module regression | BLOCKED | No end-to-end device run | Required module matrix not executed | No functional regression pass is claimed. |
| Instrumentation | BLOCKED | No connected-device instrumentation run | `adb` unavailable in current environment | Existing smoke failure is not resolved by this report. |
| Physical device | BLOCKED | No `adb` executable/device connection | Required Realme spoken test not executable | Physical validation not executed. |
| Performance/battery | BLOCKED | No measured device telemetry | Required prolonged device test not executed | CPU, RAM, battery, latency, and false activations are unmeasured. |
| Release build | BLOCKED | Debug artifact only | Production signing/backend prerequisites absent | No signed production release was generated. |

## Wake-word architecture

**Requirement:** Genuine ambient “Hey MYRA” detection without pressing VOICE.  
**Status:** BLOCKED.  
**Evidence:** `WakeWordService` uses Porcupine's custom-keyword API and a microphone foreground service; `MainActivity` no longer recognizes a wake-prefix after a VOICE click.  
**Test Method:** Kotlin compilation and static path audit.  
**Actual Result:** Build compiled with `ai.picovoice:porcupine-android:4.0.2`; no client AccessKey or `hey_myra.ppn` is present, so runtime enablement is refused.  
**Known Limitation:** Client must supply the Picovoice AccessKey and custom model, then complete physical spoken tests.

**Requirement:** Assistant role → wake detector → VoiceInteractionSession → MYRA wake UI → STT → policy/tool → TTS.  
**Status:** BLOCKED.  
**Evidence:** `MyraVoiceInteractionService.showWakeSession()` is invoked only by the detector callback; `MyraVoiceSession` launches `ACTION_ASSISTANT_WAKE`; `MainActivity` transitions through WAKE_DETECTED/LISTENING/PROCESSING/EXECUTING/SPEAKING.  
**Test Method:** Compilation and code-path audit.  
**Actual Result:** Compile succeeded.  
**Known Limitation:** The selected Assistant role and OEM session behavior have not been exercised on the Realme device.

**Requirement:** No fake wake event or continuous remote STT detector.  
**Status:** VALIDATED.  
**Evidence:** `SpeechRecognizer` is started only after an explicit VOICE action or a detector-sourced Assistant session.  
**Test Method:** Audit of `MainActivity` and `WakeWordService`.  
**Actual Result:** The old transcript-prefix branch was removed.  
**Known Limitation:** Physical detection quality remains unmeasured.

**Requirement:** Android 15-compatible microphone lifecycle and user disclosure.  
**Status:** IMPLEMENTED.  
**Evidence:** Manifest declares `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, `WakeWordService` with `foregroundServiceType="microphone"`; service has an ongoing “MYRA ambient listening” notification. Detector stops before STT and re-arms after completion/error.  
**Test Method:** Manifest/code audit and debug compilation.  
**Actual Result:** Compiled successfully.  
**Known Limitation:** Calls, locks, OEM battery management, notification permission, and audio contention require Realme validation.

**Requirement:** Error recovery, cancellation, silence timeout, repeated wake handling.  
**Status:** IMPLEMENTED.  
**Evidence:** terminal errors dismiss after a bounded delay and re-arm; an atomic wake guard prevents repeated callbacks while the detector is released; cancellation, microphone/STT errors and timeout route through `finishVoiceSession`.  
**Test Method:** Static state-transition audit.  
**Actual Result:** No terminal path intentionally retains a microphone detector or a stuck overlay.  
**Known Limitation:** Runtime behavior has not been physically exercised.

## Regression evidence

**Requirement:** Android client build.  
**Status:** TESTED.  
**Evidence:** `:app:compileDebugKotlin` completed successfully; `:app:assembleDebug` completed successfully at 2026-09-19 22:48 IST.  
**Test Method:** Gradle 8.10.2 using local temp build output.  
**Actual Result:** Debug APK created at `%TEMP%\\myra-build\\app\\outputs\\apk\\debug\\app-debug.apk` (4,703,271 bytes).  
**Known Limitation:** This is a debug artifact; release signing credentials and a configured production backend remain outside this change.

**Requirement:** Domain unit tests.  
**Status:** TESTED.  
**Evidence:** `:domain:test` returned `BUILD SUCCESSFUL` (all tasks up-to-date).  
**Test Method:** Gradle test task.  
**Actual Result:** Existing domain policy/orchestrator tests remained green.  
**Known Limitation:** There is no physical microphone test in JVM unit tests.

**Requirement:** Backend/security tests.  
**Status:** TESTED.  
**Evidence:** `python backend/test_server.py -v`.  
**Test Method:** Local backend security suite.  
**Actual Result:** 3/3 passed: authentication rate limiting, chat input bounds, and security headers/input bounds.  
**Known Limitation:** This did not run a production Groq request because no production backend configuration was supplied.

**Requirement:** Instrumentation/UI test and fresh Realme device regression.  
**Status:** BLOCKED.  
**Evidence:** `adb` is not available in this environment; no connected-device execution occurred.  
**Test Method:** Not runnable.  
**Actual Result:** No physical-device or instrumentation pass is claimed.  
**Known Limitation:** Requires USB debugging, an unlocked authorized Realme device, Assistant-role selection, assets/credential, and spoken test execution.

## Client-only blockers — runtime acceptance cannot be completed

1. Create or authorize a Picovoice client account/plan and enter its AccessKey at runtime through the MYRA Trust Center; it is Keystore-encrypted and is not embedded in the APK.
2. Generate the English custom “Hey MYRA” `.ppn` in Picovoice Console and provision it as `app/src/main/assets/wakeword/hey_myra.ppn` through a secure release pipeline.
3. Provide the physical Realme device with USB debugging, select MYRA as Android Assistant, grant microphone permission, explicitly enable Ambient Hey MYRA in Trust Center, then execute the spoken, lock-screen, interruption, performance, and battery acceptance matrix.

Until those gates are met, the ambient-wake acceptance criterion is **BLOCKED**, not tested or validated.
