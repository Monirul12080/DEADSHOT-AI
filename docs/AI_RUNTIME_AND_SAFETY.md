# DEADSHOT AI Runtime and Safety Contract

## Selected local model

- Model: Gemma 4 E2B IT, LiteRT-LM .litertlm bundle.
- Runtime: Google LiteRT-LM Android AAR 0.20.1; this format is not loaded through the legacy llama.cpp/GGUF path.
- Pinned file revision: ee5aff3ceb300961612fa38b314dd4ff8dfabea0.
- Expected size: 2,481,831,936 bytes.
- Expected SHA-256: 3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415.
- Download is on-demand into app-private storage; model weights are never bundled into the APK.
- The downloader resumes HTTP range downloads, verifies exact length and SHA-256, and keeps at least 1 GiB free after download.

## Target-device safeguards

Google AI Edge Gallery lists 8 GB device memory as the minimum recommendation for this Gemma 4 E2B bundle. The target Infinix HOT 11S has 6 GB RAM, so a successful load is not guaranteed.

- Never download or load automatically.
- Loading below the 8 GB recommendation requires a separate explicit experimental confirmation.
- A second available-RAM guard blocks loading below 2.2 GiB.
- Start with CPU backend and an 8,192-token KV-cache cap; do not assume Mali GPU support.
- Catch initialization/generation OOM, close the native runtime, and never retry in a loop.
- Physical-device inference and sustained thermal/memory testing remain mandatory before declaring the model production-ready.

## Thinking and response handling

- LiteRT-LM thinking is enabled with a bounded token budget.
- The private thought channel is never rendered or spoken. Only the model's final text response is passed to the chat UI.
- Chat's thinking orb is a status animation, not a display of the model's private reasoning.

## Backend skill tools

- Skills remain backend-only and are registered through the central SkillRegistry.
- LiteRT-LM tool calling is configured with automaticToolCalling = false.
- The model may inspect registered skill IDs and propose one narrow task; a proposal is not an execution.
- The app validates that the skill is registered, constructs a bounded BrainTask, and sends it to the existing TaskOrchestrator.
- Every model-proposed task is placed in a visible owner-approval queue. The skill runs only after the owner taps APPROVE; DECLINE discards it.
- Invalid tools, unknown skill IDs, malformed action kinds, overlong instructions, and expired approvals fail closed.
- No model prompt or tool argument can mark itself owner-approved.
- The current registered implementation is only the read-only local capability-catalogue lookup. The selected Gemma 4 model revision explicitly advertises supports_function_calling and supports_thinking metadata. Phone control, publishing, file mutation, messaging, and creator production skills must be registered and independently tested before they can run.

## Voice

- Speech input starts only after the user taps MIC and grants Android RECORD_AUDIO permission.
- Recognition uses the Android speech-recognition service selected on the device; service availability, offline behavior, and audio privacy vary by implementation.
- Speech output uses the installed Android TextToSpeech voice. A channel-wide custom narrator voice is not yet integrated.
- Voice input never sends a message automatically; the recognized text appears in the composer for owner review.

## Current readiness gates

A CI build is necessary but not sufficient. The release checklist still requires:
1. CI unit tests and APK assembly on the exact latest branch head.
2. Installation and smoke tests on Android 11 / 6 GB RAM.
3. Gemma download, SHA verification, load/unload, and short-prompt benchmark.
4. Repeated generation, memory pressure, background/foreground and thermal tests.
5. Voice permission denial/grant, Bengali/English recognition, and TTS playback tests.
6. Approval/decline tests proving no registered skill runs before approval.
