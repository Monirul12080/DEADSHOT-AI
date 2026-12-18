# DEADSHOT AI — Production Engine Implementation Plan

## Purpose and non-negotiable product decisions

This plan converts the 15 backend specialist profiles into real, testable production capabilities. A model-assisted text adapter is not a completed engine.

- One Android APK, one Qwen 3.5-2B Master Brain, one governed skill registry and one project/history system. Do not scatter unrelated standalone agents or require separate app installs.
- Online mode is the primary path for deep research, documentary production, media workflows and channel intelligence. Offline mode covers local chat/knowledge, basic speech, local Qwen3.5-2B vision through its separately installed Q8_0 mmproj, and approved phone control.
- Free-first: no paid service is a required dependency. Optional external providers require an explicit owner configuration and data-transfer approval.
- Target device: Android 11, ARM64, 6 GB RAM, 128 GB storage. Keep heavy model weights on-demand, enforce storage/cache quotas, and never sacrifice code quality to reduce storage.
- Video output is capped at 2K. The phone must be able to preview the result before final render.
- Documentary default narration is one consistent primary voice across the full video and channel. A second voice is exceptional: a clearly attributed expert quote, dialogue or justified dramatic contrast—not a different voice per chapter.
- Every meaningful script information unit needs a matching visual. Static-image-plus-voice-over and ordinary captions do not satisfy the documentary quality gate.
- Approval-based automation remains the default for publishing, destructive file actions, external data transfer and sensitive phone control.
- Final delivery package only: one long-form documentary, three Shorts, one clean TXT containing metadata/references for each, and three or five advanced thumbnail options. Do not include temporary project files in the final ZIP.

## Current baseline

The catalog contains 15 specialist profiles. Current runtime status is 14 bounded model-assisted text/planning adapters and one narrow Crossref/Europe PMC scholarly metadata connector. The connector is not general web research or independent claim verification. Qwen3.5-2B Q4_K_M is the local Master Brain. Its matching Q8_0 vision mmproj (~362 MB) is now being integrated as the only local vision adapter. Online image understanding uses the optional Qwen Cloud Model Studio provider; it does not replace the on-device Qwen brain. No alternate multimodal model is part of the selected design. TTS assets are bundled by CI, but native Bengali/English inference adapters are not implemented. The Android app has no complete timeline/motion/render production engine yet.

## Specialist implementation matrix

| Specialist | Real engine/output required | Depends on |
|---|---|---|
| Research & Evidence Verification | General web discovery, primary-source retrieval, claim ledger, independent corroboration, date/uncertainty checks | source connectors, provenance store |
| Documentary Story Architect | Evidence-backed story arc, chapter map, hook/payoff and retention plan | verified research |
| Professional Documentary Scriptwriter | Narration-ready script, per-line visual intent, citations and timecode mapping | research, story architecture |
| Cinematic Storyboard & Visual Director | Shot list, scene continuity, camera/motion instructions and asset requirements | script, asset library |
| Motion Graphics & Kinetic Typography | Voice-synchronized, editable kinetic text and meaningful scene animation | timecodes, renderer |
| Voice Director & Narration Producer | One persistent primary voice, pacing/emotion/prosody directions, selective secondary quote support | TTS engine, script |
| Professional Sound Designer | Dialogue cleanup, loudness, music/SFX selection, ducking, mastering and licence-aware audio | narration, sound library |
| Professional Video Editor | Timeline assembly, transitions, motion, subtitles, preview and export profiles | storyboard, renderer, audio |
| Thumbnail, Title & Metadata Strategist | Competitor-informed thumbnail concepts, title/description/hashtags and references | research, channel context |
| Copyright & Asset Licensing Auditor | Source/creator/licence/attribution ledger and export-time asset audit | asset library, metadata |
| Independent Documentary QA & Fact Auditor | Script/source/media/timing/audio/visual/copyright/technical acceptance report | all upstream outputs |
| YouTube Channel & Analytics Strategist | Public channel/competitor monitoring and owner-connected analytics when available | metadata, channel connector |
| Project Memory & Version Archivist | Durable project state, version diffs, archive/restore/permanent-delete and backup | history store |
| Production Workflow Orchestrator | Dependency graph, resumable jobs, approvals, retry limits and event log | all skills |
| Android Device Operator | Explicitly permissioned screen/context actions, device capability checks and safe recovery | Android permission services |

## Execution phases and acceptance criteria

### Phase 0 — Integration and capability truth (first)
1. Keep the Qwen foundation as the integration base; reconcile Screen Vision and APK asset-pruning changes on a dedicated integration branch after their independent CI runs.
2. Keep every skill's readiness explicit: MODEL_ASSISTED_TEXT_ONLY, ENGINE_INTEGRATION_IN_PROGRESS, INTEGRATED_NOT_DEVICE_VERIFIED, or VERIFIED_ON_TARGET_DEVICE.
3. Add evidence-backed gates to each engine. A model-generated PASS or an unverified URL is not evidence.
4. Preserve existing project history, encryption, versioning and approval boundaries.

**Exit:** current-head CI passes; every claimed feature maps to source/tests/artifact evidence; no stale PR is merged blindly.

### Phase 1A — Restore the selected local Qwen vision path (before treating Screen Vision as complete)
1. Preserve the selected pair: Qwen3.5-2B Q4_K_M text GGUF plus `mmproj-Qwen3.5-2B-Q8_0.gguf` (about 362 MB). The selected projector is a separate file; never claim the Qwen model is vision-ready when only the text GGUF is installed.
2. Pin the projector source, immutable revision, expected byte size, SHA-256 and Apache-2.0 attribution. The currently identified Q8_0 projector record is SHA-256 `3dc9c77a3323342e6a08b85cf715bf8d8d20704fb50723ba2458487703cb9c24`; verify the exact upstream file metadata before shipping.
3. Add explicit, owner-triggered download with HTTP Range resume, bounded storage checks, cancellation, temporary-file cleanup, GGUF header validation and SHA-256 verification. Do not bundle the 362 MB projector into the APK; install it on demand in app-private storage.
4. Keep Qwen text inference available if the projector is absent. Expose distinct states: text model installed/loaded, vision projector installed/verified, and vision adapter initialized. Never infer vision readiness from text-model readiness.
5. Use a Qwen-specific libmtmd JNI bridge for the selected Qwen3.5 mmproj. Initialize the projector only after the Qwen text model loads; release projector resources on unload/model switch; guard concurrent inference and projector changes with the existing engine mutex. Do not add another multimodal model path.
6. Extend `LocalLlamaProvider` to advertise `supportsImages` only when the Qwen projector is verified and initialized. Image requests default to local-only and never cross the device boundary automatically. Route JPEG bytes to local Qwen through a bounded cache temp file and delete it in `finally`. Qwen Cloud is reachable only through an explicit CLOUD_ONLY action and a separate personal-data opt-in; confidential data remains device-only.
7. Add tests for checksum/size rejection, partial resume, missing projector, wrong projector, image routing to local Qwen, no fallback to text-only Qwen, and no cloud transfer without opt-in. Validate Qwen3.5 chat-template/image-marker handling against a pinned llama.cpp `llama-mtmd-cli` fixture.
8. Keep the selected vision implementation Qwen-only. Do not add a second multimodal model or background vision provider.

**Exit:** local Qwen3.5 text + Q8_0 mmproj loads together on ARM64; a known test image is interpreted locally with network disabled; a missing projector cleanly leaves Qwen text chat usable; target-device memory/thermal/storage gates pass.

### Phase 1B — Optional online Qwen vision
1. Use Alibaba Cloud Model Studio's OpenAI-compatible multimodal Chat Completions API with a documented Qwen3.5 vision-capable cloud model (default qwen3.5-flash).
2. Store the Model Studio API key encrypted with Android Keystore. Store workspace ID, region and model ID as validated configuration; no key or endpoint secret is embedded in the APK.
3. Require explicit CLOUD_ONLY mode for images and a separate opt-in for personal data. AUTO image requests remain local-only; confidential data is blocked from all cloud providers.
4. Make the local Qwen3.5-2B model the sole Master Brain. The cloud model is a larger Qwen-family inference service, not the same 2B GGUF weights. Never silently switch a local request to cloud.
5. Validate image payload encoding, response parsing, invalid workspace/region/model errors, quota failures, cancellation and no-upload behavior.

**Exit:** online Qwen image analysis works with an owner-configured Model Studio account, while offline Qwen vision continues to work without network access.

### Phase 1 — Real offline speech foundation
1. Resolve the phonemizer licensing gate before implementation: eSpeak NG is GPL-3.0-or-later. Native linking/bundling must not proceed until the app's distribution/licensing model is approved; otherwise select a compatible alternative or a legally reviewed process-isolated integration. Preserve notices and corresponding source obligations. In parallel, evaluate Mithi Tiny's Apache-2.0 pipeline as a possible route that avoids an eSpeak dependency; its browser-demo graphs still require native preprocessing and inference validation.
2. Implement the compatible ONNX inference adapter and validate sample-rate, tensor shapes, vocabulary/phoneme mapping, streaming/chunking and cancellation.
3. Add a single speech-engine interface with model manifest, SHA-256 verification, on-demand install/uninstall, memory budget and cache cleanup.
4. Keep Mithi Tiny disabled until its browser-demo ONNX graphs, gzip decompression, tokenization, text preprocessing and voice conditioning are ported and verified natively. Bundled model files alone do not count as a working engine.
5. Provide an Android system-TTS fallback only when a compatible offline voice is installed; expose its actual language/voice availability instead of claiming Bengali support.

**Exit:** reproducible Bengali and English speech tests, intelligibility review, no network required for installed offline models, bounded memory on the target phone, verified licence/asset hashes.

### Phase 2 — Narration and sound production
1. Add persistent channel voice profiles; default to one primary narrator for the entire documentary.
2. Generate scene-level narration with consistent voice, pronunciation dictionary, pacing and emotional direction.
3. Allow a second voice only for an explicitly attributed quote/dialogue or approved dramatic contrast.
4. Add voice cleanup, silence/breath handling, loudness normalization, music ducking, SFX placement and final audio mastering.
5. Store source/licence/attribution for every music and SFX asset.

**Exit:** a complete narration track and mastered audio pass measured loudness, clipping, intelligibility, voice-consistency and licence checks.

### Phase 3 — Visual planning, motion and timeline
1. Convert each script line/information unit into a timecoded visual beat; detect scene boundaries and continuity.
2. Build an asset library with source, licence, hash, tags, reuse restrictions and local cache quotas.
3. Add reusable cinematic motion presets, camera movement, maps, diagrams, 3D/2D compositions and voice-synchronized kinetic typography.
4. Implement an editable timeline model and deterministic project serialization.
5. Build preview rendering before full render; cap output at 2K and offer device-compatible preview proxies.

**Exit:** no unintentional static slideshow; every material narration beat has a relevant visual; timing, transitions, typography and scene continuity pass review.

### Phase 4 — Rendering and recovery
1. Integrate a pinned FFmpeg/MediaCodec render path for Android-supported codecs; keep Remotion as an optional remote/web rendering adapter, not a mandatory Android dependency.
2. Render in bounded chunks with explicit resolution, frame rate, bitrate, audio and storage budgets.
3. Add preflight disk/RAM checks, resumable checkpoints, render diagnostics and safe cleanup of temporary files.
4. Validate the final MP4 with media probing, audio/video duration checks, decode checks and 2K maximum output.
5. Keep preview and final-render settings identical except for documented preview quality reductions.

**Exit:** repeatable 2K render, successful resume after interruption, no out-of-space corruption, final media passes technical QA on the target device.

### Phase 5 — Research, rights and channel intelligence
1. Extend beyond Crossref/Europe PMC to general web discovery and direct primary-source retrieval.
2. Record every material claim with source URL, publisher, publication/event date, quoted evidence span, retrieval time and confidence.
3. Add independent corroboration and an uncertainty register; never fabricate citations.
4. Add competitor/topic trend monitoring and channel analytics only through public sources or explicitly connected owner accounts.
5. Generate title, description, hashtags and thumbnail concepts from researched evidence; retain human approval before publishing.

**Exit:** source ledger is reproducible, licensing and attribution checks block invalid assets, metadata is evidence-backed, and no publishing action occurs without approval.

### Phase 6 — Orchestration and final delivery
1. Turn the production workflow into a dependency graph with durable job state, per-step outputs, cancellation, bounded retries and resumable approvals.
2. Allow independent research, metadata, asset and QA tasks to run in parallel; serialize writes to shared project/timeline files.
3. Add preview approval checkpoints before narration lock, timeline lock, final render and publish.
4. Export exactly the agreed deliverables: long documentary, three Shorts, one metadata/reference TXT and three or five thumbnail options.
5. Verify ZIP contents, hashes, filenames, media playback and the absence of temporary project/cache files.

**Exit:** a full documentary production run completes end-to-end, all quality gates pass, owner approvals are recorded, and the final ZIP contains only requested deliverables.

## File ownership and parallelism

- **Speech/audio track:** core/audio, TTS model manifest/bundler, voice and sound tests. One owner for native ABI, phonemizer and model tensor contracts.
- **Visual/timeline track:** core/media, timeline serialization, renderer adapters and media tests. One owner for shared timeline schema.
- **Research/rights track:** core/research, core/licensing, source/asset provenance schemas and tests.
- **Orchestration track:** core/workflow, durable job state and approval events. Owns cross-skill dependencies, not the internals of every engine.
- **UI track:** Chat, History, Creator Studio and Security surfaces; UI may call stable backend contracts but must not implement engines itself.
- **Integration owner:** shared models, Gradle, manifest, dependency versions and release packaging. No parallel writes to these shared files.

## Release gates

1. Unit and integration tests pass on the current head.
2. Kotlin/C++ build, APK assembly, APK payload and asset-hash verification pass.
3. Licence and source-provenance checks pass.
4. Preview approval is recorded before final render.
5. Target-device checks pass on Android 11 / ARM64 / 6 GB RAM, including storage, memory/OOM recovery, thermal behaviour, audio playback, screen permissions and app lifecycle.
6. End-to-end documentary and Shorts outputs pass content, audio, visual, technical and copyright QA.
7. Final ZIP is independently inspected before release.

A phase is not complete because code exists or a model file is bundled. Completion requires its acceptance evidence and the applicable device/release gate.
