package com.nimmerland.pokemoninfo.emi;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.Collection;
import java.lang.reflect.Modifier;

/** Client-only bridge to the verified Cobblemon 1.8.4 item API. */
final class CobblemonVisuals {
    record Visual(Component name, ItemStack icon) {}
    static Visual resolve(String key) {
        try {
            String[] parts = key.split("#",2);
            var registry = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
            var speciesType = Class.forName("com.cobblemon.mod.common.pokemon.Species");
            var lookup = registry.getMethod("getByIdentifier",ResourceLocation.class);
            Object receiver = Modifier.isStatic(lookup.getModifiers()) ? null : registry.getField("INSTANCE").get(null);
            Object species = lookup.invoke(receiver,ResourceLocation.parse(parts[0]));
            if (species == null) return null;
            Component name = (Component) speciesType.getMethod("getTranslatedName").invoke(species);
            Object form = speciesType.getMethod("getStandardForm").invoke(species);
            if (parts.length > 1) {
                form = null;
                for (Object candidate : (Collection<?>) speciesType.getMethod("getForms").invoke(species)) {
                    String formName = (String) candidate.getClass().getMethod("getName").invoke(candidate);
                    if (formName.equalsIgnoreCase(parts[1])) {
                        form = candidate;
                        name = name.copy().append(" ("+formName+")");
                        break;
                    }
                }
                if (form == null) return null;
            }
            Collection<?> aspects = (Collection<?>) form.getClass().getMethod("getAspects").invoke(form);
            String[] values = aspects.stream().map(Object::toString).toArray(String[]::new);
            Class<?> itemType = Class.forName("com.cobblemon.mod.common.item.PokemonItem");
            Object companion = itemType.getField("Companion").get(null);
            ItemStack icon = (ItemStack) companion.getClass().getMethod("from",speciesType,String[].class)
                .invoke(companion,species,values);
            return new Visual(name,icon);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }
}
