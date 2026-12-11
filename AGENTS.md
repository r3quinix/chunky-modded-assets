# Agent guide — Chunky Modded Assets

Target Chunky snapshot 495, separate from the stable OpenCL plugin. Use asset-only imports (never run mod code). Preserve vanilla providers and the default unknown marker for failures. Do not commit or redistribute third-party mod JARs, worlds, credentials or private paths. Keep the first scope plants and simple static blocks; defer Macaw furniture, block entities and dynamic models. Test Farmer's Delight variants against the exact original JAR and real Chunky APIs, plus CPU and GPU live visual checks. Distinguish compiled geometry tests from actual renderer validation. Keep raw textures alpha cutout for this version. Future work: deterministic asset precedence, better vanilla parent parity, accurate tint rules, multipart/uvlock, model diagnostics and GUI. If modifying the user's existing OpenCL fork, commit directly to main unless requested otherwise; do not mix companion source into upstream renderer implementation without a deliberate decision. Preserve GPL and attribution. No upstream publishing without explicit request.


## Current workflow and baseline

- Commit directly to `main` in `r3quinix/chunky-modded-assets` unless the owner specifically requests another workflow. Keep small, reversible commits and never publish upstream without permission.
- 0.1.0 block importer was live validated (10/10), including Farmer’s Delight crops and CPU/OpenCL agreement. The owner subsequently added several mods and most static blocks/plants loaded dynamically. Preserve that generic path and do not hardcode mod geometry.
- 0.1.1 Armour Test 1 is experimental. `GeoArmor` indexes Geo JSON and full-size PNGs, maps equipment IDs to resource bindings (six Paladins aliases plus convention and optional armor-mappings.json), converts into native Box/TexturedTriangle geometry and registers opt-in `MODDED_ASSETS` BVH builder. Delegate is native SAH_MA so OpenCL receives BinaryBVH. The actor wrapper never mutates live gear. Select method in Advanced and reload chunks.
- Test 24 Paladins pieces and live CPU/GPU player + stand renders, vanilla and block regressions. Do not claim full native builder integration based on test-only dependency stubs. The local tests exercise real leaf packing; full SAH_MA and UI are pending.
- Next: fix armour UV/pose/orientation based on live tests; then dynamic asset management and scene diagnostic reporting, general equipment JSON/standard humanoid armour, multipart/uvlock, and further generic Geo compatibility. Defer animation, trims, custom NPCs, complex furniture until requested.

## 0.1.2 follow-up

- 0.1.1 armour live results: geometry for both Paladins model families, stands, CPU/GPU consistency, vanilla and modded blocks passed; textures and player armour partial, poses not tested. Do not assume UV/fit parity.
- `Elytra.java` provides experimental static vanilla wings through the existing opt-in BVH adapter, using the local modern/legacy texture or Chunky resource-pack loader. Tests use a synthetic texture, not actual Mojang art. Actual in-app texture loading, resting pose/fit, and CPU/GPU visuals need owner testing. Flight animation and player-specific cape textures are not implemented.
- Alex's Mobs JAR was mentioned but not supplied in the feedback turn. Inspect the exact JAR before making compatibility claims; prefer generic equipment JSON/texture layer support, and isolated adapters only for Java-defined geometry. Continue direct-to-main commits.
