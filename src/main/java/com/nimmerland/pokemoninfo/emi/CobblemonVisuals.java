package com.nimmerland.pokemoninfo.emi;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.item.PokemonItem;
import com.mojang.logging.LogUtils;
import dev.emi.emi.api.stack.EmiStack;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** Render-thread only. Shared by copies of one entry, never by successive EMI indexes. */
final class CobblemonVisuals {
    private static boolean warned;
    private EmiStack icon;

    EmiStack icon(String key) {
        if (icon == null) {
            try {
                icon = resolve(key);
            } catch (RuntimeException | LinkageError failure) {
                if (!warned) LogUtils.getLogger().warn("Using book icons for unresolved Pokémon items", failure);
                warned = true;
            }
            if (icon == null || icon.isEmpty()) {
                icon = EmiStack.of(key.contains("#") ? Items.ENCHANTED_BOOK : Items.KNOWLEDGE_BOOK);
            }
        }
        return icon;
    }

    private static EmiStack resolve(String key) {
        String[] parts = key.split("#", 2);
        var species = PokemonSpecies.getByIdentifier(ResourceLocation.parse(parts[0]));
        if (species == null) return null;
        var form = species.getStandardForm();
        if (parts.length > 1) {
            form = species.getForms().stream().filter(f -> f.getName().equalsIgnoreCase(parts[1]))
                .findFirst().orElse(null);
            if (form == null || species.getForm(Set.copyOf(form.getAspects())) != form) return null;
        }
        return EmiStack.of(PokemonItem.Companion.from(species, form.getAspects().toArray(String[]::new)));
    }
}
