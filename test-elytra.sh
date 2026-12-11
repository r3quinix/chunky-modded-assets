#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
core=$(realpath "${1:?Usage: test-elytra.sh CORE_JAR [CHUNKY_RUNTIME_CLASSPATH]}")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
cp="$core${2:+:$2}"
if [[ ${USE_TEST_MATH_STUB:-0} == 1 ]]; then
  javac --release 17 -d "$work" $(find test-only -name '*.java')
  echo 'WARNING: test-only FastMath/FastUtil substitutes; native leaf packing, not full SAH_MA.'
fi
javac --release 17 -cp "$cp:$work" -d "$work" src/*.java
java -Djava.awt.headless=true -cp "$cp:$work" moddedassets.TestElytra
