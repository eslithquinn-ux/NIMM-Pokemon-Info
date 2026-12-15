package com.nimmerland.pokemoninfo;

import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;

/** Common selection and text rules for the screen overlays and Jade. */
public record OriginDisplay(String id, String species, String form) {
    public static OriginDisplay of(Pokemon pokemon, Map<String, String> labels) {
        var species = pokemon.getSpecies();
        var form = pokemon.getForm();
        return of(species.getResourceIdentifier().toString(),
            form == species.getStandardForm() ? null : form.getName(), labels);
    }

    static OriginDisplay of(String species, String form, Map<String, String> labels) {
        String key = OriginKeys.normalize(species);
        String id = form == null || form.isBlank() ? key : key + "#" + OriginKeys.normalize(form);
        return new OriginDisplay(id, labels.getOrDefault(key, "Unknown"), id.equals(key) ? null : labels.get(id));
    }

    public List<Component> lines() {
        var options = ClientOptions.current();
        var lines = new ArrayList<Component>(3);
        if (options.species()) {
            lines.add(Component.translatable("nimmerland_pokemon_info.species_source", species));
        }
        if (form != null && options.form()) {
            lines.add(Component.translatable("nimmerland_pokemon_info.form_source", form));
        }
        if (options.rawIds() && !id.isEmpty()) lines.add(Component.literal(id));
        return lines;
    }
}
