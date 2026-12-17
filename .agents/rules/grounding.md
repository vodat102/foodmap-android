# Grounding rules (no guessing, no drifting)

These rules keep the agent tied to what is actually in the repo and to the task it was given.
They apply to every coding agent on this repo.

## 1. Verify before you use
- Before calling a class, method, field, resource (`R.string.x`, `R.layout.x`) or DAO query,
  open the file and confirm it exists with that exact name and signature. Never invent one.
- Before using a library API, confirm the dependency is in `gradle/libs.versions.toml` and
  `app/build.gradle.kts`. If one is missing, say so and add it as an explicit step of the plan;
  do not write code against it as if it were there.
- Before reading a file, check that the path exists (e.g. `app/src/main/assets/` may not exist yet).
- Build settings come from the Gradle files, not from memory or docs. If a doc and the build disagree
  (e.g. Java level), report the mismatch instead of picking one silently.
- Unsure about an Android/AndroidX API or version? Say "not sure", then check (search the code,
  read the docs, or build). Do not present a guess as fact.

## 2. Stay on the task
- Do only what the current task / user story asks. Write the scope in one line at the start
  and re-read it before each step.
- No unrequested refactors, renames, reformatting, "while I'm here" fixes or extra features.
  If you notice something worth fixing, list it under "Ghi chú / việc phát sinh" in the summary.
- Touch only the files the plan names. Needing another file → say why before editing it.
- If the task conflicts with `AGENTS.md`, an ADR or `docs/product-spec.md`, stop and ask.
- If the request is ambiguous (which screen, which US-xxx, which behaviour), ask one short
  question instead of assuming.

## 3. Small steps, checked by the compiler
- Work in steps of at most a few files. After each step run
  `gradlew.bat assembleDebug` (and `gradlew.bat testDebugUnitTest` when logic changed).
- Fix build errors by reading the actual error message and the actual code, not by guessing.
  After two failed attempts on the same error, stop and report what you tried.
- Logic in `util/`, repositories and ViewModels gets a JUnit test in `app/src/test/`.

## 4. Report honestly
- Never say "done", "works" or "tested" unless the build/tests were actually run in this session
  and passed. Quote the result (BUILD SUCCESSFUL / failing test name).
- Clearly separate: what was run and verified, what was not run (e.g. needs emulator/device:
  camera, GPS, permissions), and what is assumed.
- Do not claim behaviour on a device you could not see; give the student the steps to check it.

## 5. Context hygiene
- Re-read a file before editing it if it may have changed; never edit from memory of an old read.
- Long session or a new feature → start from `docs/product-spec.md` + the relevant ADR again
  rather than relying on earlier conversation.
- Decisions made during the task go in the code, an ADR or the spec, not only in chat.
