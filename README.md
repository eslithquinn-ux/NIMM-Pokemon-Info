<div align="center">

# Nimmerland Pokémon Info

See which server data packs define a Pokémon species or contribute to a specific form.

`0.2.0-alpha` · `Minecraft 1.21.1` · `Cobblemon 1.8.4` · `Client + server`

[**Installation**](#installation) · [**Source labels**](#what-the-sources-mean) · [**Interfaces**](#interfaces) · [**Testing**](TESTING.md) · [**Technical audit**](AUDIT_REPORT.md)

</div>

**Testing status** · This alpha still needs [gameplay verification](TESTING.md). The [technical audit](AUDIT_REPORT.md) explains what the source labels can establish.

## Installation

Use Java 21, Minecraft 1.21.1, NeoForge 21.1.265 and Cobblemon 1.8.4 with its required dependencies. Install the same audited JAR in the test server and client `mods/` folders. Replace the previous alpha even if its filename matches. This branch uses a new optional sync channel.

Jade 15.11.0 is optional. Install it on both sides for entity tooltips. EMI 1.1.24 is optional on the client. No third-party mod is bundled.

## What the sources mean

The server reads all visible resource stack layers in `data/<namespace>/species/**/*.json` and `species_additions/**/*.json`, including files directly in those folders. Species IDs use the namespace and filename stem. Bare addition targets default to `cobblemon`. Form keys use the case-normalized JSON name after `#`, retaining punctuation. The scanner skips the `pixelmon` namespace like Cobblemon 1.8.4.

A form addition contributes a form source. A moves-only patch never becomes a species definition. Covered layers and definitions for missing targets can appear. An observation does not establish active precedence, authorship, spawning, textures, models, or code-only definitions. Shared and aggregate packs stay unresolved. Explicit single-mod IDs can resolve to installed display names. File packs show their pack names, which are visible to clients.

Operators with permission level 2 can use the following commands.

```text
/pokeorigin status
/pokeorigin lookup lucario
/pokeorigin lookup cobblemon:charizard#mega-x
/reload
```

Lookup includes raw pack IDs. Reload rebuilds the index. The server sends bounded snapshots to clients advertising the optional channel on login and datapack sync. The client publishes complete snapshots and clears them on logout. The catalog is shared independently of Pokédex progress. Disabling an interface does not restrict access to synchronized information.

## Interfaces

| Interface | Use |
| --- | --- |
| Jade | Look at a Pokémon for species and matching form sources. Jade also has its own plugin toggle. |
| EMI | Search by name, ID or source. Use recipe view for the Pokémon Origin page. Entries are informational. Unresolved icons fall back to books. |
| Summary | Hover the upper-left Pokémon Origin label for the selected Pokémon. |
| PC | Hold Shift over an occupied, visible party or box slot. |
| Pokédex | Hover the upper-left label. Details require the selected form to be sufficiently known on the current tab. |

Edit `config/nimmerland_pokemon_info-client.toml` after the first client start. Restart after editing so EMI can rebuild its index.

```toml
[integrations]
jade = true
emi = true
summary = true
pc = true
pokedex = true

[display]
speciesOrigin = true
formOrigin = true
resourceIdentifiers = false
```

Display options affect Jade and the three screens. EMI keeps IDs and source aliases for search. Other Pokémon browsers may add similar-looking entries. Disable only `emi` here to hide this addon's category and entries.

## Build and verification

```sh
./gradlew clean build
python3 -m unittest discover -s tools/tests -v
python3 tools/origin_scan.py Cobblemon.jar addon.jar datapack.zip -o origin-index.json
```

Use Java 21 and the checked-in wrapper (`gradlew.bat` on Windows). The build runs `originRegression` without starting a game and writes `build/libs/nimmerland-pokemon-info-0.2.0-alpha.jar`. [GitHub Actions](https://github.com/eslithquinn-ux/NIMM-Pokemon-Info/actions) runs on main pushes, pull requests and manual dispatch.

The last command is a separate offline scanner. Supply real archives in low-to-high order. It reads standard JSON, preserves observed layers, records patch targets and aspects, and exits nonzero after writing a report if errors occur. Keep archives, generated indexes and private server data out of Git.

[MIT license](LICENSE) · [Roadmap](ROADMAP.md) · [Issues](https://github.com/eslithquinn-ux/NIMM-Pokemon-Info/issues)
