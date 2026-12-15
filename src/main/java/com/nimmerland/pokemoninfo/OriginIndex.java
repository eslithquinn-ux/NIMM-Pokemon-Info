package com.nimmerland.pokemoninfo;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.*;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

public final class OriginIndex extends SimplePreparableReloadListener<OriginIndex.Snapshot> {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), List.of());
    // A later reload listener can still fail after our apply. Only activate a manager
    // selected by Minecraft. Failed reloads must not keep their managers alive.
    private static final Map<ResourceManager, Snapshot> pending = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Snapshot current = EMPTY;

    record Snapshot(Map<String, List<String>> packs, Map<String, String> labels,
                    List<OriginSync.Batch> batches) {}

    static void clear() {
        pending.clear();
        current = EMPTY;
    }
    static Snapshot snapshot() { return current; }
    public static Map<String, String> labels() { return current.labels; }

    @Override
    protected Snapshot prepare(ResourceManager manager, ProfilerFiller profiler) {
        var found = new TreeMap<String, LinkedHashSet<String>>();
        scan(manager, "species", false, found);
        scan(manager, "species_additions", true, found);
        var packs = new LinkedHashMap<String, List<String>>();
        var labels = new LinkedHashMap<String, String>();
        var cache = new HashMap<String, String>();
        var descriptions = new HashMap<List<String>, String>();
        found.forEach((key, sources) -> {
            var ids = List.copyOf(sources);
            packs.put(key, ids);
            labels.put(key, descriptions.computeIfAbsent(ids,
                list -> SourceLabels.describe(list, id -> cache.computeIfAbsent(id, SourceLabels::label))));
        });
        return new Snapshot(Map.copyOf(packs), Map.copyOf(labels), OriginSync.split(labels));
    }

    @Override
    protected void apply(Snapshot prepared, ResourceManager manager, ProfilerFiller profiler) {
        pending.put(manager, prepared);
    }

    static void activate(ResourceManager manager) {
        Snapshot prepared = pending.get(manager);
        if (prepared == current) return;
        if (prepared == null) {
            LOG.warn("No prepared Pokémon origin data for the active resource manager");
            current = EMPTY;
            return;
        }
        current = prepared;
        LOG.info("Indexed {} observed Pokémon species/form keys in {} sync batches",
            prepared.packs.size(), prepared.batches.size());
    }

    // Keep every observed layer for diagnostics. A species_additions target alone is not a definition.
    private static void scan(ResourceManager manager, String folder, boolean addition,
                             Map<String, LinkedHashSet<String>> found) {
        manager.listResourceStacks(folder, id -> !id.getNamespace().equals("pixelmon") && id.getPath().endsWith(".json"))
            .forEach((id, stack) -> {
                for (var resource : stack) {
                    String source = resource.sourcePackId();
                    try (var reader = resource.openAsReader()) {
                        var definition = OriginKeys.parse(id.getNamespace(), id.getPath(), addition, reader);
                        if (!addition) found.computeIfAbsent(definition.species(), k -> new LinkedHashSet<>()).add(source);
                        for (String form : definition.forms()) {
                            found.computeIfAbsent(definition.species() + "#" + form, k -> new LinkedHashSet<>()).add(source);
                        }
                        if (definition.invalidForms() != 0) {
                            LOG.warn("Ignored {} invalid forms in {} from {}", definition.invalidForms(), id, source);
                        }
                    } catch (IOException | RuntimeException ex) {
                        LOG.warn("Skipping origin resource {} from {}: {}", id, source, ex.toString());
                    }
                }
            });
    }
}
