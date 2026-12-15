package com.nimmerland.pokemoninfo;

import com.google.gson.*;
import java.util.*;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.Resource;
import com.mojang.logging.LogUtils;

public final class OriginIndex {
    private static volatile Map<String,List<String>> snapshot = Map.of();
    private OriginIndex() {}
    public static void clear() { snapshot = Map.of(); }
    public static Map<String,List<String>> snapshot() { return snapshot; }
    public static List<String> lookup(String key) {
        return snapshot.getOrDefault(key.toLowerCase(Locale.ROOT), List.of());
    }
    public static void reload(ResourceManager manager) {
        Map<String,LinkedHashSet<String>> found = new TreeMap<>();
        scan(manager,"species",false,found);
        scan(manager,"species_additions",true,found);
        Map<String,List<String>> result = new TreeMap<>();
        found.forEach((key,value)->result.put(key,List.copyOf(value)));
        snapshot = Collections.unmodifiableMap(result);
        LogUtils.getLogger().info("Nimmerland Pokémon Info indexed {} species/form keys", result.size());
    }
    private static void add(Map<String,LinkedHashSet<String>> map,String key,String source) {
        map.computeIfAbsent(key.toLowerCase(Locale.ROOT),k->new LinkedHashSet<>()).add(source);
    }
    private static void scan(ResourceManager manager,String folder,boolean addition,Map<String,LinkedHashSet<String>> found) {
        manager.listResourceStacks(folder,id->id.getPath().endsWith(".json")).forEach((id,stack)->{
            for(Resource resource:stack) {
                try(var reader=resource.openAsReader()) {
                    JsonObject obj=JsonParser.parseReader(reader).getAsJsonObject();
                    String path=id.getPath();
                    String key=addition?obj.get("target").getAsString():id.getNamespace()+":"+path.substring(path.lastIndexOf('/')+1,path.length()-5);
                    if(!key.contains(":")) key="cobblemon:"+key;
                    String source=resource.sourcePackId();
                    if(!addition) add(found,key,source);
                    if(obj.has("forms") && obj.get("forms").isJsonArray()) for(JsonElement element:obj.getAsJsonArray("forms")) {
                        if(element.isJsonObject() && element.getAsJsonObject().has("name")) {
                            add(found,key+"#"+element.getAsJsonObject().get("name").getAsString(),source);
                        }
                    }
                } catch(Exception ex) {
                    LogUtils.getLogger().debug("Skipping origin resource {} from {}",id,resource.sourcePackId(),ex);
                }
            }
        });
    }
}
