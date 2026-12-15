# Development roadmap

**Current:** buildable NeoForge bootstrap + offline provenance scanner. No released in-game origin UI yet.

## Phase 1: provenance
- [x] Inventory reference addons and datapacks for species vs additions
- [x] Offline indexer recording candidate source archives
- [ ] Read and compare active server resource stacks at reload time
- [ ] Correctly resolve `species_additions` targets, form names and aspects
- [ ] Define source classification and ambiguity rules
- [ ] Server-to-client network sync and lifecycle invalidation
- [ ] Integrate with dynamic or code-defined species without false attribution

## Phase 2: interface integration
- [ ] Optional Jade entity tooltip from authoritative server data
- [ ] Optional EMI index/category/search and origin labels
- [ ] Pokémon Summary, PC, Pokédex integrations
- [ ] Admin lookup command
- [ ] Configuration and translations

## Phase 3: QA / release
- [ ] Verify on NeoForge 21.1.265, Cobblemon 1.8.4
- [ ] Test Mega Showdown 1.4, Horret's Megas 1.7.8, Project Fusion, ATM x MSD
- [ ] Test datapack precedence, duplicate IDs, client-only packs and malformed entries
- [ ] Test performance and dedicated server with EMI/Jade absent
- [ ] Release only after real client/server testing

Sources in `prototypes/` are unverified research drafts. They are excluded from the compiled Java source set.
