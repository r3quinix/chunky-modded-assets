# Chunky Modded Assets 0.1.0 — Test 1

Experimental independent Chunky plugin, targeting core `2.5.0-SNAPSHOT.495.g5acb6c2`. Reads static block models from locally supplied Minecraft mod JARs/ZIPs as data only; does not execute mod code. It is not a Fabric mod. Uses Chunky's BlockProvider, AbstractModelBlock and QuadModel APIs; the existing CPU and OpenCL renderers can consume these interfaces. No changes to the OpenCL plugin are required for this test.

## Install

1. Close Chunky. Keep the currently working OpenCL plugin installed.
2. Copy `chunky-modded-assets-0.1.0-snapshot495-test1.jar` into the Chunky plugins directory and enable it in the launcher if required.
3. Create `modded-assets` inside the active Chunky settings directory (normally `~/.chunky/modded-assets/`). Copy the original Farmer's Delight mod JAR into that directory. Do NOT put the Minecraft mod JAR in Chunky's plugins directory.
4. Restart Chunky. Look for `Chunky Modded Assets: indexed 133 block IDs ...` when only the tested Farmer's Delight archive is supplied.
5. Load the scene again. If an existing scene still shows question marks, reload its chunks or create a fresh scene from the world. Start a fresh render, not a resumed sample dump. Compare CPU and OpenCL.

To add more assets, copy other JARs or ZIPs into that directory and restart. The directory is scanned non-recursively, in filename order; later archives win on duplicate asset paths. Vanilla block IDs are not overridden. The optional JVM property `-Dchunky.moddedAssets=/path/to/assets` changes the directory. `-Dchunky.moddedAssets.hideUnsupported=true` replaces indexed mod IDs whose selected models cannot be imported with Air; default is false (keep Chunky's unknown marker). It does not hide blocks whose asset archives are absent, and it does not change OpenCL's handling of the core Hide unknown blocks setting. Unsupported IDs are logged once per run. Remove the plugin and reload chunks to roll back.

## Supported

- Variant conditions such as age, half, axis, ropelogged, supporting; deterministic first entry in weighted arrays.
- Parent inheritance, recursive texture references; model JSON elements, explicit and default UVs, face rotations, element rotations/rescale and blockstate quarter-turns.
- Built-in approximations of common vanilla parent templates (cross, crop, cube_all, cube_bottom_top, cube, cube_column, cube_column_horizontal, orientable); actual vanilla templates are preferred if available in a supplied archive.
- PNG textures; binary alpha cutouts. Vertically stacked square animation textures use their first frame. Model cache is keyed by block ID and selected variant; texture cache by texture ID.
- Static models for Farmer's Delight crops, wild crops, mushrooms, sandy shrub, soil/farmland, compost, crates and bales; other simple models are best effort.

## Limits

No multipart, UV lock, custom loaders, dynamic models, block entities, animations, arbitrary tint providers, weighted coordinate randomization, glass-style translucency or PBR. `tintindex` uses generic grass tint as a heuristic; the tested Farmer's Delight explicit faces have no tint indices. Vanilla textures not bundled in the supplied archives cannot be resolved; add an appropriate Minecraft client/resource archive if needed. Cross-voxel elements can be clipped by Chunky's native intersection/traversal (some FD crop planes extend one pixel below the cell). Special mod fluid/waterlogging behavior is not reconstructed. Full cubes use local quads rather than opaque cube optimization. The 133 indexed IDs are not 133 supported blocks. Unsupported geometry deliberately falls back to the native unknown marker unless hiding is explicitly enabled. No GUI in this release.

## Build and test

Requires JDK 17+ and the exact core JAR. `./build.sh /path/to/chunky-core.jar /path/to/output.jar`. Tests: `./test.sh /path/to/core.jar /path/to/asset-dir '/path/to/chunky/libraries/*'`. If the real Commons Math3 dependency is unavailable, `USE_TEST_MATH_STUB=1 ./test.sh ...` runs the limited test-only substitute. Never distribute the stand-in. Tested using Farmer's Delight `26.2-3.6.28+refabricated` supplied locally. No mod assets, core, runtime libraries or Minecraft worlds are redistributed.

Observed: 133 blockstate IDs indexed; 472 variant keys compiled; 957 keys unsupported; 95 priority variants passed, zero failed. This is not a count of unique models or fully supported block IDs; multipart states are excluded from the per-variant count. Verified native BlockSpec dispatch, optional Air fallback, native cube and crossed-plane intersection (111 plant hits, 114 misses), alpha mask and finite nonzero quad areas. Real GPU execution, GUI registration, in-world model appearance, orientations and texture atlas upload remain unverified. The local tests used a FastMath stand-in solely because Commons Math3 was missing. See `test-output.txt`.

GPL-3.0; see LICENSE. Chunky is developed by the Chunky project and contributors; Farmer's Delight and its assets belong to their respective authors. This plugin is independent and unofficial.
