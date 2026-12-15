# Nimmerland Pokémon Info

A standalone NeoForge 1.21.1 Cobblemon addon aiming to identify where Pokémon species and forms come from, including datapacks and addon mods.

**Status: early development / 0.1.0-alpha.** The current compiled JAR only boots the base mod and provides no in-game tooltips, Pokémon listings or provenance lookup yet. The standalone offline scanner is available for analysis, and experimental runtime/Jade source drafts are tracked separately in `prototypes/`. **Do not install this alpha expecting functional EMI/Jade integration.**

## Scope

- Species origins and form origins from the active Cobblemon data stack.
- Optional [Jade](https://modrinth.com/mod/jade) tooltips on wild Pokémon.
- Optional [EMI](https://modrinth.com/mod/emi) Pokémon index/search with provenance.
- Future PC, summary and Pokédex integration; administrative origin lookup.
- Respect vanilla and Cobblemon resources, datapack precedence and visual overrides without claiming that the last pack containing a resource authored it.

## Build

Java 21 is required. The Gradle wrapper is included and pinned to Gradle 9.2.1:

```bash
./gradlew build
```

On Windows use `gradlew.bat build`. The output is under `build/libs/`.

[GitHub Actions](.github/workflows/build.yml) runs on pushes, pull requests and manual dispatch, validates the JAR metadata and publishes a downloadable workflow artifact.

## Offline scanner

```bash
python tools/origin_scan.py Cobblemon.jar MegaShowdown.jar datapack.zip -o origin-index.json
python -m unittest discover -s tools/tests -v
```

Archives must be supplied in intended low-to-high priority order. The scanner records observations, not verified live load precedence or authorship. Never commit third-party mod JARs, downloaded packs, player data, server secrets or generated indexes to this public repository.

## Compatibility target

Minecraft 1.21.1, NeoForge 21.1.265, Cobblemon 1.8.4. Jade 15.11.0 and EMI 1.1.24 integrations are **planned** and must remain optional.

## Development

See [ROADMAP.md](ROADMAP.md). Experimental sources in `prototypes/` are **not compiled** until validated against the real dependency APIs.

## License

MIT, see [LICENSE](LICENSE). Third-party mods and their assets retain their respective licenses.
