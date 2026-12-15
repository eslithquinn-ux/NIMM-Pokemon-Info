package com.nimmerland.pokemoninfo.jade;

import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.logging.LogUtils;
import com.nimmerland.pokemoninfo.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class OriginPlugin implements IWailaPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(NimmerlandPokemonInfo.MOD_ID, "origin");

    @Override public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(Data.INSTANCE, PokemonEntity.class);
    }

    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Tooltip.INSTANCE, PokemonEntity.class);
    }

    enum Data implements IServerDataProvider<EntityAccessor> {
        INSTANCE;
        private boolean warned;
        public ResourceLocation getUid() { return UID; }

        @Override public boolean shouldRequestData(EntityAccessor accessor) {
            var options = ClientOptions.current();
            return options.jade() && (options.species() || options.form() || options.rawIds());
        }

        @Override public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (!(accessor.getEntity() instanceof PokemonEntity entity)) return;
            try {
                var origin = OriginDisplay.of(entity.getPokemon(), OriginIndex.labels());
                data.putString("npi_species", OriginSync.limit(origin.species(), 1024));
                data.putString("npi_id", OriginSync.limit(origin.id(), 512));
                if (origin.form() != null) data.putString("npi_form", OriginSync.limit(origin.form(), 1024));
            } catch (RuntimeException | LinkageError failure) {
                if (!warned) LogUtils.getLogger().warn("Jade could not read Pokémon origin", failure);
                warned = true;
                data.putString("npi_species", "Unknown");
            }
        }
    }

    enum Tooltip implements IEntityComponentProvider {
        INSTANCE;
        public ResourceLocation getUid() { return UID; }

        @Override public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!ClientOptions.current().jade()) return;
            CompoundTag data = accessor.getServerData();
            if (!data.contains("npi_species")) return;
            var origin = new OriginDisplay(data.getString("npi_id"), data.getString("npi_species"),
                data.contains("npi_form") ? data.getString("npi_form") : null);
            origin.lines().forEach(tooltip::add);
        }
    }
}
