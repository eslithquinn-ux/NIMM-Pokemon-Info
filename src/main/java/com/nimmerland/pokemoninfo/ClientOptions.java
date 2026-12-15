package com.nimmerland.pokemoninfo;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ClientOptions {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue JADE, EMI, SUMMARY, PC, POKEDEX, SPECIES, FORM, RAW_IDS;
    static {
        var b = new ModConfigSpec.Builder();
        b.push("integrations");
        JADE=b.define("jade",true);
        EMI=b.define("emi",true);
        SUMMARY=b.define("summary",true);
        PC=b.define("pc",true);
        POKEDEX=b.define("pokedex",true);
        b.pop();
        b.push("display");
        SPECIES=b.define("speciesOrigin",true);
        FORM=b.define("formOrigin",true);
        RAW_IDS=b.define("resourceIdentifiers",false);
        b.pop();
        SPEC=b.build();
    }
    private ClientOptions() {}
}
