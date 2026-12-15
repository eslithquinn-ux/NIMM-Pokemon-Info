package com.nimmerland.pokemoninfo;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Immutable publication avoids reading the config file from rendering or EMI workers. */
public record ClientOptions(boolean jade, boolean emi, boolean summary, boolean pc, boolean pokedex,
                            boolean species, boolean form, boolean rawIds) {
    private static final ClientOptions OFF = new ClientOptions(false, false, false, false, false, false, false, false);
    private static volatile ClientOptions current = OFF;
    static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue JADE, EMI, SUMMARY, PC, POKEDEX, SPECIES, FORM, RAW_IDS;

    static {
        var b = new ModConfigSpec.Builder();
        b.push("integrations");
        JADE = b.define("jade", true);
        EMI = b.define("emi", true);
        SUMMARY = b.define("summary", true);
        PC = b.define("pc", true);
        POKEDEX = b.define("pokedex", true);
        b.pop();
        b.push("display");
        SPECIES = b.define("speciesOrigin", true);
        FORM = b.define("formOrigin", true);
        RAW_IDS = b.define("resourceIdentifiers", false);
        b.pop();
        SPEC = b.build();
    }

    public static ClientOptions current() { return current; }

    static void changed(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            current = event instanceof ModConfigEvent.Unloading ? OFF : read();
        }
    }

    private static ClientOptions read() {
        return SPEC.isLoaded() ? new ClientOptions(JADE.get(), EMI.get(), SUMMARY.get(), PC.get(),
            POKEDEX.get(), SPECIES.get(), FORM.get(), RAW_IDS.get()) : OFF;
    }
}
