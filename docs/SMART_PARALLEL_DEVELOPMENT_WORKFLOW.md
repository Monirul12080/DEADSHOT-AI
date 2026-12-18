# DEADSHOT AI — Smart Parallel Development Workflow

## Purpose
Increase delivery throughput without weakening code quality, security, stability, device compatibility, or existing features. The local Qwen Master Brain remains the primary brain; external AI providers are optional, explicitly routed assistants only.

## Operating sequence
1. Audit repository, branches, PRs, recent commits, CI runs/jobs, issues, implementation-status docs, and changed-file overlap.
2. Classify every scoped task as Completed, Partial, Not Started, or Blocked. Completed requires acceptance evidence; CI never proves physical-device readiness.
3. Finish Partial tasks first. Preserve open branches, PRs, ongoing work and validated code. Fix the smallest verified gap; do not rewrite working components.
4. Slice work into small tasks with dependencies, allowed file paths, acceptance criteria, test plan, security implications and rollback/containment plan.
5. Parallelize only independent tasks. Shared API/model/manifest/Gradle files have one integration owner. Never allow concurrent edits to the same path.
6. Validate continuously: focused tests, unit tests, Kotlin/C++ compilation, APK assembly, asset/hash/payload checks, dependency/security checks and integration/regression tests.
7. Integrate safely: compare base/head, inspect changed-file overlap, resolve conflicts on a dedicated branch, rerun affected tests, and require current-head CI before merge. Never force-push, delete branches/PRs, or merge draft PRs without explicit authorization.
8. Device gate: separately test on Android 11 / Infinix HOT 11S (X6812, 6 GB RAM), including launch, permissions, storage, model load/unload, Bengali/English, memory/OOM recovery, thermal behaviour and OEM Accessibility.
9. Update the progress tracker after every phase with Completed, In Progress, Blocked, Tests and Overall Progress. Never promote a task to Completed without evidence.

## Task contract
Every task must define: ID and outcome; state; dependencies; allowed file write set; observable acceptance criteria; automated test commands and expected results; security/privacy/licensing implications; device-test requirement; and evidence (commit, PR, CI run or device result).

## Parallel tracks
- Brain & runtime: local Qwen Master Brain, model routing, memory and provider boundaries.
- UI & history: Chat, History, Creator Studio, Security and visual identity.
- Device & privacy: Accessibility, owner-approved screen capture, permissions and private data flow.
- Build & assets: CI, Gradle/SDK, native libraries, APK payload and asset verification.
- Integration owner: shared contracts, dependency ordering, conflict resolution and release gates.

Tracks run in parallel only when dependencies and file write sets do not overlap. PRs targeting feature branches must have their ancestry and base/head relationship checked before integration.

## Current dependency policy
- PR #3 is the main Brain/backend integration candidate and must pass current-head CI before it is considered build-verified.
- PR #5 (screen vision) and PR #6 (Android-only native assets) currently target the Qwen foundation branch. Integrate them in a controlled sequence after checking exact base/head ancestry and changed-file overlap.
- PR #2 (four-screen UI) currently reports a dirty merge state. Reconcile only after inspecting latest base/head ancestry; do not merge blindly.
- Physical-device tests remain a separate release gate after CI.

## Non-negotiable safeguards
- Local Qwen Master Brain remains primary; external providers never silently replace it.
- Keep paid services and unnecessary recurring costs out.
- No automatic external data transfer, device action, file mutation, publishing or account action without owner consent/approval.
- Preserve validated code and existing features; prefer small, reversible patches.
- Never claim a feature, test, APK, device action or production engine exists without direct evidence.
- Keep model weights out of the APK where on-demand installation is required; verify hashes and licences for assets.
