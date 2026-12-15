package com.nimmerland.pokemoninfo;

import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * Bootstrap mod entrypoint.
 *
 * The origin index, Cobblemon integration, Jade tooltips and EMI UI are
 * intentionally not enabled until their API and sync implementations pass CI.
 */
@Mod(NimmerlandPokemonInfo.MOD_ID)
public final class NimmerlandPokemonInfo {
    public static final String MOD_ID = "nimmerland_pokemon_info";
    private static final Logger LOGGER = LogUtils.getLogger();

    public NimmerlandPokemonInfo() {
        LOGGER.info("Nimmerland Pokémon Info alpha loaded (integration features are under development).");
    }
}
