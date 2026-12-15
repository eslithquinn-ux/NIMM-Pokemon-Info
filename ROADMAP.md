# Development roadmap

**Current:** Runtime index, admin diagnostics and Jade provider compiled; source label resolution added, live validation pending.

## Phase 1: provenance
- [x] Inventory reference addons and datapacks for species vs additions
- [x] Offline indexer recording candidate source archives
- [x] Read resource stacks at reload time (precedence resolution pending)
- [ ] Correctly resolve `species_additions` targets, form names and aspects
- [x] Initial conservative mod display-name resolution
- [ ] Resolve aggregate mod packs and remaining source ambiguity
- [ ] Validate implemented batched server-to-client sync and disconnect invalidation
- [ ] Integrate with dynamic or code-defined species without false attribution

## Phase 2: interface integration
- [ ] Validate implemented experimental Jade entity tooltip
- [ ] Validate experimental EMI index entries, search aliases and refresh lifecycle
- [ ] Validate readable names and dedicated information pages
- [ ] Validate native Cobblemon Pokémon icons and localized species names
- [ ] Validate experimental Summary origin overlay
- [ ] Validate experimental PC Shift-hover overlay
- [ ] Validate experimental Pokédex origin overlay
- [x] Admin lookup command
- [ ] Configuration and translations

## Phase 3: QA / release
- [ ] Verify on NeoForge 21.1.265, Cobblemon 1.8.4
- [ ] Test Mega Showdown 1.4, Horret's Megas 1.7.8, Project Fusion, ATM x MSD
- [ ] Test datapack precedence, duplicate IDs, client-only packs and malformed entries
- [ ] Test performance and dedicated server with EMI/Jade absent
- [ ] Release only after real client/server testing

Sources in `prototypes/` are unverified research drafts. They are excluded from the compiled Java source set.

- [ ] Validate client configuration and independent integration toggles in game.

## 0.2.0-alpha
- [x] Add defensive snapshot and UI changes
- [x] Document acceptance tests
- [ ] Execute acceptance tests in a real client and dedicated server
