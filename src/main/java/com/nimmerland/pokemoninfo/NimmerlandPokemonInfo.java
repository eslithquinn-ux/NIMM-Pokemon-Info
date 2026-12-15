package com.nimmerland.pokemoninfo;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;

@Mod(NimmerlandPokemonInfo.MOD_ID)
public final class NimmerlandPokemonInfo {
    public static final String MOD_ID = "nimmerland_pokemon_info";

    public NimmerlandPokemonInfo(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer container) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            modBus.addListener(ClientOptions::changed);
            container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, ClientOptions.SPEC);
        }
        modBus.addListener(OriginSync::register);
        NeoForge.EVENT_BUS.addListener(this::syncDatapack);
        NeoForge.EVENT_BUS.addListener(this::registerReload);
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::serverStarting);
        NeoForge.EVENT_BUS.addListener(this::serverStopped);
        LogUtils.getLogger().info("Nimmerland Pokémon Info runtime index enabled.");
    }
    private void syncDatapack(net.neoforged.neoforge.event.OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            OriginIndex.activate(event.getPlayerList().getServer().getResourceManager());
        }
        event.getRelevantPlayers().forEach(OriginSync::send);
    }
    private void registerReload(AddReloadListenerEvent event) {
        event.addListener(new OriginIndex());
    }
    private void serverStarting(ServerAboutToStartEvent event) {
        OriginIndex.activate(event.getServer().getResourceManager());
    }
    private void serverStopped(ServerStoppedEvent event) {
        OriginIndex.clear();
    }
    private void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pokeorigin")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("status").executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal("Indexed species/form keys: " + OriginIndex.snapshot().packs().size()), false);
                return 1;
            }))
            .then(Commands.literal("lookup").then(Commands.argument("pokemon", StringArgumentType.greedyString()).executes(ctx -> {
                String key = OriginKeys.qualify(StringArgumentType.getString(ctx, "pokemon").trim());
                var snapshot = OriginIndex.snapshot();
                var sources = snapshot.packs().getOrDefault(key, java.util.List.of());
                String message = key + ": " + (sources.isEmpty() ? "No observed definition" :
                    snapshot.labels().get(key) + " [pack IDs: " + String.join(" / ", sources) + "]");
                ctx.getSource().sendSuccess(() -> Component.literal(OriginSync.limit(message, 8192)), false);
                return sources.isEmpty() ? 0 : 1;
            }))));
    }
}
