# HF AI Studio integration
Branch: feat/ai-studio-integration. Base: 54a7a51. Runner: Windows JDK 21, Gradle qa. Delivery: ask-on-risk.

## Specs
- S1: “Identify the closest source revision to the exported archive using file comparisons.”
- S2: “Move or restrict synthetic demo functionality to the dedicated isolated QA build.” “Add automated negative tests.”
- S3: “Malformed input such as 1,2,3 must not silently become 123.” “Implement strict, consistent financial input parsing.” “Do not introduce unapproved business restrictions.”
- S4: “Preserve the current verified production toolchain unless a separately reviewed dependency change is necessary.” “Remove unnecessary Gemini capability configuration from the integrated project.”
- S5: “Preserve role-based access and existing navigation routes.” “Do not replace functional native screens with mockups.”
- S6: “Recover the latest v2.7–v3.0 backend and Android development.” “Do not send genuine customer communications during testing.”
- S7: “Run heavy workloads sequentially.” “Never run instrumentation on the physical Huawei.” “Do not automatically merge, deploy or install.”

## Tasks
- T1 S1 — archive comparison and base (inline, evidence captured).
- T2 S2 — isolation (inline implementation after delegated read-only map; independent verifier required).
- T3 S3–S4 — validation and metadata (inline; financial regression proof required).
- T4 S5 — selective native UI integration and rendering QA.
- T5 S6 — ERP provenance and contract reconciliation (delegated read-only map; outstanding).
- T6 S7 — QA, report and release/PR gates.

## Log
L1: HF REMOVALS — GOOGLE AI STUDIO IMPORT AND CODEX INTEGRATION. Preserve newer work; isolate QA; verify before release.
2026-12-06: Unpacked 171 files / 119 Kotlin in sibling review directory. Five refs tied (150 exact / 17 changed / 4 additions each), including remote main b7b9976. Integration worktree branches from its descendant 54a7a51 (v2.7.0/code 12). Broken backend worktree Git pointers; do not overwrite existing trees.
2026-12-06: Confirmed raw money reinterpretation RED (266 tests, one new failure). Final suite 269/269 and lintQa pass. QA and QA instrumentation APK assembly passed; package targets verified. Rejected booking limits and toolchain changes; removed Gemini flag. QA transport guards and parser passed targeted independent source recheck; end-to-end isolation and ERP remain separate gates.
2026-12-06: Final verification passed 269 QA JVM/Robolectric tests, 48 hf_test instrumentation tests, lintQa and both QA assemblies. Release Kotlin compiles and javap proves preview unavailable. Captured 27 synthetic theme/width screenshots plus installed QA sign-in and dashboard. Backend provenance and production release remain unresolved; no remote write.
