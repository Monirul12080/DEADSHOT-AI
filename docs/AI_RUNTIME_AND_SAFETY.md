# DEADSHOT AI Runtime and Safety Contract

## Selected Master Brain

- Model: Qwen3.5-2B, Q4_K_M GGUF.
- Runtime: the app's existing Android llama.cpp JNI engine; the pinned llama.cpp source revision already includes the Qwen3.5 `qwen35` architecture.
- Model revision: `SoAIHQ/Qwen3.5-2B-GGUF@377fa65bb36aa83414de1ab3b40f6f15b0324cdc`.
- Expected model SHA-256: `a8b50de00b780c0f3c16f07cb041a1ecd678b6e22fd8cde91e57fe4b5031523b`.
- The approximately 1.31 GB Q4_K_M model is downloaded only after an owner action, stored in app-private storage, and verified before loading. It is intentionally not bundled in the APK.
- The downloader preserves partial files for HTTP Range resume, rejects malformed GGUF files, verifies SHA-256, and keeps at least 1 GiB free.
- The runtime starts with the CPU backend. GPU acceleration is not enabled until it has been independently validated on the target Mali-G52 GPU.

## Target-device safeguards

The target device is an Android 11 Infinix HOT 11S with 6 GB RAM. Model loading must be treated as experimental until a physical-device test is completed.

- Never download or load the language model automatically.
- Require a live free-RAM check before native allocation. Block loading when the conservative memory threshold is not met.
- Keep the context and output budgets bounded for the mobile device; do not infer the runtime context from the model card's native maximum.
- On allocation or inference failure, close native resources and return a recoverable error. Never retry in an OOM loop.
- Observe memory pressure and thermal conditions before enabling larger context, extra threads, vision or audio sidecars.
- Physical-device inference, memory-pressure and sustained-thermal testing remain mandatory before production readiness.

## Speech model assets bundled with the APK

The build workflow fetches pinned public model assets at build time and inserts them into `app/src/main/assets/tts`. The user does not need to download these small speech assets after installing an APK built by that workflow.

- tiny-swara INT8: Bengali, two fixed voices (BF/BM), Apache-2.0 model metadata. The ONNX model SHA-256 is pinned in the asset bundler. Its text frontend depends on Bengali phonemization through eSpeak NG; the native Android phonemizer and ONNX inference adapter are not yet activated.
- Mithi Tiny: Bengali and English among 11 supported languages, two fixed voices, Apache-2.0. The APK bundle contains its published weights and compressed ONNX browser-demo assets. The published ONNX folder is explicitly documented as browser-demo files; a native Android inference adapter is still required.
- The signed APK asset manifest records each bundled file's size and SHA-256. `BundledTtsAssets` can materialize and verify an asset before a future native runtime uses it.
- Asset presence is not treated as speech-engine readiness. Until the native adapters and device tests pass, chat voice output remains the Android TextToSpeech service and voice recognition remains the selected Android speech-recognition service. Their offline availability depends on the device's installed services.
- Keep upstream licence files, model credits and source revisions with redistributed assets. eSpeak NG is a separate GPL-3.0 component and must be included with its corresponding source/compliance obligations if it is later linked into DEADSHOT.

## Master Brain and skill execution

- Qwen3.5-2B is the primary local provider and precedes the optional online provider in routing.
- The Master Brain, backend SkillRegistry, orchestrator and approval boundary are separate components.
- No new specialist skills are introduced in this foundation step. The existing read-only local knowledge lookup remains the only registered skill.
- A text response from Qwen is not an executed action. No generated response can approve itself, call a device action, or bypass the owner-approval boundary.
- Future skills must be added only after the owner supplies the skill scope; each skill needs a bounded input/output contract, explicit permission class, failure path, tests and rollback plan.

## Current readiness gates

A passing CI build is necessary but not sufficient. Release checks still require:

1. CI source validation, unit tests and APK assembly on the exact branch head.
2. APK inspection proving that both TTS packs and their manifest are present.
3. Installation and smoke tests on the exact Android 11 / 6 GB device.
4. Qwen download, SHA verification, load/unload, Bengali/English prompts and bounded generation benchmark.
5. Memory pressure, repeated generation, background/foreground and thermal tests.
6. Native tiny-swara phonemizer/ONNX integration and Mithi native runtime integration tests before either is displayed as an active offline TTS engine.
7. Microphone permission grant/denial, offline ASR availability and local/system TTS playback tests.

## Scope of this foundation

This step changes the local Master Brain foundation and bundles compact speech-model assets. It does not add the future specialist skill catalogue, train Qwen weights, or claim that Android voice features are fully offline today. Skill development begins only after the owner provides the requested skill list.
