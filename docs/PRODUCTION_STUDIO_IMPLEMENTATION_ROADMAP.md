# Superseded: Autonomous Film Studio Production Roadmap

**Status:** Retired as the target architecture on 2026-12-19.  
**Replacement:** [DEADSHOT Motion Studio — Local Documentary Engine Plan](DEADSHOT_MOTION_STUDIO_LOCAL_ENGINE_PLAN.md)

The former roadmap proposed nine separate production engines and relied on remote/hosted workers for heavy video generation, 3D and VFX. That design no longer matches the owner's confirmed product decision:

- one Android APK and one local Master Brain;
- local-only production engines and rendering;
- free-first dependencies;
- Android 11 / ARM64 / 6 GB RAM / 128 GB / no-root target;
- no mandatory remote worker, cloud inference, paid provider, desktop runtime or separate helper app;
- preview and owner approval before final render;
- 2K maximum output.

Do not implement the old nine-engine topology. Use the replacement Motion Studio plan as the single source of truth for future production-engine architecture.

This retirement is architectural/documentary only. The audited repository has no complete old video-generation or motion-rendering engine to uninstall. Preserve the existing Master Brain, offline narration, research connector, project history, packaging code, media probe and useful text/planning specialists. Do not delete those working foundations as part of this design change.

PR #17's Android 11 physical-device acceptance gate in Issue #18 remains in force. This documentation change does not authorize bypassing that gate, merging a Draft PR or claiming device verification.
