# Nimmerland Pokémon Info

**Pokémon provenance and information for Cobblemon.**

[![Build](https://github.com/eslithquinn-ux/nimmerland-pokemon-info/actions/workflows/build.yml/badge.svg)](https://github.com/eslithquinn-ux/nimmerland-pokemon-info/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-orange)
![Status](https://img.shields.io/badge/Status-Alpha-yellow)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

A standalone addon developed by Nimmerland Development to help players and modpack maintainers identify the resource packs and addons defining Pokémon species and forms.

## Features

| Feature | Status |
| --- | --- |
| Offline archive scanner | Available |
| Server resource-stack index | Compiled in 0.1.1-alpha; runtime testing pending |
| Operator diagnostics | Available for testing |
| Jade Pokémon tooltips | Experimental; compiled in 0.1.2-alpha |
| Human-readable source labels | Implemented in 0.1.3-alpha; validation pending |
| Server-to-client origin synchronization | Experimental in 0.1.4-alpha |
| EMI integration | Experimental in 0.1.7-alpha |
| Summary integration | Experimental in 0.1.8-alpha |
| PC integration | Experimental in 0.1.9-alpha |
| Pokédex integration | Experimental in 0.1.10-alpha |

The index reports observed definition sources, not guaranteed original authorship or active override precedence. Code-defined forms and visual asset provenance are not yet resolved.

## Compatibility

| Component | Target | Requirement |
| --- | --- | --- |
| Minecraft | 1.21.1 | Required |
| NeoForge | 21.1.265 | Required |
| Cobblemon | 1.8.4 | Required |
| Java | 21 | Required |
| Jade | 15.11.0 | Optional, experimental |
| EMI | 1.1.24 | Optional, experimental |

## Installation

1. Download the matching alpha artifact from [GitHub Actions](https://github.com/eslithquinn-ux/nimmerland-pokemon-info/actions).
2. Extract the mod JAR from the artifact ZIP.
3. Place the JAR in the mods directory of your test server and client.
4. For Jade testing, install the matching Jade version on both sides.
5. Restart and check the server log for the indexed species/form count.

Alpha builds are intended for test environments. Back up worlds before testing. Dedicated-server operation without Jade and multiplayer tooltip behavior still require validation.

## Administration commands

All commands require vanilla permission level 2 or higher.

| Command | Description |
| --- | --- |
| `/pokeorigin status` | Reports the number of indexed species and form keys. |
| `/pokeorigin lookup <pokemon>` | Lists observed sources for a species or form. |

Examples:

```text
/pokeorigin status
/pokeorigin lookup lucario
/pokeorigin lookup cobblemon:lucario
/pokeorigin lookup noivern#mega
```

Use the actual species namespace and form name for custom Pokémon. Unqualified names default to the cobblemon namespace. The vanilla operator command `/reload` refreshes the resource index.

## Jade integration

Look at a Pokémon to see experimental species and form source lines in Jade. The provider requests server-side index results and displays Unknown when a species cannot be resolved. Form lines appear only when a matching definition was indexed. Recognized mod pack IDs are resolved to installed mod display names. File packs are labeled as datapacks; aggregate or unrecognized packs retain explicit unresolved/raw labels. The admin lookup command includes the original pack IDs. The provider can be toggled in Jade's plugin settings.

## Multiplayer synchronization

The server sends bounded batches of origin labels to clients supporting the optional network channel during login and datapack synchronization. The client replaces its cached index when the final batch arrives and clears it on disconnect. This cache is intended for future EMI and other client interfaces; the experimental EMI plugin consumes this cache. Network behavior and reload ordering require live testing.

## EMI integration

The experimental plugin adds information-only entries for synchronized species and form keys. Search by species ID, form ID or observed source label. Entries use readable identifier-derived names, separate book icons for species and forms, and dedicated Pokémon Origin information pages. Open an entry using EMI's recipe-view action. Version 0.1.7-alpha attempts to render native Cobblemon Pokémon item icons using locally resolved species and form aspects, and uses translated species names. Unresolved entries retain book icons and identifier-derived names. Entries are informational, not obtainable items. Model rendering and custom form resolution require runtime validation. EMI refreshes after a complete origin snapshot arrives using its internal reload manager. Compatibility, search behavior, favorites and reload timing require live testing. Install EMI on the client to enable this feature.

## Pokémon Summary

Hover over the Pokémon Origin label in the upper-left corner of Cobblemon's Summary screen to see synchronized species and form sources. The overlay follows the selected Pokémon and does not replace Cobblemon widgets. It is hidden until an origin snapshot is available. Layout compatibility and runtime behavior require testing.

## PC integration

Hold Shift while hovering over an occupied box or party slot in Cobblemon's PC to view synchronized species and form sources. The overlay reads existing slot data and does not change storage or Pokémon. Ordinary hovering is unchanged. The integration uses Cobblemon 1.8.4 internal slot fields and requires runtime validation, including overlap with existing Shift tooltips.

## Pokédex integration

Hover over the Pokémon Origin label in the upper-left corner of the Pokédex to inspect the selected species and form definition sources. The overlay uses the selected entry's species ID and selected form's display name, with exact index matching only. It does not modify Pokédex progress or unlock entries. Layout, form matching and compatibility with discovery restrictions require runtime validation.

## Development

Build with Java 21:

```bash
./gradlew build
python -m unittest discover -s tools/tests -v
```

On Windows use `gradlew.bat build`. Compiled JARs are written to build/libs. CI runs on pushes, pull requests and manual dispatch.

### Offline scanner

```bash
python tools/origin_scan.py Cobblemon.jar addon.jar datapack.zip -o origin-index.json
```

Supply archives in intended low-to-high priority order. Do not commit third-party JARs, private server data or generated indexes.

## Support and contributions

- [Report an issue](https://github.com/eslithquinn-ux/nimmerland-pokemon-info/issues)
- [Development roadmap](ROADMAP.md)
- [Build artifacts](https://github.com/eslithquinn-ux/nimmerland-pokemon-info/actions)

Include Minecraft, NeoForge, Cobblemon and addon versions, reproduction steps and relevant sanitized logs when reporting issues.

## License

[MIT](LICENSE). Third-party mods and assets retain their respective licenses. This project is independent of Cobblemon and Jade.

## Client configuration (0.1.11-alpha)

Edit `config/nimmerland_pokemon_info-client.toml` after first client launch. All five integrations are enabled by default. `[integrations]` supports `jade`, `emi`, `summary`, `pc`, `pokedex`. `[display]` supports `speciesOrigin`, `formOrigin` (both true), and `resourceIdentifiers` (false). Display options apply to Jade and Cobblemon overlays; EMI retains its full informational pages and search identifiers. Restart the client after editing, especially for EMI registration. Server indexing and operator commands are unaffected.

## 0.2.0-alpha testing candidate

This build adds bounded snapshot accumulation, rejects incomplete batch sequences, avoids PC reflection work outside Shift-hover, and improves defensive native icon resolution. See [acceptance tests](TESTING.md). No live compatibility or performance claims are made yet.
