# Changelog

## 0.1.2 Elytra Test 1 (experimental)

Static vanilla elytra geometry for equipped players/stands through the existing opt-in BVH adapter. Reads modern or legacy local texture paths; original Geo armour/block logic retained. 0.1.1 live testing passed geometry, stands, CPU/GPU consistency and blocks; textures and player fit partial. Alex's Mobs armour pending supplied JAR.

## 0.1.1 — Armour Test 1 (experimental)
- Index static Geo model JSON; use original PNG textures as data.
- Paladins six armour sets (24 pieces), convention-based discovery and optional `armor-mappings.json` binding overrides.
- Opt-in MODDED_ASSETS BVH method delegates to native SAH_MA and supplies native textured armour triangles for players and armour stands. No Chunky core or OpenCL modifications.
- Tests: all 24 pieces, 1,296 triangles, native player and stand primitives, pose/offset and mapping checks, native BVH leaf packing/intersection, block regression tests. Live full BVH and CPU/GPU visual testing pending.

## 0.1.0 — Test 1 (validated block baseline)
- Generic blockstate, parent model, texture and static quad importer; variants, rotations, cutout alpha and optional Air fallback.
- Farmer's Delight: 95 priority variants passed, all ten owner live acceptance checks passed. Other mod archives dynamically render most static blocks and plants. Some unknown models remain.
