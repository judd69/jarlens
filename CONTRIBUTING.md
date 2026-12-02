# Contributing to JarLens

Thanks for helping make JarLens better. This guide covers the only workflow
you need: build, test, and open a pull request.

## What JarLens is

A zero-dependency Java CLI that X-rays fat jars, wars and ears — per-package
size breakdown, nested-archive inventory, and duplicate-class detection —
with interactive HTML, JSON, and console text reports. The shipped
`jarlens.jar` is built with plain `javac`; there is no Maven or Gradle, on
purpose.

## Prerequisites

- **Java 21+** (JDK, not just a JRE — you need `javac` and `jar`).
- Bash (the build script is `build.sh`).
- Network access the first time you run the tests, so the JUnit 5 jar can be
  downloaded. After that the tests run fully offline.

## Build, test, package

```bash
./build.sh
```

That one command does everything:

1. Fetches the JUnit 5 platform console-standalone jar (1.11.4) into `lib/`
   via `tools/fetch-test-deps.sh`. `lib/` is gitignored — it is a
   test-only dependency and never ships in `jarlens.jar`.
2. Compiles `src/main/java` with `javac` into `build/classes`.
3. Packages `build/jarlens.jar` (main class `dev.jarlens.JarLens`).
4. Compiles the tests in `src/test/java` and runs the suite (22 tests).
   If the JUnit jar is missing and cannot be downloaded, the build prints a
   warning and skips the tests instead of failing — but a PR must include a
   green test run, so make sure the download works before submitting.
5. Regenerates `docs/report.html` by running JarLens on its own jar, so the
   sample report on the GitHub Pages site always matches the current code.

Try it out after building:

```bash
java -jar build/jarlens.jar build/jarlens.jar
```

## Project layout

```
src/main/java/dev/jarlens/
  JarLens.java                  CLI entry point & argument parsing
  analyze/JarAnalyzer.java      core analysis engine
  model/                        AnalysisReport, PackageNode, DuplicateClass, ...
  report/                       HtmlReport, JsonReport, TextReport (+ tiny JSON writer)
  util/Format.java              byte formatting helpers
src/test/java/dev/jarlens/
  JarLensCliTest.java           CLI parsing tests
  ReportTest.java               report rendering tests
  TestJars.java                 synthetic fat-jar fixtures shared by tests
  analyze/JarAnalyzerTest.java  engine tests (synthetic fat jars)
tools/fetch-test-deps.sh        downloads the JUnit 5 standalone jar (test-only)
docs/                           GitHub Pages site + sample report (JarLens on itself)
```

## How contributions should look

- **Keep the zero-dependency rule.** The shipped jar must stay buildable
  with plain `javac` and the JDK alone. New runtime dependencies are not
  accepted; test-only dependencies need a good reason and a discussion first.
- **Add or update a test with every behaviour change.** Tests live in
  `src/test/java/dev/jarlens/` and mirror the main source layout —
  `analyze/JarAnalyzerTest.java` covers the engine, `ReportTest.java` the
  report renderers, `JarLensCliTest.java` the CLI. `TestJars.java` builds
  the synthetic fat jars the tests analyse, so extend it rather than
  checking in binary fixtures.
- **Know the analysis rules before touching the engine.** Multi-release
  versioned classes under `META-INF/versions/` are folded into their base
  package for sizes but excluded from duplicate detection (they are
  expected, not a shading smell). `BOOT-INF/classes` and `WEB-INF/classes`
  roots are normalised away. Class copies are compared by SHA-256 and
  reported as `IDENTICAL` vs `DIFFERS`.
- **Do not hand-edit `docs/report.html`.** It is build output, regenerated
  by `./build.sh` on every run. If your change alters the report, the
  regenerated file is part of your PR.
- **Do not commit `build/` or `lib/`.** Both are gitignored build/test
  artefacts.

## Pull request checklist

1. Fork the repo and work on a branch off `main`.
2. Run `./build.sh` and confirm all 22 tests pass.
3. Keep the change focused — one fix or feature per PR, with tests.
4. Describe what changed and why in the PR body, including a before/after
   example (a sample jar and its report output) when the change affects
   analysis or reports.

## Reporting issues

Open an issue with the jar type you analysed (jar/war/ear), the command you
ran, the output or report section that looks wrong, and — if you can share
it — a minimal jar that reproduces the problem. Synthetic jars built the
way `TestJars.java` builds them are ideal.

## License

MIT — do what you want, just don't blame us when your jar is 90% Jackson.

© 2026 Jude Davies
