# Chunky Modded Assets — snapshot 495

**Validated block baseline:** 0.1.0 Test 1 (all ten live checks passed). **Current experimental build:** 0.1.2 Elytra Test 1.

Experimental independent Chunky plugin, targeting core `2.5.0-SNAPSHOT.495.g5acb6c2`. Reads static block models from locally supplied Minecraft mod JARs/ZIPs as data only; does not execute mod code. It is not a Fabric mod. Uses Chunky's BlockProvider, AbstractModelBlock and QuadModel APIs; the existing CPU and OpenCL renderers can consume these interfaces. No changes to the OpenCL plugin are required for this test.

## Install

1. Close Chunky. Keep the currently working OpenCL plugin installed.
2. Copy `chunky-modded-assets-0.1.2-snapshot495-elytra-test1.jar` (or the validated 0.1.0 baseline if not testing armour) into the Chunky plugins directory and enable it in the launcher if required.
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

## Experimental Geo armour (0.1.1)

Paladins 3.1.3.003+26.2 uses two static Bedrock-style `geo/*.geo.json` models and six `textures/armor/*.png` images, not vanilla humanoid equipment JSON. This release parses the models, hierarchy, box UVs, static cube/bone rotations, inflate and mirror flags; the six set-to-model bindings follow the mod's declared Java renderer bindings. It does not execute that code. No armour geometry or texture is hardcoded or redistributed. The importer resolves equipped items on existing Chunky player entities and armour stands, creates a temporary actor for the native skin/vanilla geometry without duplicating imported gear, and adds native TexturedTriangles. Unrecognised items retain native handling. The player/stand source data are unchanged.

### Enable armour

1. Remove the previous Modded Assets plugin from the active plugins folder. Install 0.1.1, keeping OpenCL unchanged.
2. Copy the original Paladins JAR into the existing modded-assets directory beside the other mods, then restart Chunky.
3. In **Advanced → BVH build method**, select `MODDED_ASSETS`. Reload scene/chunks so the entity BVH is rebuilt. This wraps Chunky's standard SAH_MA builder and returns its native BinaryBVH, which OpenCL exports. The block importer does not depend on this selection. For rollback choose `SAH_MA` and reload. When opening saved scenes check the setting again.
4. Compare a player and armour stand with a full set and individual pieces, both CPU and GPU. Verify colours, cutouts, pose, shoulder/limb fit, and that vanilla gear and plants are unaffected. Saved player gear IDs and scene-loaded stands are the input; arbitrary modded NPC models are not added by this release.

Included Paladins sets: paladin_armor, crusader_armor, netherite_crusader_armor, priest_robe, prior_robe, netherite_prior_robe (head/chest/legs/feet). The importer also tries same-stem models and textures for conventional `_head`, `_chest`, `_legs`, `_feet`, `_helmet`, `_chestplate`, `_leggings`, `_boots` suffixes. For other compatible Geo sets with different resource names, optionally place an `armor-mappings.json` object in the asset directory, e.g.:

```json
{
  "example:guard_armor": {
    "model": "example:guard_armor_geo",
    "texture": "example:armor/guard_armor"
  }
}
```

A model ID means `assets/<namespace>/geo/<path>.geo.json`; texture ID means `assets/<namespace>/textures/<path>.png`. Keys can be complete item IDs or set stems. This is a static, box-UV importer for the supported `biped*`/`armor*` bone hierarchy, not a universal GeckoLib implementation. UV and coordinate conversions, slim-player fit, mirror and pose fidelity require visual validation. No animations, trims, glint, dyes, standard humanoid equipment JSON, arbitrary mob armour, per-face UV, or custom renderer execution yet. Unknown bindings are not hidden. Full asset management/reporting and multipart block models remain planned.

### Armour build verification

`./test-armor.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]` uses the locally supplied Paladins JAR. With `USE_TEST_MATH_STUB=1`, the test uses small FastMath/FastUtil test-only substitutes and exercises native BVH leaf packing rather than the complete SAH_MA build (application dependencies unavailable). The test-only classes are never in the plugin. Observed: 24 pieces, 1,296 total triangles across the six sets, two model files, six texture objects, pose/offset tests, original gear retained, native player and stand primitive generation, mapping overrides, registered BVH method, 96 triangles packed for a single helmet and 203 ray hits. Farmer's Delight regressions: 95 priority variants passed; 472 total compiled; 111 plant hits / 114 misses. Build and JAR integrity passed. Full SAH_MA construction, in-world item capture, texture orientation, and live CPU/GPU execution remain unvalidated for armour.

## Limits

No multipart, UV lock, custom loaders, dynamic models, block entities, animations, arbitrary tint providers, weighted coordinate randomization, glass-style translucency or PBR. `tintindex` uses generic grass tint as a heuristic; the tested Farmer's Delight explicit faces have no tint indices. Vanilla textures not bundled in the supplied archives cannot be resolved; add an appropriate Minecraft client/resource archive if needed. Cross-voxel elements can be clipped by Chunky's native intersection/traversal (some FD crop planes extend one pixel below the cell). Special mod fluid/waterlogging behavior is not reconstructed. Full cubes use local quads rather than opaque cube optimization. The 133 indexed IDs are not 133 supported blocks. Unsupported geometry deliberately falls back to the native unknown marker unless hiding is explicitly enabled. No dedicated management GUI in this release (armour uses the existing BVH selector).

## Build and test

Requires JDK 17+ and the exact core JAR. `./build.sh /path/to/chunky-core.jar /path/to/output.jar`. Tests: `./test.sh /path/to/core.jar /path/to/asset-dir '/path/to/chunky/libraries/*'`. If the real Commons Math3 dependency is unavailable, `USE_TEST_MATH_STUB=1 ./test.sh ...` runs the limited test-only substitute. Never distribute the stand-in. Tested using Farmer's Delight `26.2-3.6.28+refabricated` supplied locally. No mod assets, core, runtime libraries or Minecraft worlds are redistributed.

Observed: 133 blockstate IDs indexed; 472 variant keys compiled; 957 keys unsupported; 95 priority variants passed, zero failed. This is not a count of unique models or fully supported block IDs; multipart states are excluded from the per-variant count. Verified native BlockSpec dispatch, optional Air fallback, native cube and crossed-plane intersection (111 plant hits, 114 misses), alpha mask and finite nonzero quad areas. Subsequently the owner passed all ten live block acceptance checks, including CPU/GPU consistency, plants, crops, soil, transparency and vanilla regression checks. Additional mod JARs dynamically rendered most of their blocks and plants; unidentified question marks remain. Armour integration has not yet had live scene validation. The local tests used a FastMath stand-in solely because Commons Math3 was missing. 

GPL-3.0; see LICENSE. Chunky is developed by the Chunky project and contributors; Farmer's Delight and its assets belong to their respective authors. This plugin is independent and unofficial.

## 0.1.2 Elytra Test 1

User acceptance of 0.1.1: Paladins/Crusader and Priest/Prior geometry, armour stands, CPU/GPU consistency and existing blocks passed. Player armour and texture colours/orientation were partial; poses were not tested. The owner also reported missing Alex's Mobs armour (JAR not received at this stage) and vanilla elytra.

Snapshot 495 explicitly skips `minecraft:elytra` when constructing native chest armour. This add-on now creates two static mirrored textured wing boxes for actors wearing that item in the chest slot. Select `MODDED_ASSETS` as the BVH method and reload/rebuild actors, as for Geo armour. The model uses a simplified resting pose, follows chest and overall actor poses, and does not animate flight or retrieve player cape textures.

Texture lookup uses the original locally supplied Minecraft assets or Chunky's loaded resource packs: `assets/minecraft/textures/entity/equipment/wings/elytra.png` (current) or `assets/minecraft/textures/entity/elytra.png` (legacy). No Minecraft texture is distributed. If missing, load the vanilla client resource pack or supply the client JAR in the asset directory and restart. Missing textures leave native handling intact with a log warning. The locally indexed texture takes precedence over the active resource packs; restart after changing assets.

`./test-elytra.sh CORE_JAR [CHUNKY_RUNTIME_CLASSPATH]` generates a synthetic 64x32 texture and checks non-square texture preservation, two native boxes/24 triangles, UV bounds, symmetry, behind-torso placement, scene offsets, actor dispatch, gear preservation, chest pose and native BVH leaf packing (266 ray hits). With `USE_TEST_MATH_STUB=1` it uses the existing test-only dependencies. The real Minecraft texture, full application resource-pack loading, exact fit and live CPU/GPU visuals remain unverified. Existing Paladins tests (24 pieces, 1296 triangles) and Farmer's Delight priority tests (95/95) passed again. No changes to existing Geo UV conversions or block importer.

Next: inspect the exact Alex's Mobs JAR and identify its item/equipment model format; do not claim support before testing. Obtain screenshots or exact item IDs/actor models for the remaining Paladins visual issues.
