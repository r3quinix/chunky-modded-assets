#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
core=$(realpath "${1:?Usage: build.sh CORE_JAR OUTPUT_JAR}")
out=$(realpath -m "${2:?Usage: build.sh CORE_JAR OUTPUT_JAR}")
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
javac --release 17 -cp "$core" -d "$work" src/Assets.java src/ModdedAssets.java src/GeoArmor.java src/EquipmentArmor.java src/StaticLayer.java src/Elytra.java src/CitadelModel.java src/MobAssets.java src/MobScene.java
jar --create --file "$out" -C "$work" . -C . plugin.json -C . LICENSE
