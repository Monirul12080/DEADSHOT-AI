# DEADSHOT AI Runtime and Safety Contract

## Two-model design

### Qwen3.5-2B — Master Brain
- Quantization: Q4_K_M GGUF.
- Source: `SoAIHQ/Qwen3.5-2B-GGUF@377fa65bb36aa83414de1ab3b40f6f15b0324cdc`.
- SHA-256: `a8b50de00b780c0f3c16f07cb041a1ecd678b6e22fd8cde91e57fe4b5031523b`.
- License: Apache-2.0; the APK bundle includes the Apache 2.0 licence text and source attribution.
- This is the only local provider registered as the primary Master Brain. It handles Bengali-first interaction and local reasoning.

### LFM3-Omni-2B — Multimodal Specialist
- Quantization: Q4_K_M GGUF plus its required `mmproj-LFM3-Omni-2B-Q4_K_M.gguf` projector.
- Source revision: `LiquidAI/LFM3-Omni-2B-GGUF@d508b88f08a5b4286f2d2805a6a8d69a0ff44c72`.
- Model SHA-256: `9f8d30e9d4fd7a9349d586e077988229b3ca0a0e4ad730897563d1eccc9893e2`.
- Projector SHA-256: `0a746c0794782a16d4456b230c2a0b5888a2d94a6677211edbed7d7a4177a39a`.
- The projector contains the model's vision/audio encoders and speech-generation pathway. It is bundled alongside the GGUF.
- License: LFM Open License v1.0. The APK includes the original license. Redistribution must include the license and preserve notices. Commercial use is subject to the license's $10,000,000 annual-revenue threshold; legal use must be reviewed against the exact licence terms.
- The model card lists English, Arabic, Chinese, French, German, Italian, Japanese, Korean, Portuguese, Spanish, Vietnamese, Thai, Indonesian, Hindi, Russian and Polish for text, and a separate speech-locale list. Bengali is not listed; use Qwen for Bengali-first tasks.

## APK packaging and model storage

- The CI model-bundler streams all three GGUF payloads to `app/src/main/assets/models`, checks pinned SHA-256 values and writes a manifest. GGUF entries are packaged without recompression.
- Both model families and the LFM3 projector are contained in one APK build. The combined payload is approximately 2.7 GB before APK/native-code overhead; Android packaging, signing, direct sideload installation and Play distribution must be validated separately.
- The source-audit artifact deliberately excludes the large `assets/models` payload to avoid creating a second multi-gigabyte archive.
- The user selects which model to extract from the APK. Only that selected model is copied into app-private storage, and at least 1 GiB of free storage is preserved.
- Only one large model is loaded at a time. Qwen remains the Master Brain; LFM3 is a secondary model and does not replace Qwen in chat routing.

## Android inference and multimodal state

- Qwen3.5 and LFM3 use the pinned llama.cpp JNI build on CPU as the baseline. The app's default native context is 2,048 tokens; the much larger context values in model cards are not enabled in this mobile build.
- The Android native build now includes llama.cpp `libmtmd` with video decoding disabled. A JNI adapter initializes the LFM3 projector and accepts a single image or audio file (WAV/MP3/FLAC) as multimodal input, returning bounded text.
- The current LFM3 Android bridge does not yet implement video-with-sound decoding, realtime/full-duplex speech, or conversion of generated LFM3 audio tokens into playable PCM/WAV. Chat speech output remains the installed Android TextToSpeech service; input recognition remains the selected Android speech-recognition service.
- The LFM3 UI labels its current model load as a text-only smoke test until image/audio adapter tests on Android pass. It does not advertise unavailable video or speech synthesis.
- GPU acceleration is disabled until a capability probe and stable benchmark demonstrate support on the target Mali-G52.

## Target-device safeguards

The target device is an Android 11 Infinix HOT 11S with 6 GB RAM, Helio G88 and Mali-G52 MC2. Full compatibility is not established without physical-device testing.

- No model downloads or loads automatically; the owner must select Extract and Load.
- The runtime checks available RAM before native allocation; the UI estimates memory using both LFM3 GGUF and projector sizes.
- If native load or generation fails, return a recoverable error and release the runtime. Never retry in an OOM loop.
- Only one large model can be active at a time. LFM3 media operations are owner-triggered, bounded to 100 MB per input, and support image/audio only.
- Do not infer GPU support, thermal stability, 32K context availability, or sustained generation speed from desktop/server benchmarks.

## Master Brain and skill execution

- Qwen3.5 is first in model routing and is the only local provider allowed to mark the Master Brain as ready.
- LFM3 is a multimodal specialist invoked only by the explicit media workflow; it does not become the Master Brain.
- Skills remain backend-only in the central SkillRegistry. The only registered capability at this stage is the read-only local knowledge catalogue lookup.
- No device action, file modification, messaging, payment, publishing or channel management is performed by an LLM response alone. Owner approval and an independently registered tool adapter are required.
- Model weights are not being trained by adding skills. Any future fine-tuning is a separate training task and requires a suitable dataset, compute budget and evaluation.

## Remaining release gates

1. CI Kotlin and C++ compilation, unit tests, debug APK assembly and signing/ZIP verification on the exact current branch head.
2. APK inspection confirming the three GGUF entries, two license files and manifest are present with expected sizes/checksums.
3. Install the full multi-gigabyte APK on Android 11 / 6 GB Infinix HOT 11S and verify install success and storage usage.
4. Qwen load/unload, Bengali and English prompt tests, response quality, context limits, repeated inference and OOM recovery.
5. LFM3 load, image question answering, WAV/MP3/FLAC transcription/understanding, multimodal memory pressure and correct model cleanup.
6. Separate implementation and tests for LFM3 speech generation and video-with-sound support before those capabilities are enabled in UI.
7. Microphone permission grant/denial, selected Android ASR service offline behavior, and Android TTS playback tests.
8. Thermal and foreground/background stress tests on the physical target phone.

Passing CI is not proof of target-phone compatibility. Do not remove the experimental labels until every relevant device test passes.