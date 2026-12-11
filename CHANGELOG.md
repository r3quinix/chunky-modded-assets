# Changelog

## 0.2.1 — Mob Test 3 (experimental)
- Add 20 adult Alex’s Mobs static models, retaining original three. Constant Citadel limb rotations and single body root supported; fixed default textures/scale; no animation or positioning UI.
- Farmer’s Delight cutting board explicit geometry works without missing thin_block parent; generic static multipart model composition supports rope fence, nested conditions and per-part rotations. No UV lock.
- Host tests: 23 animal meshes, 2936 triangles, 8296 native BVH ray hits; 4 board orientations and 16 fence states/directions; all prior block/armour/Elytra regressions passed. Live application/visual validation pending. No OpenCL or core changes.

## 0.2.0 — Mob Test 2 (owner validated)
- Fix immutable native NBT request sets, log first exception stack and report scan progress. Reproduced failure and passed actual core parser regression.
- Pair with OpenCL 0.4.1 Mob Compatibility Test 1 for inherited scene field lookup. Test 1 failed live (no mobs, 143 region errors, GPU manager exception, preview stalls); existing geometry and block/armour/Elytra suites passed. Owner subsequently passed all fourteen live checks with the paired OpenCL build, including both previews, world discovery, three animals, save/reopen, reload deduplication, armour/blocks and OIDN. No obvious issues reported.

## 0.2.0 — Mob Test 1 (experimental)
- Opt-in static adult platypus, raccoon and grizzly bear from original Alex’s Mobs Citadel constructors and textures; restricted static decoder only.
- Snapshot-specific scene factory, native selected-chunk entity-region read, isolated world-entity-list hook, native BVH rebuild and dedicated scene additional-data records. No core or GPU renderer changes.
- Host tests: 348 native triangles, 1,077 native leaf ray hits, NBT/JSON records, offsets, yaw and filtering. All prior regression suites passed. Full live scene/region loading, rendering and save/reopen remain untested.

## 0.1.3 — Armour Test 3 (owner validated)
- Add six Rogues & Warriors shared Geo model bindings: Warrior/Berserker/Netherite Berserker use warrior_armor; Rogue/Assassin/Netherite Assassin use rogue_armor. Each uses its own texture. Confirmed upstream renderer mapping at ZsoltMolnarrr/Rogues commit 55324475b476adfeeb462fb583f45d369d1732c8.
- 24 binding tests passed; exact installed Rogues JAR not supplied for host tests. Owner subsequently passed all seven live checks, including geometry/fit and CPU/GPU consistency. Existing regression tests passed. No changes to geometry conversion or renderer.
- Owner passed all eleven 0.1.2 live acceptance checks, including both Elytra types, Alex’s Mobs armour, textures, fit, stands, CPU/GPU consistency and existing Paladins/blocks.

## 0.1.2 — Armour Test 2 (experimental)
- Limited modern equipment JSON support for standard humanoid layers.
- Restricted static Java model decoder and Alex's Mobs equipment bindings; 15 items generated 808 native triangles without executing mod code.
- Retain the preceding 0.1.2 Elytra Test 1 static vanilla wing geometry/resource-pack loader and regression tests, and add Tarantula Hawk Elytra geometry. Vanilla texture test is synthetic; real asset loading and appearance pending.
- Retain existing Geo and block render paths. Paladins 24-piece and Farmer's Delight 95-variant regression tests passed. Initial live Paladins test: geometry/stands/CPU-GPU passed, player and texture fidelity partial, pose not tested.

## 0.1.1 — Armour Test 1 (experimental)
- Index static Geo model JSON; use original PNG textures as data.
- Paladins six armour sets (24 pieces), convention-based discovery and optional `armor-mappings.json` binding overrides.
- Opt-in MODDED_ASSETS BVH method delegates to native SAH_MA and supplies native textured armour triangles for players and armour stands. No Chunky core or OpenCL modifications.
- Tests: all 24 pieces, 1,296 triangles, native player and stand primitives, pose/offset and mapping checks, native BVH leaf packing/intersection, block regression tests. Live full BVH and CPU/GPU visual testing pending.

## 0.1.0 — Test 1 (validated block baseline)
- Generic blockstate, parent model, texture and static quad importer; variants, rotations, cutout alpha and optional Air fallback.
- Farmer's Delight: 95 priority variants passed, all ten owner live acceptance checks passed. Other mod archives dynamically render most static blocks and plants. Some unknown models remain.
