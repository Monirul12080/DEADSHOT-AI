# DEADSHOT Local Audio Intelligence — Implementation Notes

## Goal
Phone-hosted, offline-first audio processing for Android 11 / ARM64, with one shared microphone capture service and independent local processors.

## Current implementation in this branch
- Keeps the existing Sherpa-ONNX dependency and Whisper Tiny INT8 offline ASR implementation.
- Declares the Android microphone foreground-service permissions and a non-exported microphone service.
- Adds `DeadshotAudioCaptureService`: owner-started, 16 kHz mono PCM, 100 ms frames, visible persistent notification, no raw-audio file storage and no network calls.
- Adds `AudioFrameBus` so KWS, audio tagging, VAD and future processors can subscribe to one microphone stream without opening competing AudioRecord instances.
- Adds a simple energy gate for initial voice activity gating. It is explicitly not advertised as a full VAD model.
- Does not silently start microphone capture on boot or from the background.

## Still required before calling the four capabilities operational
1. Wire a user-visible start/stop control into the app and request RECORD_AUDIO at runtime.
2. Add a pinned Sherpa-ONNX KWS model (exact upstream revision, file sizes and SHA-256) and implement its streaming keyword spotter adapter for the phrase “Deadshot”.
3. Add a pinned Sherpa-ONNX Audio Tagging model and streaming/window adapter; evaluate knock, dog bark, horn, alarm, siren and glass-break on real recordings.
4. Refactor Whisper ASR to consume captured utterances from the shared frame stream rather than opening its own AudioRecord when Always-Ready mode is active.
5. Add real VAD (Silero or supported Sherpa VAD) only if the energy gate is insufficient in device tests.
6. Add speaker/language/audio context analysis incrementally; speaker identity must be opt-in and local.
7. Validate on the target Infinix HOT 11S: Android 11 background limits, screen-off behavior, battery drain, thermal behavior, RAM and false wake rate.

## Resource policy
- Never load Whisper, KWS and Audio Tagging models simultaneously by default.
- Keep KWS as the low-footprint resident model; load ASR on wake and release it after the session.
- Environmental monitoring is opt-in and should be duty-cycled.
- Keep PCM transient in memory only; store event metadata only when the owner enables history.
- Model downloads must be on-demand, resumable, SHA-256 verified, and protected by free-space checks.

## Acceptance gates
- No microphone access before explicit permission and owner action.
- Exactly one microphone capture owner.
- No raw audio uploaded or persisted by default.
- Wake phrase false-trigger and missed-trigger rates measured in quiet, normal and noisy environments.
- Environmental event precision/recall measured with a labeled local test set.
- Build, unit tests and physical-device tests must pass before merging to main.
