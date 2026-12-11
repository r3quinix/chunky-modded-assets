#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
core=$(realpath "${1:?Usage: test-equipment.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]}")
assets=$(realpath "${2:?Supply directory containing Alexs Mobs JAR}")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
cp="$core${3:+:$3}"
if [[ ${USE_TEST_MATH_STUB:-0} == 1 ]]; then
  javac --release 17 -d "$work" $(find test-only -name '*.java')
  echo 'WARNING: test-only FastMath/FastUtil substitutes enabled; not a full runtime test.'
fi
javac --release 17 -cp "$cp:$work" -d "$work" src/*.java
java -Djava.awt.headless=true -cp "$cp:$work" moddedassets.TestEquipmentArmor "$assets"
