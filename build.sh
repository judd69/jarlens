#!/usr/bin/env bash
# JarLens build: compile with plain javac, package a zero-dependency jar,
# run the JUnit 5 test suite, and regenerate the docs/ sample report.
set -euo pipefail
cd "$(dirname "$0")"

JUNIT_VERSION="1.11.4"
LIB_DIR="lib"
BUILD_DIR="build"
JAR="$BUILD_DIR/jarlens.jar"

echo "==> Fetching test dependencies"
./tools/fetch-test-deps.sh "$JUNIT_VERSION" "$LIB_DIR"

echo "==> Compiling main sources"
rm -rf "$BUILD_DIR/classes" "$BUILD_DIR/test-classes"
mkdir -p "$BUILD_DIR/classes" "$BUILD_DIR/test-classes"
find src/main/java -name '*.java' > "$BUILD_DIR/main-sources.txt"
javac -d "$BUILD_DIR/classes" @"$BUILD_DIR/main-sources.txt"

echo "==> Packaging $JAR"
jar --create --file "$JAR" --main-class dev.jarlens.JarLens -C "$BUILD_DIR/classes" .

echo "==> Compiling tests"
JUNIT_JAR=$(ls "$LIB_DIR"/junit-platform-console-standalone-*.jar 2>/dev/null | head -n 1 || true)
if [ -z "$JUNIT_JAR" ]; then
  echo "!! JUnit jar not found in $LIB_DIR — skipping tests (run tools/fetch-test-deps.sh with network access)"
else
  find src/test/java -name '*.java' > "$BUILD_DIR/test-sources.txt"
  javac -cp "$BUILD_DIR/classes:$JUNIT_JAR" -d "$BUILD_DIR/test-classes" @"$BUILD_DIR/test-sources.txt"
  echo "==> Running tests"
  java -jar "$JUNIT_JAR" \
    --class-path "$BUILD_DIR/classes:$BUILD_DIR/test-classes" \
    --scan-class-path \
    --details=tree \
    --fail-if-no-tests
fi

echo "==> Regenerating docs sample report (JarLens analyzing itself)"
if [ -d docs ]; then
  java -jar "$JAR" "$JAR" --format html --output-dir "$BUILD_DIR" --quiet
  cp "$BUILD_DIR/jarlens-lens-report.html" docs/report.html
  echo "    docs/report.html updated"
fi

echo "==> Done: $JAR"
