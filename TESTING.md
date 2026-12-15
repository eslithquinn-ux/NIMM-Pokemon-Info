# 0.2.0-alpha owner gameplay checklist

**All items below are NOT RUN.** Record PASS, FAIL or BLOCKED per case with exact JAR hashes, side, logs and screenshots. Use disposable worlds and audited builds on both sides. Keep the prior alpha out of the mods folder. Start with Java 21, Minecraft 1.21.1, NeoForge 21.1.265, Cobblemon 1.8.4 and its requirements.

## P0 — startup, integrity and connection safety

- [ ] Start a dedicated server and client without Jade or EMI. Join and open all three screens. Expect no client class errors on the server, no missing plugin errors and a nonempty index.
- [ ] Check an integrated world, then a different server in the same client. Disconnect during join and reconnect. Verify old labels and partial snapshots never appear, including in EMI favorites.
- [ ] Try a client without NPI and a server without NPI separately. Verify optional negotiation and clean absence of unsynchronized features. Test the previous alpha separately if upgrading in stages.
- [ ] With two connected players, run repeated successful reloads, a rejected reload and a disconnect during reload. Confirm the last complete usable data, no packet errors, no growing backlog and eventual agreement with the server on the next successful sync.
- [ ] Compare inventory, party, PC box contents, discovery and progress before and after each interaction. Stop on any mutation, crash, disconnect, hidden-entry disclosure in the Pokédex, or misleading attribution.

## P1 — provenance and interfaces

- [ ] Compare an operator and a non-operator. Only level 2+ should run `/pokeorigin status` and `/pokeorigin lookup`. Test `lucario`, `cobblemon:charizard#mega-x`, mixed case, missing keys and a custom namespace.
- [ ] Use known fixtures with nested species paths, matching and mismatched form names, an addition with a bare target, a moves-only patch and two packs overriding one path. Compare raw IDs to archive contents. Expect all observed layers, no species credit for a modifier, and unresolved labels for shared packs. Remove a pack and reload. Check fossil hybrids and custom forms.
- [ ] Test Jade 15.11.0 alone and with EMI. Switch rapidly among normal, alternate-form and unrelated entities. Check fresh data, exact form matches, Unknown cases and Jade's own provider toggle. Try client-only Jade.
- [ ] Test EMI 1.1.24 alone and with Jade. Search localized names, IDs, punctuation and sources. Open pages, long text and book fallbacks. Compare icons to the real forms. Check favorites across reload/reconnect and confirm no item, recipe tree or cheat output. Look for duplicated reloads or stale entries.
- [ ] Summary should follow party selection. PC Shift-hover should track box and party slots across scrolling, filters and box changes. Check empty slots, release dialogs, ordinary hover and overlap with other tooltips.
- [ ] Pokédex should hide details for unseen or insufficiently known forms. Cycle tabs, known variants and shiny states. Compare to Cobblemon's current selection. The separate EMI catalog intentionally lists synchronized definitions regardless of progress.
- [ ] Restart with each integration disabled independently, then all disabled. Exercise species-only, form-only, raw-only and all display options off. Check server commands are unaffected and EMI search still includes IDs when enabled.

## P2 — compatibility and cost

- [ ] Try existing compatible EMI addons individually before combining them. Compare CobbleDex Pokémon stacks, recipe categories and favorites with NPI enabled and disabled. Check for duplicate-looking results. Cobblemon EMI 1.1.3 for 1.7.3 declares a range excluding 1.8.4. Do not force that build into the test.
- [ ] Compare narrow windows, multiple GUI scales and languages, long datapack names and other overlays. Check once-only overlay warnings and capture the first full exception.
- [ ] With identical packs and hardware compare a baseline and the audit build. Record startup and reload durations, join bytes/time, server tick time, heap after repeated reconnects and frame time on the three screens and EMI. Repeat with concurrent logins and a large catalog. Record actual measurements before making performance claims.

A passing build covers automated checks only. Resolve failures and obtain owner approval before any merge or release.
