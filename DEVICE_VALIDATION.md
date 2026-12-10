# MYRA physical-device validation protocol

## Latest verified artifact

- APK: `%TEMP%\\myra-build\\app\\outputs\\apk\\debug\\app-debug.apk`
- Application ID: `com.myra.app`
- Version: `0.1.0` (version code `1`)
- SHA-256: `41767E39B9280D5FBF635985BE8149D8D49996F18FE94C7AC2E46B64F14E549E`

## Current validation status

## 2026-09-13 execution record

- **PASS — device discovery/install/launch:** Android Platform Tools 37.0.1 was installed locally. A connected `RMX3785IN` device (`SKT89LVCPZGMONEY`) accepted the current forced-rebuild debug APK and launched `com.myra.app`.
- **PASS — welcome/auth UI smoke:** UI Automator captured the MYRA welcome, sign-in, and create-account screens. The create-account screen includes name, email, password, confirmation, password-strength, and account controls without duplicate voice or navigation controls.
- **BLOCKED — spoken wake-word validation:** ADB can install and inspect the app but cannot generate trustworthy physical microphone speech. This must be performed by a person speaking `Hey MYRA` and `Hey MYRA <command>` into the device microphone.
- **BLOCKED — authenticated Groq run:** the device test backend was deliberately run without a Groq credential. Authentication can be exercised only against that local test boundary; a real Groq response requires the production backend endpoint and its server-side credential.

The remainder of this document is the device protocol for the pending spoken and production-backend checks.

## Required device setup

1. Connect the authorized test device by USB, enable Developer Options and USB debugging, and accept the host RSA prompt.
2. Provide Android SDK Platform Tools (`adb`) to the build host, then verify `adb devices -l` returns the device as `device` (not `unauthorized` or `offline`).
3. Install the exact APK above. Verify with:

```text
adb install -r <apk-path>
adb shell dumpsys package com.myra.app
adb shell monkey -p com.myra.app 1
```

4. Record device model, Android version, build fingerprint, battery level, free storage, network state, and the installed package version before running test cases.

## Required device checks

- Authentication: registration, invalid sign-in, valid sign-in, restart persistence, logout, and revoked-session rejection.
- Device actions: camera, Maps, browser, WhatsApp/Instagram when installed, dialer, message draft, contacts, settings, timer, confirmation and unavailable-app results.
- Phone Manager: scan values against Android Settings; verify recommendations and storage-settings handoff; select a scheduled diagnostic interval and confirm it is labeled inexact.
- Defense: verify visible diagnostic language, severity, and absence of antivirus/malware claims.
- Alerts: generate a health/security/environment alert where device conditions permit; verify detail, read state, restart persistence, and duplicate suppression.
- Trust Center: compare displayed permission/session/backend state with Android Settings and logout outcome.
- Environment: success, no-location permission, unavailable location, and offline/API-error behavior; verify Open-Meteo is described as weather/environment data.
- Voice: push-to-talk permission allowed/denied, recognition unavailable/error, command routing, and TTS. Do not label wake-word behavior as passed until assistant-role/hotword architecture exists and is validated.

## Evidence to retain

For each check: timestamp, device/build identity, screenshots or logcat, expected versus actual result, and severity of any defect. Capture startup/navigation timing, memory, battery delta, scheduled-diagnostic behavior, and network/AI latency only from measured device tooling.
