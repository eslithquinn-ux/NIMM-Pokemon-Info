package com.nimmerland.pokemoninfo.jade;

import com.nimmerland.pokemoninfo.OriginIndex;
import com.nimmerland.pokemoninfo.ClientOptions;
import com.nimmerland.pokemoninfo.SourceLabels;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.BuiltInRegistries;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class OriginPlugin implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(Provider.INSTANCE, Entity.class);
    }
    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Provider.INSTANCE, Entity.class);
    }
    enum Provider implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info", "origin");
        }
        private boolean isPokemon(Entity entity) {
            return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals("cobblemon:pokemon");
        }
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            Entity entity = accessor.getEntity();
            if (!isPokemon(entity)) return;
            try {
                Object pokemon = entity.getClass().getMethod("getPokemon").invoke(entity);
                Object species = pokemon.getClass().getMethod("getSpecies").invoke(pokemon);
                String key = species.getClass().getMethod("getResourceIdentifier").invoke(species).toString();
                var sources = OriginIndex.lookup(key);
                data.putString("npi_species", SourceLabels.describe(sources));
                data.putString("npi_id",key);
                Object form = pokemon.getClass().getMethod("getForm").invoke(pokemon);
                String name = form.getClass().getMethod("getName").invoke(form).toString();
                var formSources = OriginIndex.lookup(key + "#" + name);
                if (!formSources.isEmpty()) data.putString("npi_form", SourceLabels.describe(formSources));
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                data.putString("npi_species", "Unknown");
            }
        }
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!ClientOptions.JADE.get() || !isPokemon(accessor.getEntity())) return;
            CompoundTag data = accessor.getServerData();
            if (ClientOptions.SPECIES.get() && data.contains("npi_species")) tooltip.add(Component.translatable("nimmerland_pokemon_info.species_source", data.getString("npi_species")));
            if (ClientOptions.FORM.get() && data.contains("npi_form")) tooltip.add(Component.translatable("nimmerland_pokemon_info.form_source", data.getString("npi_form")));
            if (ClientOptions.RAW_IDS.get() && data.contains("npi_id")) tooltip.add(Component.literal(data.getString("npi_id")));
        }
    }
}
