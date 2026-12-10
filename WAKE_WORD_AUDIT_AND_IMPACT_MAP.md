# MYRA wake-word audit and impact map

**Audit date:** 2026-09-19  
**Scope:** Android client source and existing validation records. This is an implementation audit, not physical-device evidence.

## Finding requiring rebuild

The previous `MainActivity.toggleListening()` created `SpeechRecognizer` only after the user pressed **VOICE**. It then removed a `Hey MYRA` prefix from the recognized transcript and displayed `WAKE_DETECTED`. This is foreground STT, not ambient wake-word detection. `MyraVoiceInteractionService` was correctly registered for the Assistant role but contained no wake engine. Therefore neither component constituted a genuine wake-word feature.

## Dependency and impact map

```text
User opt-in + Assistant role + RECORD_AUDIO + client wake assets
  -> WakeWordService (microphone foreground service + disclosure notification)
  -> Porcupine on-device detector (custom Hey MYRA .ppn)
  -> MyraVoiceInteractionService.showSession()
  -> MyraVoiceSessionService / VoiceInteractionSession
  -> MainActivity ACTION_ASSISTANT_WAKE
  -> VoiceOverlay + state machine + Android SpeechRecognizer
  -> AIOrchestrator -> PolicyEngine -> allowlisted ToolRegistry -> AndroidActionExecutor
  -> response -> TextToSpeech -> WakeWordService re-arms
```

## Protected integration boundaries

| Boundary | Existing behavior preserved | Wake rebuild rule |
|---|---|---|
| Authentication/session | Backend session gate remains before AI work | A wake session does not bypass sign-in or session validation. |
| AI/policy/tools | `AIOrchestrator`, `PolicyEngine`, `ToolRegistry`, confirmation flow | Wake/STT only supplies text; it never invokes Android actions directly. |
| Permissions | Runtime microphone, action-specific permissions and confirmations | Detection cannot start without `RECORD_AUDIO`; action permissions are unchanged. |
| Assistant role | `RoleManager.ROLE_ASSISTANT`, VoiceInteraction service/session | Ambient enablement requires MYRA to hold the role; registration alone is not treated as success. |
| UI/navigation | Existing Home, Trust Center, overlay and navigation | Only Trust Center configuration and the existing voice overlay are touched. |
| Audio lifecycle | STT and TTS currently use microphone/audio resources | Detector pauses before STT and re-arms only after terminal voice state/TTS. |
| Data modules | Phone Manager, Defense, Environment, Alerts, Settings | No repositories, storage schema, or data sources are changed. |

## Technology decision

Porcupine Android 4.0.2 was selected because it is an Android on-device keyword-spotting SDK, accepts a custom keyword model, and explicitly provides a long-running Android service integration. It does not use `SpeechRecognizer` as a detector. It is compatible with the app min SDK (26) and target SDK (35). The Maven artifact is Apache-2.0, but the vendor account/AccessKey and model usage terms must be accepted by the client.

## Client-only prerequisites and test gates

1. A Picovoice organization AccessKey entered by the client at runtime in Trust Center and held only in Android Keystore-encrypted device storage.
2. A client-generated English custom keyword model named `hey_myra.ppn` at `app/src/main/assets/wakeword/hey_myra.ppn` (or securely injected by CI).
3. The user must select MYRA as the active Android Assistant, grant microphone permission, explicitly enable ambient listening in Trust Center, and retain the foreground-service notification.
4. Physical spoken tests must run on the target Realme device. ADB, unit tests, and code inspection cannot validate wake detection, false activations, microphone sharing, battery use, or the OEM lock-screen behavior.

Without (1) and (2), code must report **BLOCKED** and must not simulate a wake event. Without (3) and (4), ambient wake acceptance is **BLOCKED**, not passed.

## Android platform limits

Android 14+ requires a declared `microphone` foreground-service type and permission. Android 15 prohibits starting microphone foreground services from boot. MYRA therefore does not start wake listening at boot and only starts after a visible user opt-in. A selected `VoiceInteractionService` is used to request the assistant session after a real detector callback. OEM battery policies, calls, another privacy-sensitive recorder, and a locked device can interrupt or restrict microphone use; these are surfaced as recoverable errors and require device validation.
