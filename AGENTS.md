# Agent guide — Chunky Modded Assets

Target Chunky snapshot 495, separate from the stable OpenCL plugin. Use asset-only imports (never run mod code). Preserve vanilla providers and the default unknown marker for failures. Do not commit or redistribute third-party mod JARs, worlds, credentials or private paths. Keep the first scope plants and simple static blocks; defer Macaw furniture, block entities and dynamic models. Test Farmer's Delight variants against the exact original JAR and real Chunky APIs, plus CPU and GPU live visual checks. Distinguish compiled geometry tests from actual renderer validation. Keep raw textures alpha cutout for this version. Future work: deterministic asset precedence, better vanilla parent parity, accurate tint rules, multipart/uvlock, model diagnostics and GUI. If modifying the user's existing OpenCL fork, commit directly to main unless requested otherwise; do not mix companion source into upstream renderer implementation without a deliberate decision. Preserve GPL and attribution. No upstream publishing without explicit request.


## Current workflow and baseline

- Commit directly to `main` in `r3quinix/chunky-modded-assets` unless the owner specifically requests another workflow. Keep small, reversible commits and never publish upstream without permission.
- 0.1.0 block importer was live validated (10/10), including Farmer’s Delight crops and CPU/OpenCL agreement. The owner subsequently added several mods and most static blocks/plants loaded dynamically. Preserve that generic path and do not hardcode mod geometry.
- 0.1.1 Armour Test 1 is experimental. `GeoArmor` indexes Geo JSON and full-size PNGs, maps equipment IDs to resource bindings (six Paladins aliases plus convention and optional armor-mappings.json), converts into native Box/TexturedTriangle geometry and registers opt-in `MODDED_ASSETS` BVH builder. Delegate is native SAH_MA so OpenCL receives BinaryBVH. The actor wrapper never mutates live gear. Select method in Advanced and reload chunks.
- Test 24 Paladins pieces and live CPU/GPU player + stand renders, vanilla and block regressions. Do not claim full native builder integration based on test-only dependency stubs. The local tests exercise real leaf packing; full SAH_MA and UI are pending.
- Next: fix armour UV/pose/orientation based on live tests; then dynamic asset management and scene diagnostic reporting, general equipment JSON/standard humanoid armour, multipart/uvlock, and further generic Geo compatibility. Defer animation, trims, custom NPCs, complex furniture until requested.

## 0.1.2 Armour Test 2

- Owner validated initial Paladins geometry, stands and CPU/GPU consistency; textures/colours and player armour partial, pose untested. Request specific screenshots or item/slot details for any remaining discrepancies, rather than guessing at global UV fixes.
- `EquipmentArmor` resolves single-layer non-dyeable modern equipment JSON, the known Alex's Mobs Java layer models and vanilla Elytra. `StaticLayer` is a restricted straight-line constant model decoder; never load or execute mod bytecode, add arbitrary invocation or reflection, or distribute mod assets. Fail closed on unsupported opcodes or model-builder calls. Keep the original Geo path unchanged and test it.
- Test with original Alex's Mobs 2.3.0, Paladins and Farmer's Delight JARs locally. 15 Alex pieces / 808 triangles, 24 Paladins pieces / 1296 triangles and 95 FD priority variants passed host tests. `Elytra.java` retains the previous 0.1.2 Elytra Test 1 resource-pack loader and static wing geometry; `test-elytra.sh` uses a synthetic texture only; verify actual texture path and live rendering. Full application/runtime tests remain outstanding.
- Keep current priorities: dynamic asset management/reporting, improve generic equipment matching, correct visual discrepancies using examples, then broader static model formats. Furniture, animation and custom NPCs deferred.

## 0.1.3 Armour Test 3

- All eleven 0.1.2 owner live checks passed. Use 0.1.2 as validated rollback baseline.
- Owner reports `rogues:netherite_berserker_armor_head` absent despite correct tag and MODDED_ASSETS BVH. Upstream Rogues renderer source at commit 55324475b476adfeeb462fb583f45d369d1732c8 confirms warrior and rogue shared meshes. Add six aliases, preserve user overrides and original geometry. Exact installed Rogues JAR not supplied; 24 binding checks and prior regression tests passed, actual Rogues geometry/visual tests pending. Avoid broad model inference where multiple meshes are possible. Next: generic shared-model discovery/diagnostics and asset management UI.
