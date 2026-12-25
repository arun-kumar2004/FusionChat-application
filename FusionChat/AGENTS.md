# Project working instructions

- Before starting any task, read `AKS_CODEBASE.md` in this directory, then inspect applicable nested instructions and the current source. The guide is a navigation aid; source/configuration are authoritative.
- Before loading other skills or doing software planning, implementation, review, fixing, or testing, load and follow the installed `aks-naming-conventions` skill (directory may be named `aks-naming-standards`). Check package/namespace/application ID; report mismatches without migrating existing identity or persistent contracts unless authorized.
- Keep `AKS_CODEBASE.md` compact and current in the same task whenever architecture, behavior, entry points, data contracts, dependencies/build setup, or verification status materially changes. Correct stale statements after inspecting source. Do not log every routine edit.
- Preserve user changes and existing behavior; never store credentials, tokens, personal data, or generated artifacts in the guide.
- Actual Android build root is `FusionChat/`. Use its Gradle wrapper. Distinguish source inspection, compilation, tests, and device verification; never claim unrun checks passed.
- Apply the user's Android Ultra Pro Max instructions supplied in the conversation. This file supplements them.
