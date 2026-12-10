#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
core=$(realpath "${1:?Usage: test.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]}")
assets=$(realpath "${2:?Supply directory containing Farmers Delight JAR}")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
cp="$core${3:+:$3}"
if [[ ${USE_TEST_MATH_STUB:-0} == 1 ]]; then
  javac --release 17 -d "$work" test-only/org/apache/commons/math3/util/FastMath.java
  echo 'WARNING: test-only FastMath substitute enabled; not a full runtime test.'
fi
javac --release 17 -cp "$cp:$work" -d "$work" src/*.java
java -Djava.awt.headless=true -cp "$cp:$work" moddedassets.TestAssets "$assets"
