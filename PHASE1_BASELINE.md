# MYRA Phase 1 Engineering Baseline

Status: **DISCOVERY COMPLETE / IMPLEMENTATION NOT STARTED**  
Date: 2026-08-20

## 1. Current workspace assessment

The target workspace contains no existing application source, Gradle project, tests, or release configuration. This baseline therefore defines a new Android project rather than modifying an existing codebase.

The first release will be deliberately staged. Android platform restrictions, permission requirements, and user-consent rules are release constraints—not implementation details to be bypassed.

## 2. Product boundary

### Release 1 (P0/P1)

- Modern Android shell with onboarding, home, chat, settings, history, and permission manager.
- Provider-independent AI contract with a Groq adapter.
- Structured intent/plan output, tool registry, policy/risk checks, confirmation, execution, and verified results.
- Local conversation and execution history.
- Safe starter tools: open launchable app, web search/open URL, battery, flashlight where supported, alarms/timers through system intents, clipboard write, and storage summary.
- Network/offline/error states and redacted diagnostics.
- Unit tests for policy, parsing, state transitions, validation, and tool contracts; integration tests for the provider and orchestration boundary.

### Release 1 exclusions or conditional features

- Accessibility-based screen automation, notification reading, background microphone/wake word, SMS sending, call control, PC remote commands, and broad file access require separate security/product review and device testing.
- Unsupported or restricted Android capabilities must return `NOT_SUPPORTED` or `PERMISSION_REQUIRED`; they must not be simulated.

## 3. Requirement matrix

| ID | Requirement | Priority | Module | Permission/dependency | Verification | Status |
|---|---|---|---|---|---|---|
| R-01 | App shell, navigation, onboarding | P0 | app, feature:home | none | Compose UI smoke tests | Planned |
| R-02 | Provider abstraction and Groq adapter | P0 | ai, core:network | network; runtime secret | contract/unit/integration tests | Planned |
| R-03 | Tool registry with typed schemas/results | P0 | ai:tools, domain | none | registry and schema tests | Planned |
| R-04 | Policy, risk, permission, confirmation gates | P0 | core:security, core:permissions | contextual Android permissions | negative/security tests | Planned |
| R-05 | Verified execution; no false success | P0 | domain, ai:orchestrator | tool-specific | result-state tests | Planned |
| R-06 | Conversation/history persistence | P1 | core:database, data | local storage | Room integration tests | Planned |
| R-07 | Starter device and intent tools | P1 | feature:device, feature:browser | capability-specific | fake-tool + device tests | Planned |
| R-08 | Mission scheduler | P1 | feature:missions | WorkManager/AlarmManager constraints | scheduling tests | Planned |
| R-09 | Voice interaction | P2 | feature:voice | microphone; speech/TTS availability | permission/failure/UI tests | Deferred |
| R-10 | Notification intelligence | P2 | feature:notifications | Notification Listener user enablement | service/device tests | Deferred |
| R-11 | Accessibility automation | P2 | feature:automation | Accessibility Service user enablement | dedicated security/device suite | Deferred |
| R-12 | Secure PC Connect | P2 | feature:pcconnect | pairing/network protocol | protocol/security tests | Deferred |

## 4. Target architecture

```text
Compose UI -> ViewModel -> Use Case -> Repository/Orchestrator
                                      |
                         Policy -> Permission -> Confirmation
                                      |
                          Tool Registry -> Tool Executor
                                      |
                         Android APIs / External Connectors
```

The AI provider produces a constrained plan. It never receives direct Android handles and never authorizes itself. Tool execution returns a typed outcome with `SUCCESS`, `PERMISSION_REQUIRED`, `PERMISSION_DENIED`, `NOT_SUPPORTED`, `NETWORK_ERROR`, `TIMEOUT`, `VALIDATION_ERROR`, `RATE_LIMITED`, `EXECUTION_FAILED`, `USER_CANCELLED`, or `UNKNOWN_ERROR`.

All operations use explicit states: `IDLE`, `THINKING`, `PLANNING`, `WAITING_PERMISSION`, `WAITING_CONFIRMATION`, `EXECUTING`, `VERIFYING`, `SUCCESS`, `FAILED`, and `CANCELLED`. High-risk operations require fresh confirmation; retries must be bounded and idempotency-aware.

## 5. Module plan

```text
app
core:common       core:network       core:database
core:security     core:permissions   core:logging
domain:model      domain:repository  domain:usecase
data:local        data:remote         data:repository
ai:provider       ai:orchestrator    ai:tools
feature:home      feature:chat        feature:missions
feature:device    feature:browser     feature:settings
```

Dependency direction is inward: UI/features depend on domain; data and platform adapters implement domain interfaces; AI depends on domain contracts; core modules do not depend on feature modules. Accessibility, notification, voice, and PC Connect will be added only as isolated modules after their review gates pass.

## 6. Technology decisions

- Kotlin, Gradle Kotlin DSL, Android SDK, Jetpack Compose, Material 3, Navigation Compose, ViewModel, Coroutines, and Flow.
- Room only when relational history/mission queries are required; DataStore for preferences and non-relational settings.
- OkHttp/Retrofit only if their abstractions materially simplify the provider boundary; otherwise a small OkHttp client is sufficient.
- WorkManager for deferrable reliable work; AlarmManager/system intents for user-visible alarm behavior where appropriate.
- Android Keystore-backed encryption for sensitive local material. The Groq key is supplied at build/runtime through local or CI secrets and is never stored in source, logs, APK resources, or committed configuration.
- No analytics or external connector dependency is added without a documented privacy and necessity review.

## 7. Configuration contract

The repository will contain only templates such as `.env.example` or `local.properties.example`. Actual credentials belong in untracked local configuration or CI secret storage. A placeholder is not a valid credential and must fail with a user-safe authentication error.

## 8. Development phases and gates

1. **Foundation:** project, modules, design tokens, error contract, logging redaction, configuration templates. Gate: clean compile and baseline tests.
2. **AI core:** provider interface, Groq adapter, structured planning, orchestration state machine. Gate: malformed response, timeout, rate-limit, offline, and invalid-key tests.
3. **Tool system:** registry, policy/permission checks, starter tools, result verification. Gate: denial, unsupported capability, duplicate execution, and failure tests.
4. **Product UI:** chat, home, history, settings, permissions, error recovery. Gate: navigation, rotation/process recreation where applicable, and accessibility checks.
5. **Missions and integrations:** scheduler and only approved connectors. Gate: restart/reboot behavior and security review.
6. **Hardening/release:** static analysis, unit/integration/UI suites, performance, dependency/security review, signed release build, install/launch smoke test, and final QA report.

## 9. Principal risks

| Risk | Impact | Mitigation | Gate |
|---|---|---|---|
| AI emits unsafe/invalid plans | Critical | strict schema, allowlisted tools, policy engine, confirmation | AI/tool security tests |
| Android API/permission restrictions | High | capability probing, contextual requests, explicit unsupported outcomes | device matrix |
| Secret leakage | Critical | no source secrets, redacted logs, CI secret scanning | security gate |
| Duplicate side effects | High | operation IDs, state machine, bounded retries, verification | concurrency tests |
| Provider outage/rate limits | High | timeout, backoff, safe fallback/error UX | network tests |
| Accessibility misuse/privacy | Critical | defer to dedicated review, explicit enablement, emergency stop | separate release gate |
| Background execution limits | High | WorkManager/alarms with documented guarantees | restart/reboot tests |
| Scope expansion | Medium | P0/P1 release boundary and acceptance matrix | product review |

## 10. Test strategy

Every tool has contract tests for input validation, permission state, risk classification, execution result, verification, and failure mapping. The test pyramid is unit-heavy, with repository/provider integration tests, Compose UI tests for critical flows, and a real-device matrix for permissions, hardware, process death, reboot, offline mode, and unsupported capabilities.

Release-blocking scenarios include: no network, invalid key, malformed AI output, timeout/rate limit, permission denial/revocation, app restart, duplicate command, tool failure, unsupported hardware, and confirmation bypass attempts.

## 11. Release quality gates

No release claim is valid until dependencies resolve, compilation succeeds, static analysis passes, critical unit/integration/UI tests pass, security checks pass, offline and permission flows are verified, a release build installs and launches, and a final smoke test confirms that user-visible success reflects verified tool success.

## 12. Immediate next implementation slice

Create the Gradle/Kotlin project skeleton, module boundaries, configuration templates, and testable domain contracts. Do not add device permissions or broad feature code until the foundation compiles and its baseline tests pass.
