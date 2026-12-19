# DEADSHOT AI implementation status

Status is based on source inspection and GitHub Actions evidence, not roadmap labels alone.
Last reviewed: 2026-12-19.

## Partial work completed in this integration

- Android CI detects compileSdk, minSdk, targetSdk, optional Build Tools, NDK and CMake versions from the imported Gradle project and installs only the declared components.
- CI checks that the native CMake Android platform agrees with minSdk.
- CI checks the launcher activity and protected AccessibilityService declaration, and validates the service XML.
- The Creator Delivery Packager accepts only real, already-rendered media, requires one MP4 documentary, exactly three MP4 Shorts, one UTF-8 metadata TXT and either three or five image thumbnails. It validates MP4 signatures, media compatibility, 2K dimensions, archive entries, entry lengths and the generated ZIP checksum.
- Packaging uses an attempt-specific temporary file so it cannot delete an unrelated owner file named `<archive>.part`.
- Creator History uses unique atomic-write temporary files and refuses to overwrite an existing encrypted record if it cannot authenticate/decrypt it; regression tests cover both cases.
- The exact selected Logo #4 and Orb #10 resources are restored and protected by CI asset/reference tests.
- Visual selection audit: Background #6 is the dark blue-violet technology chamber with a luminous holographic Earth/globe above a circular projection platform. Home Screen UI #6 is a separate portrait mock-up featuring a hooded sentinel before a moonlit blue-violet landscape, with Orb #10 and bottom navigation. The two selections were previously conflated in the manifest; they are now recorded separately.
- The identified selection board provides only a small composite thumbnail for Background #6, not a standalone high-resolution wallpaper asset. The background is therefore still not packaged or displayed. Exact integration remains pending locating the original asset; do not use the full-screen UI mock-up as wallpaper or fabricate a Canvas approximation.
- Creator History encrypts project records and snapshots, bounds retained projects/versions, and provides save, archive, restore, soft delete, permanent delete and version restore. It stores text workflow artefacts, not rendered video assets.
- Creator Studio now writes each completed/blocked/failed/approval-pending workflow step into the encrypted project record, so History retains the latest completed checkpoint if the app process is interrupted. Automatic workflow resumption and durable background execution are still not implemented.

## Screen vision integration readiness — 2026-12-19

- The source now includes the owner-consented one-shot MediaProjection foreground service and Security preview/discard/action UI.
- Local Qwen image inference is wired through the pinned llama.cpp `mtmd` path and a separate Q8_0 projector with a fixed SHA-256; projector download, resume, verification and load state remain on-device.
- Qwen Cloud is optional. Credentials are encrypted with Android Keystore; workspace, region and model are validated. AUTO image requests stay local, CLOUD_ONLY requires a separate user action and personal-data opt-in, and confidential data is blocked.
- Privacy-routing and screen-vision provider unit tests are present. Android CI and physical Android 11 / Infinix HOT 11S checks are still required for this combined Audio + Vision branch.
- No continuous/background screen capture or automatic cloud upload is implemented.

## Audio integration readiness — 2026-12-19

- The shared audio path is present in source: the owner-started microphone foreground service publishes one 16 kHz mono stream to AudioFrameBus; DeadshotRuntime supplies the service's AudioIntelligenceSessionFactory; the factory constructs the coordinator and routes post-wake Whisper transcripts and opted-in AudioSet events to the Master Brain.
- Chat observes AudioUiStateStore through Compose state. Security observes the same microphone recorder state through AudioCaptureController.activeState, so the UI is based on recorder activation rather than a screen-local "start requested" flag.
- The service remains owner-started, foreground-notified and permission-gated. It does not auto-start at boot and does not persist raw PCM.
- The upstream KWS sample keyword list is not proof that the configured phrase is "DEADSHOT". CI now downloads the checksum-pinned model archive, extracts only its bpe.model and tokens.txt, uses pinned SentencePiece tooling to generate the exact BPE phrase, and packages only the small keyword text plus a provenance manifest. The tokenizer model itself is not bundled into the APK.
- At install time the app verifies the archive hash, token-file hash, generated keyword-file hash, BPE vocabulary membership, and exact agreement between the manifest's original DEADSHOT phrase, its BPE piece list and the keyword file before atomically replacing the upstream sample keyword file. Existing verified model packs can receive the generated phrase without redownloading model weights. The KWS factory remains disabled unless these checks pass.
- The processor uses KeywordSpotter.createStream() so the validated keyword file is used. It does not pass plain "deadshot" as an inline override because Sherpa's inline keyword format also expects tokenized text. CI generation and structural checks do not replace real positive/negative phrase tests or device-level false-accept evaluation.
- Silero VAD is now an optional pinned model pack with an on-demand installer and SHA-256 revalidation. When installed, the shared-stream command transcriber uses Silero segments before Whisper; otherwise the existing energy/silence gate remains active. A 20-second command timeout returns the coordinator to wake listening. Positive/negative voice tests and target-device validation are still required.
- The AudioSet installer and processor exist, but environmental monitoring still depends on the service factory/session prerequisites and owner opt-in. No detection precision/recall or target-device resource claims are made yet.

## Voice-to-Phone Control integration — 2026-12-19

- The post-wake voice transcript path now checks an exact English/Bengali allowlist for BACK, HOME, RECENTS, NOTIFICATIONS, QUICK_SETTINGS and owner-requested screen inspection.
- Allowlisted navigation commands call only the existing no-root Accessibility global actions, and only while the owner-enabled Accessibility service is connected.
- Screen inspection reads only the current foreground accessibility tree after an exact post-wake request. Its text is submitted to the local provider with CONFIDENTIAL sensitivity; it is not sent through the optional cloud route.
- Unlisted, multi-action and destructive phrases are not executed by this command path; they continue to the normal conversational Master Brain.
- Parser regression tests cover supported phrases and rejection of unlisted/destructive phrases. CI and physical Android 11 target-device testing are still required; this integration is not yet release-verified.

## Implemented but not yet proven on the target phone

- Local Qwen llama.cpp runtime, resumable model download and SHA-256 verification.
- Offline Whisper Tiny ASR download/verification and utterance recording; concurrent model downloads are serialized and HTTP Range resume metadata is checked against the pinned file size.
- Android AccessibilityService declaration and owner-controlled service settings.
- Encrypted project history and native Android UI.
- Native arm64-v8a packaging and compact TTS model asset delivery.

CI success is not physical-device validation. Installation, permission flows, thermal behaviour, memory headroom and OEM-specific Accessibility compatibility remain unverified on the Infinix HOT 11S / Android 11.

## Text/planning adapters versus production engines

The backend specialist catalogue and orchestration protocol do not by themselves provide media production. Fourteen specialists are registered as bounded model-assisted text/planning adapters. The research specialist is separately marked as an integrated-but-not-device-verified connector: it retrieves public bibliographic metadata from Crossref and Europe PMC only; it is not general-web research and does not independently verify every source claim.

The following remain production integrations until the corresponding engine exists and passes tests: native Bengali/English TTS, voice-profile selection and direction, audio mixing/mastering, timeline generation, motion-graphics rendering, FFmpeg/Remotion export, visual coverage and narration-sync analysis, asset licensing verification, YouTube analytics access, competitor monitoring and publishing/channel-management connectors.

The final ZIP packager does not render videos. It only packages verified inputs once all requested assets already exist.

## Remaining release gates

1. Merge the reconciled CI and integration changes only after current-head CI passes.
2. Run the full Android unit tests, native build, APK asset/hash verification and inspect the resulting APK payload.
3. Install on the physical Android 11 target phone and verify app launch, accessibility permission, storage use and memory behaviour.
4. Test on-device Qwen load/unload, Bengali/English prompts, interruption recovery and OOM handling.
5. Test Whisper download resume, integrity, microphone grant/denial, Bengali/English transcription and cleanup.
6. Implement and validate native TTS adapters; bundled TTS model files are not an active engine by themselves.
7. Build real narration, music/SFX, timeline, motion graphics, preview, QC and render engines.
8. Add general web/source verification, asset-rights checks, channel analytics and other provider connections with clear consent and provenance.
9. Validate the complete creator pipeline end-to-end and verify the exact final ZIP contents on-device.

No feature is release-complete solely because a profile, prompt, checklist or placeholder adapter exists.
