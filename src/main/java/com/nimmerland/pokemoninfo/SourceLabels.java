package com.nimmerland.pokemoninfo;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.neoforged.fml.ModList;

final class SourceLabels {
    private SourceLabels() {}

    static String label(String pack) {
        return label(pack, id -> ModList.get().getModContainerById(id)
            .map(mod -> mod.getModInfo().getDisplayName()).orElse(null));
    }

    static String label(String pack, Function<String, String> displayName) {
        if (pack.equals("vanilla")) return "Minecraft (vanilla)";
        if (pack.startsWith("file/")) return "Datapack: " + pack.substring(5);
        if (pack.equals("mod_resources") || pack.equals("mod_data")) return "Combined mod resources (source unresolved)";
        if (pack.startsWith("mod/") || pack.startsWith("mod:")) {
            String id = pack.substring(4);
            if (id.contains(",")) return pack + " (shared mod pack, source unresolved)";
            String name = displayName.apply(id);
            if (name != null) return name;
        }
        return pack;
    }

    static String describe(List<String> packs, Function<String, String> labels) {
        return packs.isEmpty() ? "Unknown" : packs.stream().map(labels).distinct().collect(Collectors.joining(" / "));
    }
}
