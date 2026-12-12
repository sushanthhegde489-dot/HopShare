@AGENTS.md

## Claude-specific
- Start from `docs/FILE_MAP.md`; read only the files it points to.
- Delegate bulk work (scaffolding, large test suites, whole-repo digests) to Antigravity with `agy-delegate --dir .`,
  then run `./gradlew testDebugUnitTest` yourself to verify.
