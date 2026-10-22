# JarLens 🔍

**See where your jar's megabytes go.** A zero-dependency Java CLI that X-rays fat jars, wars and ears: per-package size breakdown, nested-archive inventory, and duplicate-class detection across bundled jars — with a self-contained interactive HTML report.

Ever opened a 180 MB `app.jar` and wondered what's actually inside? JarLens answers in seconds: which packages eat the megabytes, which libraries got bundled twice, and whether those duplicate classes are byte-identical (safe) or conflicting versions (a shading smell).

## Features

- **Package size breakdown** — uncompressed/compressed sizes, class and resource counts per package; `BOOT-INF/classes` and `WEB-INF/classes` roots are normalized away, multi-release (`META-INF/versions/`) variants fold into their base package.
- **Duplicate-class detection** — finds the same class in multiple nested jars, compares SHA-256 hashes, and reports wasted bytes. Flags `IDENTICAL` vs `DIFFERS` copies.
- **Nested archive inventory** — every bundled jar/war/ear (including jar-in-jar), with entry/class counts.
- **Three report formats** — interactive self-contained HTML (drill-down treemap, sortable tables, duplicate explorer), machine-readable JSON, and a console text summary with ASCII bars.
- **Zero dependencies** — the shipped `jarlens.jar` is built with plain `javac`; only the JDK is needed. (JUnit 5 is used for tests only and is fetched on demand.)

## Quick start

Requires Java 21+.

```bash
./build.sh                      # compile, test, package -> build/jarlens.jar
java -jar build/jarlens.jar app.jar
```

This prints a console summary and writes `app-lens-report.html` next to it. Open the HTML file in a browser for the full interactive report (treemap + sortable tables + duplicate explorer).

## Usage

```
jarlens <file.jar|file.war|file.ear> [options]

Options:
  -o, --output-dir <dir>   where to write reports (default: current directory)
  -f, --format <fmt>       html, json, text, or all (comma-separated, default: html)
  --top <n>                rows shown in the text report (default: 15)
  -q, --quiet              only write report files, no console summary
  -h, --help               show help
  -V, --version            show version
```

Examples:

```bash
java -jar jarlens.jar service.jar -f all -o ./reports
java -jar jarlens.jar app.war --format json --top 25
```

## Example output

```
JarLens report: service.jar (48.2 MB on disk)
================================================================
Entries: 12,408 (9,872 classes, 2,536 resources)   Packages: 612   Nested jars: 87
Uncompressed: 52.6 MB   Compressed: 48.2 MB   Ratio: 92%

Top packages by size:
  com.fasterxml.jackson.databind            4.2 MB  ############################
  org.apache.tomcat.util                    2.8 MB  ##################
  com.google.common.collect                 2.1 MB  ##############

Duplicate classes: 14 (wasting 3.8 MB)
  com.google.common.base.Preconditions          3 copies  [DIFFERS]
  org.apache.commons.logging.LogFactory         2 copies  [IDENTICAL]
```

## How it works

1. Streams the archive with `java.util.zip` — top-level entries via `ZipFile`, nested jars via `ZipInputStream` (recurses into jar-in-jar).
2. Class entries are hashed (SHA-256) and indexed by fully-qualified name per archive unit; resources are bucketed by directory.
3. Sizes roll up a package tree; duplicates are detected across archive units; everything renders to HTML/JSON/text.

Multi-release versioned classes are excluded from duplicate detection (they're expected), but still counted in package sizes.

## Project layout

```
src/main/java/dev/jarlens/
  JarLens.java            CLI entry point & argument parsing
  analyze/JarAnalyzer.java core analysis engine
  model/                  AnalysisReport, PackageNode, DuplicateClass, ...
  report/                 HtmlReport, JsonReport, TextReport (+ tiny JSON writer)
  util/Format.java        byte formatting helpers
src/test/java/dev/jarlens/
  analyze/JarAnalyzerTest.java  engine tests (synthetic fat jars)
  ReportTest.java               report rendering tests
  JarLensCliTest.java           CLI parsing tests
tools/fetch-test-deps.sh  downloads JUnit 5 standalone jar (test-only)
docs/                     GitHub Pages site + sample report (JarLens on itself)
```

## Building & testing

```bash
./build.sh
```

- Compiles with `javac` (no Maven/Gradle — on purpose).
- Downloads JUnit 5 platform console-standalone into `lib/` (gitignored) and runs 22 tests.
- Regenerates `docs/report.html` by running JarLens on its own jar.

## License

MIT — do what you want, just don't blame me when your jar is 90% Jackson.
