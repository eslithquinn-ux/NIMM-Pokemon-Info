package com.nimmerland.pokemoninfo;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;

@Mod(NimmerlandPokemonInfo.MOD_ID)
public final class NimmerlandPokemonInfo {
    public static final String MOD_ID = "nimmerland_pokemon_info";

    public NimmerlandPokemonInfo(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer container) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, ClientOptions.SPEC);
        }
        modBus.addListener(OriginSync::register);
        NeoForge.EVENT_BUS.addListener(this::syncDatapack);
        NeoForge.EVENT_BUS.addListener(this::registerReload);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::serverStopped);
        LogUtils.getLogger().info("Nimmerland Pokémon Info runtime index enabled.");
    }
    private void syncDatapack(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(OriginSync::send);
    }
    private void registerReload(AddReloadListenerEvent event) {
        event.addListener((ResourceManagerReloadListener) OriginIndex::reload);
    }
    private void serverStopped(ServerStoppedEvent event) {
        OriginIndex.clear();
    }
    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pokeorigin")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("status").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal("Indexed species/form keys: " + OriginIndex.snapshot().size()), false);
                return 1;
            }))
            .then(Commands.literal("lookup").then(Commands.argument("pokemon", StringArgumentType.greedyString()).executes(ctx -> {
                String key = StringArgumentType.getString(ctx,"pokemon").trim();
                if (!key.contains(":")) key = "cobblemon:" + key;
                var sources = OriginIndex.lookup(key);
                String message = key + ": " + (sources.isEmpty() ? "No observed definition" : SourceLabels.describe(sources) + " [pack IDs: " + String.join(" / ", sources) + "]");
                ctx.getSource().sendSuccess(() -> Component.literal(message), false);
                return sources.isEmpty() ? 0 : 1;
            }))));
    }
}
