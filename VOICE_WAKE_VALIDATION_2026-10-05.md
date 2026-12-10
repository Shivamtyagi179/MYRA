# Voice / wake validation — 2026-10-05

## Honest status

**Before this validation: integrated but broken and physically untested.** The
detector and Assistant-session architecture existed, but a cold
`ACTION_ASSISTANT_WAKE` launch did not begin STT. Production prerequisites for
ambient detection were also missing, so no genuine spoken wake test had passed.

## Fixed

- `MainActivity.buildUi()` now starts `beginVoiceSession(fromWake = true)` for
  `ACTION_ASSISTANT_WAKE`; explicit Assistant launches still use normal voice.
- Failed wake-triggered backend/tool requests now close their terminal voice
  session, releasing the visible overlay and rearming the detector once.
- The foreground-service microphone type is now guarded at Android 11 where the
  referenced constant is available; Android 10 retains an ordinary disclosed
  foreground service.

## Verification performed

| Check | Result |
|---|---|
| Debug compile and assemble | PASS — `:app:assembleDebug`, 5 Oct 2026 |
| APK output | PASS — `C:\\Temp\\myra-voice-final-build\\app\\outputs\\apk\\debug\\app-debug.apk`, 4,659,851 bytes |
| Domain tests | PASS — 23 tests, 0 failures/errors |
| Backend security tests | PASS — 3/3 |
| Lint | PASS with 163 warnings, 0 errors |
| Connected device discovery | PASS — RMX3785 / Android 15 / serial `SKT89LVCPZGMONEY` |
| Install corrected APK | BLOCKED — `INSTALL_FAILED_VERIFICATION_FAILURE` from device verifier |
| Start backend | BLOCKED — `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` absent |
| Login/authenticated API | BLOCKED — no Supabase project credentials/configuration |
| Ambient “Hey MYRA” | BLOCKED — missing Picovoice AccessKey and `wakeword/hey_myra.ppn`; MYRA not selected as Assistant |

## Device state observed

- Existing installed MYRA package last updated: 28 Sep 2026; it is not the
  corrected build.
- `RECORD_AUDIO` is granted.
- Google is the active Assistant, not MYRA.

## Unexecuted physical command matrix

No command is marked passed on the corrected APK: wake/open camera, wake/open
WhatsApp, message draft, dial preview, normal AI, unknown request,
permission-denied, network failure, repeated wake-up, duplicate-action, and
background/battery checks all require the corrected APK to be installed and the
ambient/auth prerequisites below.

## Exact external blockers

1. A configured Supabase project URL and publishable key (and matching backend
   deployment configuration) are required before the backend can start and a
   test account can authenticate.
2. A Picovoice AccessKey plus a Console-generated English custom
   `hey_myra.ppn` model are required. These are account/license-bound assets and
   are deliberately not fabricated or embedded in source.
3. On the authorized Realme, allow installation of the debug APK through its
   package-verifier/developer settings, select MYRA as Android Assistant, then
   complete the system role confirmation. These cannot be accepted or bypassed
   through ADB without weakening device security.
