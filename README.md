# MYRA

MYRA is a staged Android AI personal assistant built around explicit planning, policy validation, permission checks, tool execution, and verified results.

## Status

Phase 1 discovery is complete. Foundation scaffolding is in progress. The Android SDK and Gradle executable are not currently available on the development machine, so Android compilation and device validation remain blocked until the toolchain is installed.

See [PHASE1_BASELINE.md](PHASE1_BASELINE.md) for scope, architecture, risks, and release gates.

## Security

Never place API keys in source, resources, Git, logs, or chat. Use local untracked configuration or CI secret storage. The Groq provider will be accessed through an abstraction and will not grant the model direct Android access.

