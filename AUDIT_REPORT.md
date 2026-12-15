# Technical audit — Nimmerland Pokémon Info 0.2.0-alpha

Reviewed the Java source, resources, Python scanner, tests, build, CI workflow and excluded research drafts from `b6b81c949da826c01d5b706694262e81df659620`. Changes are on `codex/technical-audit`. This is a pre-gameplay assessment. No Minecraft process, modpack, Prism instance or live server was used.

## Findings and changes

| Priority | Finding | Correction |
| --- | --- | --- |
| High | First/last flags could publish a snapshot with missing interior pages. Duplicate keys overwrote earlier entries. Entry count alone allowed large allocations. | Versioned optional clientbound channel, generation, offset, declared total, exact page sizes, duplicate rejection and aggregate budget. Only complete immutable snapshots publish. Logout resets partial and published data. |
| High | A listener could replace the live index before another listener rejected a reload. Scanning and full JSON trees ran in the apply phase. | Stream the two resource directories on the preparation executor. Stage immutable results under weak resource-manager keys. Select the installed manager at server startup and global datapack sync. Clear at server stop. |
| High | The Pokédex previously accepted any selected entry, including selections without an encountered form. | Require a selection and confirm the form is sufficiently known for the current tab before displaying details. The separately synchronized catalog remains visible in EMI. |
| Medium | Hot paths discovered methods repeatedly. Jade caught failures silently and subscribed to every entity. Some client code could read unloaded config. | Compile against Cobblemon, narrow Jade to Pokémon, split data and tooltip providers, gate client requests, warn on failures and publish immutable config values on load/reload/unload. |
| Medium | The server rebuilt labels and pages per connection. Bare pack names could be misidentified as installed mods. | Cache label resolution and descriptions per reload, reuse batches, resolve explicit single-mod IDs and keep aggregate/shared ownership unresolved. Retain raw IDs for operators. |
| Medium | EMI requested a second global reload from an internal class. Name/search operations could construct Pokémon items on an EMI worker. Custom stacks had no serializer. | Use EMI's recipe/tag lifecycle. Capture translation keys on the client thread before normal recipe listeners, create icons lazily on render, cache IDs and share visuals across copies. Persist favorite keys only and resolve against the current snapshot. |
| Medium | Three overlays duplicated lookups, text construction and rendering. PC scanned hidden slots and could show data over a release confirmation. | Share one client subscriber, check screen and options first, defer ordinary tooltip work to hover, test slot visibility and avoid release dialogs. A selector failure disables the affected view with a warning. |
| Medium | Runtime and offline handling differed for mixed case, malformed forms and ignored namespaces. Invalid resources could be invisible in normal logs. | Normalize names consistently, skip Pixelmon, diagnose invalid targets and individual bad forms, continue with valid siblings and return nonzero for offline errors. |

## Dependency and API evidence

Used Java 21, the Gradle 9.2.1 wrapper and NeoForge 21.1.265 for Minecraft 1.21.1. Read the actual JAR manifests, class declarations and bytecode with `javap -p -c`, plus patched Minecraft and NeoForge sources. All original public Cobblemon reflection targets existed in these binaries. The main risks were invocation cost, lifecycle and failure handling. The build pins the required Cobblemon API and optional plugins as compile-only dependencies. Kotlin stdlib is compile-only for the exposed Kotlin annotations. No new runtime library or third-party JAR is packaged.

| JAR | Resolved file SHA-1 |
| --- | --- |
| Cobblemon 1.8.4 NeoForge, Modrinth xsVHrAsY | `33582bdfdf054c64fc114f81a4950bd23f937778` |
| Jade 15.11.0 NeoForge, Modrinth j3kLnyzH | `10a85359f85e38b8e6fcbff4717c5c2a7c9494bf` |
| EMI NeoForge 1.1.24+1.21.1 | `3fd494b37027dfbc7f78414d7cbf251c9eb6738a` |

### Verified targets

- Jade uses `PokemonEntity.getPokemon() → Pokemon`, `Pokemon.getSpecies() → Species`, `getForm() → FormData`, `Species.getResourceIdentifier() → ResourceLocation` and `FormData.getName() → String`. Jade registers data and components by entity class. Its client entity handler consults `IServerDataProvider.shouldRequestData`.
- Summary exposes `Summary.getSelectedPokemon$common() → Pokemon`. PC exposes `PCGUI.getStorage() → StorageWidget`, boolean screen-loaded and release flags, `StorageSlot.isHovered(int,int) → boolean`, `shouldRender() → boolean` and nullable `getPokemon() → Pokemon`.
- Pokédex exposes `PokedexEntry.getSpeciesId() → ResourceLocation`, `PokedexForm.getDisplayForm() → String`, `PokedexGUI.getTabInfoIndex() → int` and `getSufficientlyKnownForms(PokedexEntry,int) → List<PokedexForm>`.
- The four remaining reflective reads are private instance fields. `StorageWidget.boxSlots` and `partySlots` are `ArrayList<BoxStorageSlot>` and `ArrayList<PartyStorageSlot>`. `PokedexGUI.selectedEntry` and `selectedForm` are `PokedexEntry` and `PokedexForm`. Automated checks inspect the JAR classfiles, including generic slot types. The runtime caches these fields only when needed. Access under the mod loader still needs testing.
- EMI icons use static `PokemonSpecies.getByIdentifier(ResourceLocation) → Species`. The singleton receiver fallback was redundant. `Species.getTranslatedName() → MutableComponent` uses `getTranslationKey() → String`. `getStandardForm() → FormData`, `getForms() → List<FormData>`, `getForm(Set<String>) → FormData` and `FormData.getAspects() → List<String>` select the icon. `PokemonItem.Companion` is a static companion field with `from(Species,String...) → ItemStack`. Ambiguous or missing forms use a book.
- EMI discovers the public no-argument plugin through `@EmiEntrypoint`. Its serializer registry requires an exact class registration and a JSON type. The old reflective `EmiRefresh.refresh() → void` called internal static `EmiReloadManager.reload() → void`. Both calls were removed. NeoForge's `PlayerList` posts `OnDatapackSyncEvent` before recipe delivery. EMI's NeoForge handlers already coordinate `reloadRecipes()` and `reloadTags()`. NeoForge's default MAIN payload handler already enqueues work.

### Index and wire semantics

Cobblemon's `JsonDataRegistry.reload` uses the winning resource per path, skips namespace `pixelmon` and derives identifiers from namespace plus filename stem. The additions adapter lowercases targets and defaults to `cobblemon`. NPI intentionally retains all observed resource layers including covered ones. It does not simulate the final Cobblemon registry, validate entire species schemas, or infer origin from an aspect alone. The offline scanner accepts standard JSON. The Java reader also allows Gson-style comments.

The optional `origin_batch_v2` channel caps each page at 128 entries, each key at 512 UTF-16 units and each label at 1,024. The worst-case encoded page is at most 590,354 bytes before framing, below 1 MiB. The snapshot budget is 100,000 keys and 4,194,304 combined UTF-16 units. Overlong keys are skipped with a warning. Labels are shortened without splitting a surrogate pair. A server budget overflow sends an empty snapshot. Invalid wire bounds or duplicate wire keys fail decoding. Inconsistent decoded sequences discard staging and retain the prior complete snapshot. A partial transfer can retain bounded staging until a new start or logout. No client requests or serverbound packets were added.

### Existing EMI integrations

Inspected NeoForge builds without loading them together.

- CobbleDex REI/EMI/JEI 2.32.18 adds Pokémon and move stacks with its own key classes and serializers. NPI uses a namespaced ResourceLocation containing the hex-encoded key, its own serializer type and its own category. Similar-looking search results remain possible.
- Cobblemon EMI Compat 1.1.0 and CobbleEmiStuff 1.1.0 register recipe features including brewing and cooking. Their inspected plugin registrations do not share NPI's identifiers.
- Cobblemon EMI 1.1.3 for Cobblemon 1.7.3 explicitly requires `[1.7,1.8)` and invokes species reloads itself. Its declared range excludes 1.8.4. Do not force this combination.

## Executed checks

| Check | Result |
| --- | --- |
| Wrapper clean build on Java 21 | Passed. The Gradle check task runs the standalone originRegression suite. |
| Java regression harness | 73 checks passed, covering actual private field descriptors and species files, side references, in-memory NeoForge config events, layered and failed reloads, exact labels, page sequencing, size limits, wire codec and disconnect reset. |
| Python unittest discovery | 4 tests passed. |
| Real archive reads | Java and Python each found 1,025 species and 396 named forms in Cobblemon. Python with Mega Showdown 1.4 for 1.8.4 found 1,025 species keys, 451 form keys and 113 addition targets with zero errors. |
| JAR inspection | Passed ZIP integrity, metadata, mod ID, version, license, language JSON, plugin and main class checks. All 25 classes belong to NPI. No test fixture or nested JAR. |

Local audit JAR SHA-256 is `6f4acd664fb12a43566fbf5fccfe287bdf6c289a6820b629d78f70b02bd48627`. Intentional bad-resource and oversize fixtures emit warnings during the regression run.

## Remaining risks

No game launch, multiplayer exchange, dedicated-server startup, loader access, visual rendering, favorites round trip, GUI layout or performance measurement was executed. Check those in [TESTING.md](TESTING.md), including reload ordering in the presence of other addons. The UI can expose datapack filenames and the server catalog. It provides no discovery secrecy. A plugin that changes normal sync ordering or a future Cobblemon update may require adjustments. Use matching audited builds on both sides. The previous alpha uses a different channel despite the same filename.
