#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
core=$(realpath "${1:?Usage: test-armor.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]}")
assets=$(realpath "${2:?Supply directory containing the Paladins JAR}")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
cp="$core${3:+:$3}"
opts=()
if [[ ${USE_TEST_MATH_STUB:-0} == 1 ]]; then
  javac --release 17 -d "$work" $(find test-only -name '*.java')
  opts+=(-Dchunky.moddedAssets.testStubs=true)
  echo 'WARNING: test-only FastMath and FastUtil substitutes enabled; full SAH_MA integration not tested.'
fi
javac --release 17 -cp "$cp:$work" -d "$work" src/*.java
java -Djava.awt.headless=true "${opts[@]}" -cp "$cp:$work" moddedassets.TestGeoArmor "$assets"
