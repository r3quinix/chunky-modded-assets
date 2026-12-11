# Chunky Modded Assets — snapshot 495

**Validated block baseline:** 0.1.0 Test 1 (all ten live checks passed). **Validated armour baseline:** 0.1.3 Armour Test 3 (all seven live checks passed; 0.1.2 also passed all eleven). **Current experimental build:** 0.2.0 Mob Test 1.

Experimental independent Chunky plugin, targeting core `2.5.0-SNAPSHOT.495.g5acb6c2`. Reads static block models from locally supplied Minecraft mod JARs/ZIPs as data only; does not execute mod code. It is not a Fabric mod. Uses Chunky's BlockProvider, AbstractModelBlock and QuadModel APIs; the existing CPU and OpenCL renderers can consume these interfaces. No changes to the OpenCL plugin are required for this test.

## Install

1. Close Chunky. Keep the currently working OpenCL plugin installed.
2. Copy `chunky-modded-assets-0.2.0-snapshot495-mob-test1.jar` (or the validated 0.1.0 baseline if not testing armour) into the Chunky plugins directory and enable it in the launcher if required.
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

1. Remove the previous Modded Assets plugin from the active plugins folder. Install the current build, keeping OpenCL unchanged.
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

A model ID means `assets/<namespace>/geo/<path>.geo.json`; texture ID means `assets/<namespace>/textures/<path>.png`. Keys can be complete item IDs or set stems. This is a static, box-UV importer for the supported `biped*`/`armor*` bone hierarchy, not a universal GeckoLib implementation. UV and coordinate conversions, slim-player fit, mirror and pose fidelity require visual validation. No animations, trims, glint, dyes, arbitrary mob armour, per-face UV, or custom renderer execution yet. See below for the new limited standard humanoid equipment JSON support. Unknown bindings are not hidden. Full asset management/reporting and multipart block models remain planned.

### Armour build verification

`./test-armor.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]` uses the locally supplied Paladins JAR. With `USE_TEST_MATH_STUB=1`, the test uses small FastMath/FastUtil test-only substitutes and exercises native BVH leaf packing rather than the complete SAH_MA build (application dependencies unavailable). The test-only classes are never in the plugin. Observed: 24 pieces, 1,296 total triangles across the six sets, two model files, six texture objects, pose/offset tests, original gear retained, native player and stand primitive generation, mapping overrides, registered BVH method, 96 triangles packed for a single helmet and 203 ray hits. Farmer's Delight regressions: 95 priority variants passed; 472 total compiled; 111 plant hits / 114 misses. Build and JAR integrity passed. Owner verified the BVH selector, Paladin/Crusader and Priest/Prior geometry, armour stands, CPU/GPU consistency and no block regressions; textures/colours and player armour were partial, and pose fidelity remains untested. The exact visual issues need examples before changing Geo UVs or transforms.

## Experimental modern equipment and Elytra (0.1.2)

Alex's Mobs Continued `2.3.0-fabric+26.2` has 15 equipment definitions: 12 pieces use custom Java model layers, while centipede and emu leggings and crocodile chestplate use conventional humanoid equipment textures. `EquipmentArmor` supports single-layer non-dyeable equipment JSON by item/texture or conventional material-name matching. Item-to-material mappings are not universal; unmatched and ambiguous items retain native handling. `StaticLayer` decodes constant, straight-line `createArmorLayer` / `createLayer` bytecode from the original mod archive, with a bounded class-file reader and a small whitelist of model-builder operations. It does not load or run any mod class, and does not reproduce runtime animations or arbitrary renderer behavior. The Alex's Mobs adapter supplies class/slot bindings and default deformation values, not copied model geometry or textures. Unsupported bytecode fails closed and leaves native equipment handling intact. The original mod must be present locally.

- Custom models: fedora, frontier cap, moose headgear, sombrero, spiked turtle shell, froststalker helmet, novelty hat, roadrunner boots, flying fish boots, rocky chestplate, unsettling kimono, tarantula hawk elytra.
- Standard models: centipede leggings, emu leggings, crocodile chestplate.
- Vanilla `minecraft:elytra`: folded static two-wing model for player and armour stand chest slots. It looks for `assets/minecraft/textures/entity/equipment/wings/elytra.png`, then the legacy `assets/minecraft/textures/entity/elytra.png`, then the Chunky resource-pack loader. If unavailable, add the Minecraft client JAR or a resource ZIP containing the texture to the asset directory. No Mojang asset is bundled. The standard 64x32 UV layout is assumed (higher-resolution proportional textures supported). No flying/crouching animation, cape interaction or broken/dyed equipment rendering.
- For both types select `MODDED_ASSETS` as the BVH build method and reload the scene. Standard vanilla armour remains native. This release leaves the Geo geometry conversion and block model compilation unchanged.

Run `./test-equipment.sh CORE_JAR ASSET_DIRECTORY [CHUNKY_RUNTIME_CLASSPATH]`. With `USE_TEST_MATH_STUB=1`, the local tests compiled all 15 Alex's Mobs equipment pieces (808 native triangles), checked normals, UV bounds, actor wrapping and preservation of gear; the separate `./test-elytra.sh` suite uses a synthetic vanilla texture and checks 24 triangles, rear attachment, symmetry, pose, offset, actor dispatch and native BVH ray hits. Paladins regression: 24 pieces/1296 triangles, native leaf packing and 203 ray hits. Farmer's Delight regression: 95 priority variants passed; 111 plant ray hits, 114 misses. Test substitutes are not packaged. Actual vanilla Elytra texture loading, custom armour fit, UV orientation, player/stand pose fidelity and live CPU/GPU rendering of the new assets are pending. These are not claims of visual parity.

## Rogues & Warriors shared model bindings (0.1.3)

The upstream [Warrior renderer](https://github.com/ZsoltMolnarrr/Rogues/blob/55324475b476adfeeb462fb583f45d369d1732c8/common/src/main/java/net/rogues/client/armor/WarriorArmorRenderer.java) and [Rogue renderer](https://github.com/ZsoltMolnarrr/Rogues/blob/55324475b476adfeeb462fb583f45d369d1732c8/common/src/main/java/net/rogues/client/armor/RogueArmorRenderer.java) specify shared `warrior_armor` and `rogue_armor` Geo models with distinct textures. Built-in bindings now cover Warrior, Berserker, Netherite Berserker, Rogue, Assassin and Netherite Assassin (four slots each). User `armor-mappings.json` overrides retain precedence. Copy the original Rogues JAR into the asset directory, restart and reload with MODDED_ASSETS BVH selected. All 24 binding checks and prior regression suites passed; the exact installed Rogues archive was not supplied, so its geometry and visuals still require testing. All eleven owner acceptance checks for 0.1.2 passed. No new rendering or model parsing changes.

## Limits

No multipart, UV lock, custom loaders, dynamic models, block entities, animations, arbitrary tint providers, weighted coordinate randomization, glass-style translucency or PBR. `tintindex` uses generic grass tint as a heuristic; the tested Farmer's Delight explicit faces have no tint indices. Vanilla textures not bundled in the supplied archives cannot be resolved; add an appropriate Minecraft client/resource archive if needed. Cross-voxel elements can be clipped by Chunky's native intersection/traversal (some FD crop planes extend one pixel below the cell). Special mod fluid/waterlogging behavior is not reconstructed. Full cubes use local quads rather than opaque cube optimization. The 133 indexed IDs are not 133 supported blocks. Unsupported geometry deliberately falls back to the native unknown marker unless hiding is explicitly enabled. No dedicated management GUI in this release (armour uses the existing BVH selector).

## Build and test

Requires JDK 17+ and the exact core JAR. `./build.sh /path/to/chunky-core.jar /path/to/output.jar`. Tests: `./test.sh /path/to/core.jar /path/to/asset-dir '/path/to/chunky/libraries/*'`. If the real Commons Math3 dependency is unavailable, `USE_TEST_MATH_STUB=1 ./test.sh ...` runs the limited test-only substitute. Never distribute the stand-in. Tested using Farmer's Delight `26.2-3.6.28+refabricated` supplied locally. No mod assets, core, runtime libraries or Minecraft worlds are redistributed.

Observed: 133 blockstate IDs indexed; 472 variant keys compiled; 957 keys unsupported; 95 priority variants passed, zero failed. This is not a count of unique models or fully supported block IDs; multipart states are excluded from the per-variant count. Verified native BlockSpec dispatch, optional Air fallback, native cube and crossed-plane intersection (111 plant hits, 114 misses), alpha mask and finite nonzero quad areas. Subsequently the owner passed all ten live block acceptance checks, including CPU/GPU consistency, plants, crops, soil, transparency and vanilla regression checks. Additional mod JARs dynamically rendered most of their blocks and plants; unidentified question marks remain. Initial Paladins armour integration has had partial live validation as described above. The local tests used a FastMath stand-in solely because Commons Math3 was missing. 

GPL-3.0; see LICENSE. Chunky is developed by the Chunky project and contributors; Farmer's Delight, Paladins, Alex's Mobs Continued and their assets belong to their respective authors. Alex's Mobs Continued is LGPL-3.0 according to its supplied mod metadata; source: https://github.com/Codx-org/AlexsMobsContinued. No mod assets or class files are distributed. This plugin is independent and unofficial.


## 0.2.0 Mob Test 1 — opt-in static animals

Three adult Alex's Mobs animals: `alexsmobs:platypus`, `alexsmobs:raccoon`, `alexsmobs:grizzly_bear`. Uses the exact local Alex's Mobs archive (`2.3.0-fabric+26.2` tested). No mod code is executed. `CitadelModel` reads only a restricted straight-line constructor instruction subset, validates method/field owners and descriptors, interprets constant model-building calls as inert data, rejects unsupported instructions, cycles, and oversized geometry. Three explicit bindings select the original models and base textures. Ordinary static pose only; renderer scale 0.9/0.75/1 respectively; optional fedora, bear hat and microphone are excluded. No animation, juveniles (skipped), variants, eyes/honey/snow overlays, tamed accessories or passengers yet.

1. Install the current plugin and keep the original Alex's Mobs JAR in `modded-assets`.
2. Enable **only for a test copy of a scene**: add `-Dchunky.moddedAssets.mobs=true` to the launched Chunky application's JVM options. On Linux, `JAVA_TOOL_OPTIONS=-Dchunky.moddedAssets.mobs=true java -jar /path/to/ChunkyLauncher.jar --launcher` also propagates the property to child JVMs. Do not replace other existing Java options unintentionally.
3. Keep `MODDED_ASSETS` BVH selected for armour. Mob import itself uses the scene factory and native world BVH, not the armour wrapper. Check startup log for `Modded Assets: experimental static mob scene factory enabled (platypus, raccoon, grizzly bear)`. If another plugin already installed a custom scene factory or the render controller is initialized, mob integration refuses to replace it.
4. In Minecraft place adult test animals in selected chunks (use a safe enclosure for grizzlies); save the world, close the world or take a consistent saved copy. Open/reload the chunks in Chunky and check `Modded Assets: imported N static mobs` in the log. The importer reads `.Entities` with Chunky's native MCRegion reader for the selected dimension and loaded chunks only, including negative chunk coordinates. It does not write to the world. It filters child animals, out-of-range positions and duplicates, with a 10,000-animal cap.
5. Compare CPU and OpenCL render, facing/placement/scale and textures, plus ordinary blocks, armour and vanilla entities. Save under a new scene name, reopen without reloading chunks, and confirm same animals are present. Then reload twice; verify no duplicate animals. To update animal positions after in-game changes reload chunks. Start fresh renders after geometry changes, never mix old sample dumps with new geometry.
6. Rollback: remove the JVM property, or replace the plugin with validated 0.1.3. Use a backup of the pre-mob scene if needed. Saved custom data is stored in the scene JSON `additionalData` under `modded-assets:static-mobs-v1`; native entity JSON excludes the custom animal objects. Reopening requires the plugin, flag and original assets. Do not save over an important scene with missing assets or disabled import.

Implementation note: `MobScene` uses a plugin `SceneFactory`, the protected scene origin, native `MCRegion.getEntityTags`, and an isolated reflection hook into snapshot 495's private `Scene.entities` and `SceneEntities.entities` fields to copy/replace the world entity list (public collection is immutable). Native actors are preserved. After chunk load it rebuilds the native world BVH. Saved records are restored during `fromJson`, before the native octree/BVH load. No Chunky core binary or OpenCL modification. The scene factory, region scan, saved scene round-trip and CPU/OpenCL visuals have **not been live validated**. Full app dependencies unavailable in the build environment; tests validate NBT records and JSON record round trips, not a real world/scene round trip.

Host checks (`USE_TEST_MATH_STUB=1 ./test-mobs.sh CORE_JAR ASSET_DIRECTORY`): three actual model textures and geometry, 348 triangles (grizzly 132, platypus 96, raccoon 120), native BVH leaf pack and 1,077 ray hits, position/negative-chunk/height/age filters, yaw and scene offsets, deduplicated saved record round trip. Existing 95 FD priority variants, 24 Paladins pieces, 24 Rogues bindings, 15 Alex equipment pieces and synthetic Elytra suite also passed. Test-only FastMath/FastUtil classes never ship. Full SAH_MA, in-app chunk discovery, texture orientation/fit and scene reload pending. No assets redistributed.
