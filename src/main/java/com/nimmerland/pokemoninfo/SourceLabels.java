package com.nimmerland.pokemoninfo;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.neoforged.fml.ModList;

/** Resolve only explicit mod identifiers; never guess ownership of aggregate packs. */
public final class SourceLabels {
    private SourceLabels() {}

    public static String label(String pack) {
        if (pack.equals("vanilla")) return "Minecraft (vanilla)";
        String id = pack.startsWith("mod/") || pack.startsWith("mod:") ? pack.substring(4) : pack;
        if (id.matches("[a-z][a-z0-9_]{1,63}")) {
            var container = ModList.get().getModContainerById(id);
            if (container.isPresent()) return container.get().getModInfo().getDisplayName();
        }
        if (pack.startsWith("file/")) return "Datapack: " + pack.substring(5);
        if (pack.equals("mod_resources")) return "Combined mod resources (source unresolved)";
        return pack;
    }

    public static String describe(List<String> packs) {
        return packs.isEmpty() ? "Unknown" : packs.stream()
            .map(SourceLabels::label).distinct().collect(Collectors.joining(" / "));
    }
}
