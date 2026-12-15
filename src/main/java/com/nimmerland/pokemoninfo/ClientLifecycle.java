package com.nimmerland.pokemoninfo;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(modid=NimmerlandPokemonInfo.MOD_ID,value=Dist.CLIENT)
public final class ClientLifecycle {
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        OriginSync.clearClient();
    }
}
