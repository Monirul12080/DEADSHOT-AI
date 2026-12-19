# DEADSHOT AI — Autonomous Film Studio Production Roadmap

**Prepared:** 2026-12-19  
**Base:** PR #17 integration candidate `abbe59b2a7e61b6f56c5ae417297452d6df6617d`  
**Status:** Architecture and acceptance proposal. No new media-generation engine is represented as implemented by this document.

## Executive direction

DEADSHOT should become an **Autonomous AI Film Studio** with one Android APK, one central Master Brain, and a set of real backend production engines. The Android app is the control plane, not the place to run every GPU-heavy model. It owns projects, approvals, orchestration, memory, previews, and delivery controls. Heavy video generation, advanced 3D, and long renders run on an explicitly configured remote worker. Lightweight audio, 2D graphics, metadata inspection, and simple previews may run locally when device budgets allow.

A feature is only complete when a real engine has produced a real artifact, the artifact has passed validation, and the result is recorded in project history. A prompt, skill profile, storyboard, provider name, or planned workflow is not a generated video.

## Non-negotiable product constraints

- Target controller: Android 11, ARM64, Infinix HOT 11S class device, 6 GB RAM, 128 GB storage, no root.
- One APK, one Master Brain, modular backend skills. Do not split the product into many unrelated helper apps.
- Free/open-source-first. No provider may be described as unlimited or guaranteed free. A quota, credit limit, network requirement, or possible charge must be visible before a job starts.
- No paid cloud endpoint is enabled by default. Provider credentials are encrypted at rest; secrets never enter logs, prompts, exported metadata, or source control.
- Heavy 3D/video inference is remote/on-demand by default. Do not bundle multi-gigabyte models or video generators in the APK.
- Sensitive actions require owner approval. Cloud upload, personal-data transfer, screen capture, publishing, deletion, and paid usage have explicit approval gates.
- Screen understanding is user-started, one-shot and permission-gated; no hidden continuous capture.
- A single consistent primary narrator is the default across a complete documentary and channel. A second voice is exceptional and used only for a justified quotation, dialogue, or dramatic contrast.
- Preview is mandatory before final render. Target maximum delivery resolution is 2K, not 4K.
- The final delivery ZIP contains only: one long documentary MP4, exactly three Shorts MP4s, one well-formatted TXT with long-form and Short titles/descriptions/hashtags/references, and either three or five thumbnail image files. The project database, source assets and version history remain in the project workspace, not in that ZIP.
- Existing Content History capabilities (save, archive, restore, soft delete, permanent delete and version restore) must be preserved.

## Existing verified baseline and gating decision

PR #17 is the current Audio + Vision integration candidate. Its current-head CI completed successfully on 2026-12-19:

- Pull-request CI run: `50472437405` — success.
- Push CI run: `50472433655` — success.
- The current CI job passed unit tests, debug APK assembly, APK discovery, lean-payload/hash verification, and artifact upload.
- The debug APK artifact is available as `DEADSHOT-AI-debug-632`.
- Static APK inspection found ARM64-only native libraries and no embedded GGUF model weights. The APK includes the model manifest and a bundled tiny-swara ONNX asset; this does not prove that a native TTS inference adapter is working.
- PR #17 remains Draft and unmerged.
- No physical-device validation evidence is recorded for the target Infinix device.

**Gate:** Issue #18 requires the Android 11 / Infinix HOT 11S device acceptance checks before implementation of new Phase 3 superpowers. This roadmap is the prioritised proposal required by that issue; it does not bypass the device gate. Complete `ANDROID_11_DEVICE_ACCEPTANCE_TEST.md`, record results, then begin production-engine implementation. CI success is not a substitute for device testing.

## Production engine topology

Use connected engines with explicit contracts, not a large menu of disconnected skill labels.

### 1. Master Production Director

Responsibilities:
- Convert the owner's project goal into a validated production brief and media task graph.
- Manage job state, dependencies, priorities, approvals, budgets, cancellation, retries and resumable checkpoints.
- Select an eligible engine by capability, privacy, licence, quality, latency, quota and available resources.
- Keep topic choice owner-controlled. Suggestions never silently lock the project to a prior topic.
- Enforce the channel preset, single-primary-narrator preference, hybrid cinematic style, 2K delivery cap and source/credit policy.
- Expose truthful live status: queued, planning, generating, editing, awaiting approval, preview ready, rendering, validating, delivered, failed, cancelled.

Required first: durable task graph, idempotency keys, job cancellation, checkpoint restore, bounded concurrency, safe retry policy, and failure diagnostics.

### 2. Research and Evidence Engine

Responsibilities:
- Discover sources through approved web/search connectors and scholarly registries.
- Retrieve and read primary material where available; do not treat a search snippet as verified evidence.
- Store a claim ledger: claim, source, source type, exact supporting passage/page, publication date, event date, confidence/uncertainty, counterevidence and reviewer status.
- Separate established facts, estimates, theories, disputed claims and creative reconstruction.
- Generate source citations/credits for on-screen end cards and the final metadata TXT.
- Detect unsupported claims and block affected narration from final export until resolved or explicitly labelled.

Completion evidence: a per-script claim ledger with resolvable citations and negative tests for unsupported/conflicting claims.

### 3. Visual Generation and Asset Engine

Capabilities:
- Text-to-image, image-to-image, image-to-video, text-to-video and video-to-video through provider adapters.
- Shot variations, environment/prop/character generation, camera-motion instructions, scene extension, retiming and restoration where the selected provider actually supports them.
- Asset retrieval from licensed/public-domain libraries, user-owned files and generated assets.
- Style/character/location reference memory and shot-to-shot identity checks.
- Crop, upscale and format conversion; 2K delivery policy.

Provider rules:
- Every adapter exposes its actual capability matrix; never advertise unsupported modes.
- A generation request records provider, model/version, parameters, seed where available, source asset hashes, output hash, rights/terms URL, quota/cost estimate and consent.
- Do not claim an image/video generator is integrated merely because a model endpoint is named in configuration.
- No use of an external person's likeness or voice clone without appropriate rights and owner approval.

### 4. 2D Motion Graphics and Scientific Visualization Engine

Capabilities:
- Kinetic typography, animated captions, chapter/title sequences and lower thirds.
- Animated maps, timelines, scientific diagrams, labels, comparisons, orbital paths, planetary scales and data visualizations.
- Parallax/depth layers, camera pans/zooms, reusable transitions, particle overlays and procedural motion templates.
- Narration-word/phrase timecode alignment and voice-synchronized motion.
- Export to transparent overlays or directly to the unified timeline.

The engine must render timed media files or timeline-native compositions. It must not merely output a description of an animation.

### 5. 3D World, Animation and Simulation Engine

Capabilities:
- Procedural 3D environments, terrain, planetary systems, buildings, props and reusable scene assets.
- Cameras, lighting, material assignment, physically based rendering and shot matching.
- Character/rig animation, facial animation and lip sync when a compatible model and licensed input are available.
- Physics simulations including cloth, fluid, particles and destruction where computationally viable.
- Scientific cutaways, exploded views, scale comparisons, historical reconstruction and cinematic camera paths.
- Motion capture import and keyframe cleanup.

Execution boundary:
- Run 3D scene creation and rendering on a remote worker by default. Android receives low-resolution playblasts/previews and final 2K outputs.
- The Blender integration is a worker adapter, not a promise that Blender runs inside the Android APK.
- Each scene has deterministic inputs, asset references, versioned project files, render settings, logs and output checksums.

### 6. Audio Production Engine

Capabilities:
- Script-to-narration with one persistent primary channel voice.
- Voice direction: emotion, pace, emphasis, pauses, pronunciation and delivery notes mapped to phrase timecodes.
- TTS or approved voice provider adapters; persistent voice profile IDs and pronunciation dictionary.
- AI/composed or licensed music, ambience, Foley and SFX as distinct stems.
- Dialogue cleanup, de-noise, de-essing, equalization, compression, loudness normalization, ducking, panning and stereo mix.
- Beat/impact synchronization, music adaptation to scene energy, spatial effects where delivery supports them.
- Multitrack editing, mastering and audio QC.

Hard requirements:
- Every generated/processed stem is an actual WAV/FLAC/other declared audio file with metadata and checksum.
- Voice-cloning is disabled unless the owner has rights and explicitly approves the source.
- Music and effects carry a rights/license record; provider terms are not assumed.
- Final mix reports peak, loudness, sample rate, channel count, clipping, silence and duration checks.
- Assistant microphone capture/wake-word/ASR is a separate subsystem from the documentary audio-production engine. Do not confuse the two.

### 7. Non-Linear Timeline and Edit Engine

Capabilities:
- Unified timebase and frame-accurate multitrack timeline.
- Video, audio, image, subtitle, motion-graphics, effect, transition and metadata tracks.
- Script/timecode/storyboard mapping; scene and shot assembly; B-roll placement; pacing and pause control.
- Audio/video synchronization; clip trimming, transitions, speed changes, crops, reframing and colour transforms.
- Versioned edit decisions and reversible operations.
- Preview render and final render use the same timeline graph.

A timeline is an editable structured document. It must not be a flat list of un-timed prompts.

### 8. VFX, Compositing and Finishing Engine

Capabilities:
- Layer/node compositing, keying, masking, rotoscoping and object removal.
- Camera/object tracking, motion tracking, depth maps and 2.5D projection.
- Particles, volumetrics, smoke/fire simulations, lens effects, matte painting and environment replacement.
- Shot matching, colour management, grading, grain, sharpening and final image finishing.
- Alpha-aware graphics and correct colour-space handling.

VFX work is a renderable graph with source/output links, versioned parameters and rollback. Effects requiring unavailable dependencies must be marked unavailable instead of simulated with a static image.

### 9. Quality, Rights and Delivery Guardian

Capabilities:
- File integrity, codec/container, resolution, frame rate, audio track, duration and stream validation.
- Black/frozen-frame and flash detection; scene continuity; visual coverage; repeated-shot and duplicate detection.
- Audio clipping, silence, loudness, drift and lip-sync checks.
- Subtitle spelling/timing/safe-area checks; title/thumbnail policy checks.
- Licence/attribution/rights validation and source completeness.
- Render diagnostics, crash recovery and artifact quarantine.
- Exact final ZIP inventory validation.

A project cannot be marked Delivered unless every required file exists, passes integrity checks and matches the delivery manifest.

## Common engine and artifact contracts

All engines must implement a common contract (language-neutral; adapters may be Kotlin, Python, CLI worker or remote service):

- `engine_id`, `engine_version`, `capabilities`, `supported_input_types`, `supported_output_types`, `execution_target` (device/remote), `privacy_classes`, `licence_policy`, `quota_policy`, `resource_profile`, `health_check`.
- A job request has a stable `job_id`, `project_id`, `idempotency_key`, explicit input artifact IDs, parameters, output specification, approval tokens and cancellation signal.
- A result reports status, progress, warnings, failure category, retryability, duration, resource use, provider/model revision and emitted artifact IDs.
- Every artifact has a content hash, byte size, MIME/container, codec/stream metadata where applicable, dimensions/duration/sample rate, provenance, licence/attribution, parent artifact IDs and creation timestamp.
- Partial outputs are quarantined until validation passes. A failed/retried job cannot silently overwrite a previously accepted artifact.
- All remote jobs use authenticated transport, per-device scoped credentials, short-lived worker authorization and explicit data-transfer approval where personal/confidential assets are involved.
- No arbitrary downloaded executable plugin code. New adapters are allow-listed, signed/versioned and tested before activation.

### Minimum job states

`DRAFT → READY → QUEUED → RUNNING → CHECKPOINTED → AWAITING_APPROVAL → PREVIEW_READY → RENDERING → VALIDATING → DELIVERED`

Terminal alternatives: `FAILED`, `CANCELLED`, `BLOCKED`. Transitions are validated and persisted. A task cannot skip validation to become Delivered.

## Recommended free-first implementation choices

These are candidates for adapters, not claims that they are already integrated or that every component is free in every deployment:

| Capability | First implementation candidate | Where it runs | Gate |
|---|---|---|---|
| Timeline and deterministic media assembly | FFmpeg-based worker; Android MediaCodec/Media3 for light local preview where suitable | Remote first; limited local preview | Pin build/configuration, review codec licensing and verify output on Android 11 |
| 2D overlays and motion graphics | SVG/Canvas/Remotion-like composition adapter | Lightweight local preview; remote final render | Verify font, SVG, alpha, timing and export fidelity |
| 3D environments and animation | Blender background worker | Remote GPU/CPU worker | Worker image/version pinned; benchmark each scene and keep project files |
| Node compositing/VFX | Natron/Blender compositor worker after dependency review | Remote worker | Validate plugins, codec and colour-management dependencies |
| Narration | Existing Android TTS adapter as fallback; selectable external/local TTS adapter when configured | Device or remote | Voice identity and language test; actual WAV output; no implied voice cloning |
| Music and SFX | Licensed stems or a separately verified generative audio adapter | Remote worker or user-supplied assets | Confirm model/data/provider terms and keep per-stem rights metadata |
| ASR and speech timing | Existing sherpa/Whisper pack flow; use ASR for alignment rather than replacing production TTS | Device, short jobs | Memory, language and accuracy tests |
| AI visual/video generation | Provider-neutral image/video adapter; optionally a user-hosted ComfyUI worker where supported | Remote worker | Provider credentials/quota/rights and a real generated video file |
| Research and evidence | Existing Crossref/Europe PMC adapter plus approved general web/source retrieval | Online | Primary-source retrieval, citations and claim-level tests |

Do not choose a provider based only on a marketing feature list. Before enabling it, record API support, account eligibility, free quota/credits, regional availability, rate limits, data retention, training/data-use terms, output rights, watermark policy and cancellation/refund behavior. If no suitable provider is configured, report the capability as unavailable and keep the workflow usable for imported user assets.

## Phased implementation programme

### Gate 0 — Integration and device acceptance

1. Keep PR #17 Draft until its current-head validation evidence and target-device test record are reviewed.
2. Install the exact CI artifact on Android 11 / Infinix HOT 11S.
3. Test wake-word accuracy, VAD and fallback segmentation, local Whisper, local Qwen load/unload, screen-capture consent/cancel/preview/discard, local-only image routing, optional cloud opt-in and history operations.
4. Record install/build fingerprint, app version, permission states, model versions/hashes, RAM/thermal/battery/storage observations, crash logs and pass/fail for each scenario.
5. Resolve all critical failures before opening the new production-engine work.

### Phase 1 — Real production foundation

Deliver:
- Durable production job graph, state machine, idempotency, checkpoint/resume, bounded parallel scheduling and cancellation.
- Asset repository with content-addressed IDs, source/licence metadata and version history.
- Editable timeline schema with frame/timebase precision and tests.
- Actual multi-track audio mixer and WAV/FLAC stem output.
- Actual 2D motion-graphics renderer and caption/typography output.
- FFmpeg render worker producing playable preview MP4 and final 2K MP4.
- Render/asset/audio metadata QC and strict delivery manifest.
- End-to-end fixture project that generates real media files from locally bundled test assets.

Acceptance:
- A fixed sample project creates a playable preview and final MP4 with multiple video scenes, motion graphics, separate narration/music/SFX stems, synchronized captions and no static-image-only fallback.
- Repeat the same job using the same inputs and seed/config; the output manifest records deterministic or explainable differences.
- Kill/restart the app or worker at checkpoints; resume without duplicating or corrupting accepted artifacts.
- Reject wrong codec, missing audio, wrong resolution, corrupt file, incomplete ZIP and missing licence metadata.

### Phase 2 — Connected AI media generation

Deliver:
- Real text/image-to-image and image/video generation adapters.
- Actual generated B-roll/scene files and automated visual coverage insertion.
- Provider selection by requested output, privacy, rights, cost/quota and quality.
- Asset reference/continuity handling and shot-level regeneration.
- Automatic generation log and provenance manifest.

Acceptance:
- Generate at least three distinct moving shots for a test scene, preserve the intended subject/style across shots within declared provider limits, store source prompts/settings/hashes, and assemble them into the same editable timeline.
- A missing provider, exhausted quota, timeout or policy rejection must produce an accurate blocked state, never a fabricated completion.

### Phase 3 — 3D, animation and VFX

Deliver:
- Remote Blender worker adapter with scene templates, camera paths, procedural environments, lighting/materials, physics and animation.
- Character rig/facial-animation/lip-sync adapter where supported.
- VFX/compositing graph for keying, tracking, masks, particles, smoke/fire and environment replacement.
- Scientific visualization templates for orbital systems, planetary scale, maps, cutaways and exploded views.
- Proxy/preview outputs for phone review; final 2K renders on worker.

Acceptance:
- Each test scene creates a saved editable 3D project plus a validated rendered video.
- Scene/character/asset continuity tests catch inconsistent identifiers or missing reference assets.
- Worker timeout/restart preserves scene inputs and can resume a render chunk safely.

### Phase 4 — Autonomous creative and channel intelligence

Deliver:
- Topic discovery and persistent semantic topic memory with Proposed/Selected/In Progress/Completed/Rejected/Archived states.
- Trend/topic/competitor research with source and date provenance.
- Retention/CTR/thumbnail experiments only when channel analytics access is explicitly connected.
- Creative director review, shot scoring and adaptive edit recommendations.
- A/B testing and performance feedback loops; recommendations remain distinguishable from measured facts.
- Knowledge graph and cross-project retrieval with user-approved memory retention.

Acceptance:
- Every recommendation explains its evidence and uncertainty.
- No simulated analytics are presented as real channel data.
- The owner can review, accept or reject changes; the system does not silently publish.

### Phase 5 — Reliable autonomous delivery

Deliver:
- Full preview → approval → render → QC → delivery workflow.
- 2K long documentary + exactly three Shorts + one metadata/reference TXT + three or five thumbnails.
- Source/licence attribution, manifest and checksum.
- Archive/restore/version history for projects and media.
- Recovery, health dashboard, diagnostic bundle and rollback.
- Optional channel publishing only behind a separate explicit approval and authenticated account connection.

Acceptance:
- One approved end-to-end sample project creates all required artifacts; the ZIP contains only the requested deliverables and passes a clean extraction/integrity test.
- A failed render, unavailable provider, licence conflict or missing source blocks delivery with a specific remediation message.

## Master capability map

The previously proposed superpowers are consolidated into the engines above to avoid duplicate “skills” with no working backend.

| Capability family | Included powers |
|---|---|
| Film intelligence | Master brain, autonomous planning, specialist collaboration, bounded parallel work, predictive preflight, self-debug/recovery, channel creative direction |
| Story and research | Story emotion maps, primary-source investigation, claim verification, uncertainty/evidence scoring, science fact visualization, documentary reconstruction |
| Video generation | Text/image/video generation, image/video transformation, scene extension, shot consistency, B-roll selection, camera direction, visual continuity |
| 2D/3D/animation | Kinetic typography, animated captions, infographic/maps/timelines, procedural scenes, 3D worlds, models, lighting, physics, character/facial motion, scientific diagrams |
| Audio | Voice direction, single-narrator identity, TTS, dialogue, music, SFX, Foley, ambience, mixing, mastering, beat/spatial sync |
| Editing and VFX | Timeline/NLE, frame-accurate editing, compositing, chroma key, masks, rotoscoping, tracking, depth/2.5D, grading, finishing and render |
| Audience and topic intelligence | Competitor monitoring, topic gaps, demand scoring, CTR/retention hypotheses, thumbnail experiments, analytics-based recommendations |
| Asset and rights | Asset library, deduplication, provenance, licences, channel/project style presets, backups and version control |
| Reliability and operations | Resource scheduler, cost/quota controller, checkpoints, idempotent retry, recovery, diagnostics, quality guardian, mission control |
| Series and memory | Approved creative profile, cross-project retrieval, documentary universe/series continuity and controlled feedback learning |

## Release labels and truthfulness

Use these exact concepts in UI and logs:
- **Planned:** documented but no runnable engine.
- **Available:** a configured engine/provider exists and its health check passes.
- **Generating:** an active job is running.
- **Generated:** the output artifact exists and can be opened.
- **Validated:** all required structural/quality checks passed.
- **Device Verified:** the behavior was tested on the specified physical device.
- **Production Ready:** end-to-end acceptance, rights checks, quota/privacy policies and relevant device/provider tests passed.

A text answer or generated plan must never be labelled Generated, Validated or Delivered.

## Definition of done for the complete studio

The production studio is complete only when:
1. All nine engines are integrated with the Master Brain and common job/artifact contracts.
2. Real, playable video and audio files are generated and edited, including 2D motion graphics and actual 3D/VFX outputs when selected.
3. Research references and rights provenance survive from input assets to exported media.
4. The editor provides a preview and an owner-controlled final-render approval.
5. The full required delivery package is generated and automatically validated.
6. Fault-injection, retry/resume, privacy, quota, licence and Android-device tests pass.
7. Every capability has a clear fallback or truthful unavailable state; no placeholder completion remains.

---
This roadmap is intentionally gated by the existing PR #17 device-acceptance requirement. It is not a release certification and does not claim that the future media engines already exist.
