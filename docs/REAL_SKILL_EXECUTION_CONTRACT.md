# DEADSHOT AI — Real Skill Execution Contract

**Status:** Required implementation contract; not a claim that all listed engines are already integrated.  
**Applies to:** Every backend skill exposed through the DEADSHOT Master Brain, skill registry, workflow planner or user-facing skill menu.

## 1. Product promise

A skill is usable only when selecting it causes a real, observable operation and produces its declared output. A model-generated plan, prompt, recommendation or textual description is not a media file and must never be presented as one.

The skill menu must be generated from runtime capability registration, not from the design catalogue alone. The user may still inspect planned skills, but they must be visibly marked **Planned / Not available** and cannot be launched as if operational.

## 2. Required execution layers

Every executable skill has all of the following:

1. **Skill profile:** stable ID, display name, purpose, input/output schema, permission and privacy class, resource needs, supported modes, limitations and quality gates.
2. **Engine adapter:** concrete implementation that performs the work (local library, OS API, CLI worker or authenticated remote provider). Text-only model assistance is not a media engine.
3. **Capability/health check:** reports whether the engine is installed, configured, reachable, licensed/eligible and able to execute the requested operation now.
4. **Job runner:** validates inputs, creates a durable job, reports progress, supports cancellation and handles bounded retries only when idempotency is proven.
5. **Artifact writer:** writes actual output files to app-managed project storage and records MIME type, byte size, duration/dimensions/codec where relevant, content hash, provenance, parent artifacts and licence/attribution.
6. **Independent validator:** opens/probes the actual artifact and checks the declared output contract. A provider's “success” response alone is not enough.
7. **Master Brain integration:** the task planner can discover the skill's real capabilities, pass structured inputs, receive artifact IDs and route outputs to the next skill.
8. **User interface:** shows real state, progress, preview, file location, warnings and errors. Preview and owner approval precede final render/export.

A skill is marked **Available** only when its adapter is registered and its health check passes. It is marked **Generated** only when an actual output artifact exists. It is **Validated** only after independent validation. It is **Device Verified** only after testing on the target physical device.

## 3. Capability state machine

Use the following distinct states; do not collapse them into one green “ready” badge:

- **Planned:** catalogue/profile exists; no executable adapter.
- **Text-only:** can generate text/plans/prompts; cannot produce the declared media.
- **Needs setup:** adapter exists but requires a provider endpoint, account, model pack, worker or credential.
- **Unavailable:** health check fails, quota exhausted, dependency absent, licence disallows the task or the provider does not support the requested output.
- **Available:** health check passes and the requested capability is supported.
- **Queued / Running / Cancelling:** a real job exists and is being processed.
- **Preview ready:** an actual preview artifact has passed basic validation.
- **Awaiting approval:** owner approval is required before final render, cloud transfer, payment or publishing.
- **Generated:** the actual final output file exists.
- **Validated:** independent quality gates passed.
- **Failed / Cancelled / Blocked:** terminal result with a clear reason and recovery guidance.

Do not show an adapter as Available when its provider is missing or its health check has not run.

## 4. Real artifact contract

Every successful job returns one or more persisted artifacts, not just a text message.

Minimum fields:
- stable `artifact_id`, `project_id`, `job_id`
- `kind`, `mime_type`, `file_uri` within the app's managed storage
- `byte_size`, `sha256`, `created_at`
- `duration_ms`, `width`, `height`, `frame_rate`, `video_codec`, `audio_codec`, `sample_rate`, `channels` where relevant
- `engine_id`, `engine_version`, `provider_model` and configuration reference (never raw secrets)
- `parent_artifact_ids`, `source_asset_ids`, `prompt/settings reference`
- rights/licence/attribution record and any restrictions
- validation report and preview relationship

Files are first written to a temporary/quarantine location. They become accepted project artifacts only after hash and format validation. Failed outputs must not overwrite accepted versions.

## 5. Skill-to-real-engine mapping

| User-facing skill | Required real execution | Output proving it worked |
|---|---|---|
| Documentary Research | Live web/source retrieval plus claim-level evidence ledger | Source records, retrieved passages/URLs, dated claim ledger |
| Scriptwriter / Story Architect | Master Brain model with project research inputs | Versioned script, timing and claim references |
| Storyboard / Visual Director | Asset resolver + visual-generation adapter or licensed asset retrieval | Actual image/video assets plus shot manifest; prompt-only is text-only |
| AI Video Generator | Configured video-generation provider or user-hosted generation worker | Decodable moving video file, provider metadata and hash |
| Image Generator | Configured image model/worker | Actual image files, dimensions and hashes |
| Motion Graphics / Kinetic Typography | Renderer (e.g. deterministic SVG/Canvas/Remotion-like worker) | Timed alpha/video overlay or timeline composition and preview |
| 3D Environment / Animation | Blender or equivalent worker with saved scene and renderer | Editable scene/project plus rendered preview/video |
| Physics / Simulation | Real simulation engine on worker | Simulation cache/scene and rendered output |
| Sound Designer | Real multitrack audio graph and effects/mix engine | Separate narration/music/SFX stems and final mix WAV |
| Voice Director / Voiceover | Actual TTS/voice engine and voice profile | Playable WAV files, manifest and stable primary narrator identity |
| Professional Video Editor | Timeline engine and render worker | Editable timeline, preview MP4 and final MP4 |
| VFX / Compositing | Real compositor graph and effect nodes | Rendered composite and editable effect graph |
| Thumbnail Designer | Image-generation or graphics-rendering engine | Actual PNG/JPEG thumbnail files |
| Copyright Auditor | Asset provenance and licence policy checker | Asset-rights register, attribution and blocking report |
| Documentary QA | Independent source/media/audio/video validation | Reproducible QA report with evidence references |
| YouTube Analytics | Authenticated analytics connector | Real metrics with period, source and denominator; never invented |
| Project Archivist | Existing encrypted history/version store | Persisted versions, restore test and deletion audit |
| Workflow Orchestrator | Durable dependency-aware job scheduler | Job graph, actual task states, checkpoint and recovery log |

## 6. Current repository reality (baseline audit)

The current candidate code must be described honestly:

- `CreatorVoiceoverSkill` calls `AndroidPlatformNarrationEngine` and writes actual offline WAV narration chunks plus a manifest. This is a real media-producing adapter; the target device's voice quality and lifecycle still require physical-device verification.
- `research_verification` has a live Crossref/Europe PMC scholarly metadata connector. It is not a full general-web research and claim-verification engine.
- Most other specialist profiles are registered through `ModelAssistedSpecialistSkill`, whose code explicitly limits output to text/planning and disallows rendering, media inspection, FFmpeg, publishing or external tool execution.
- `AndroidCreatorVideoMediaProbe` inspects imported MP4 track metadata. It does not edit or render video.
- The existing workflow orchestrator validates dependencies and registration, but it does not by itself provide the missing media-generation/render engines.
- Therefore, AI video generation, 3D rendering, motion-graphics rendering, multitrack mixing, full NLE editing and VFX must remain **Planned / Needs setup** until real adapters and artifact tests exist.

Do not rename a text-only specialist as a professional production engine to make it look complete.

## 7. Remote worker and provider setup

Heavy video generation, 3D and VFX should run on an explicitly configured remote worker by default; the Android 6 GB RAM phone remains the controller and preview device.

Before activation, the owner must be able to see:
- provider/worker name, supported capability and model/version
- endpoint identity and TLS/authentication state
- free quota, credits, rate limits, estimated usage and any possible charge
- data-retention/training terms, output rights, watermark policy and region
- which project assets will leave the phone
- cancellation, timeout and cleanup policy

No provider credentials are hard-coded or committed. Store secrets in Android Keystore-backed storage on device or an appropriately secured worker secret store. Redact credentials from logs. Cloud upload and paid usage require explicit approval. A provider quota/plan must never be described as unlimited or permanently free.

A local worker may be offered only when device resource checks pass. The app must not attempt to load desktop GPU models into phone RAM.

## 8. End-to-end acceptance scenarios

### Scenario A — voiceover
Input: an approved narration script.  
Expected: actual WAV chunks and manifest, fixed primary narrator for the run, non-zero file size, correct language metadata and successful playback. Invalid/empty audio fails.

### Scenario B — AI video
Input: one approved shot prompt and any approved reference assets.  
Expected: provider health check, cost/quota and transfer disclosure, owner approval when needed, real moving video output, hash, decodable streams, dimensions/duration and preview. A text prompt alone is FAIL.

### Scenario C — motion graphics
Input: timed narration phrases and a style preset.  
Expected: rendered timed overlay with legible typography, correct alpha/timing and preview. A storyboard paragraph is not a rendered graphic.

### Scenario D — 3D
Input: scene specification, asset references and camera path.  
Expected: saved editable 3D project plus a rendered preview/video. A generated scene description is not a 3D environment.

### Scenario E — sound design
Input: narration stem, licensed music and SFX.  
Expected: separate stems, actual multitrack mix, measured loudness/peak, no clipping and sync check. A suggested music list is not a mix.

### Scenario F — final edit
Input: validated shots, audio stems, graphics and an editable timeline.  
Expected: owner preview, approval, 2K-or-lower final MP4, valid video/audio streams, duration and sync checks, QC report and delivery manifest.

### Scenario G — failure and recovery
Simulate unavailable worker, expired credential, quota exhaustion, timeout, corrupt output and app/worker restart. The job must fail/ pause truthfully, retain previous accepted artifacts, offer retry only when safe, and resume from a verified checkpoint.

## 9. Release acceptance gate

A skill is enabled for ordinary use only after:
1. A real adapter is registered in the production composition root.
2. Its requested capability health check passes.
3. Unit/contract tests cover valid, invalid, cancellation and failure paths.
4. An integration test produces a real artifact.
5. Independent validation checks the artifact and writes evidence.
6. The workflow orchestrator can consume its artifact output.
7. Privacy, licensing, quota and owner-approval behavior is tested.
8. The UI shows the true readiness state and lets the user preview the output.
9. The relevant Android 11 / target-device test passes for device-side behavior.

A planned capability may be visible in the catalogue, but it must be disabled with a truthful reason until all required gates pass. No mock output, placeholder file, fabricated progress, fake provider response or model self-rating may satisfy this contract.
