# Early runtime integration source

Preserved research drafts from the Nimmerland Pokémon Info milestone-2 prototype:

- `Origins.java.txt`: reads species and species additions from resource stacks, but it does not yet model active pack priority, reliable source attribution or all form semantics.
- `PokemonInfoPlugin.java.txt`: proposed Jade server-data and tooltip provider, not yet compiled against Jade 15.11.0.
- `SpeciesReloadMixin.java.txt`: candidate Cobblemon reload injection, not yet verified against Cobblemon 1.8.4.

The `.java.txt` suffix is intentional. **These files are reference-only and excluded from Gradle source compilation.** They should not be renamed into production sources until dependencies, method descriptors, threading, server/client boundary and tests are validated.

The currently compiled JAR only provides a minimal NeoForge bootstrap. EMI integration, authoritative source sync and real in-game origin detection are still pending.
