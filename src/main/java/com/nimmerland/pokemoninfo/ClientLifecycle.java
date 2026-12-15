package com.nimmerland.pokemoninfo;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;

@EventBusSubscriber(modid = NimmerlandPokemonInfo.MOD_ID, value = Dist.CLIENT)
public final class ClientLifecycle {
    private static volatile Map<String, String> translations = Map.of();

    public static String translation(String species) { return translations.get(species); }

    // EMI indexes names on a worker. Snapshot strings before its recipe listener starts that work.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void recipes(RecipesUpdatedEvent event) {
        translations = Map.of();
        if (!ModList.get().isLoaded("emi") || !ClientOptions.current().emi()) return;
        var keys = new HashMap<String, String>();
        try {
            for (String id : OriginSync.clientSnapshot().keySet()) {
                int split = id.indexOf('#');
                String base = split < 0 ? id : id.substring(0, split);
                if (keys.containsKey(base)) continue;
                var species = PokemonSpecies.getByIdentifier(ResourceLocation.parse(base));
                if (species != null) keys.put(base, species.getTranslationKey());
            }
        } catch (RuntimeException | LinkageError failure) {
            LogUtils.getLogger().warn("Some Pokémon translations are unavailable, using readable IDs", failure);
        }
        translations = Map.copyOf(keys);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        translations = Map.of();
        OriginSync.clearClient();
    }
}
