package com.nimmerland.pokemoninfo;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.*;

@EventBusSubscriber(modid=NimmerlandPokemonInfo.MOD_ID,value=Dist.CLIENT)
public final class PcOriginOverlay {
    private static final String PC = "com.cobblemon.mod.common.client.gui.pc.PCGUI";
    private static java.lang.reflect.Method storage, hovered, pokemon;
    private static java.lang.reflect.Field boxSlots, partySlots;
    private static boolean unavailable;

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!ClientOptions.PC.get() || !net.minecraft.client.gui.screens.Screen.hasShiftDown()) return;
        var screen=event.getScreen();
        if (unavailable || !screen.getClass().getName().equals(PC)) return;
        var index=OriginSync.clientSnapshot();
        if(index.isEmpty()) return;
        try {
            if(storage==null) {
                storage=screen.getClass().getMethod("getStorage");
                Class<?> widget=storage.getReturnType();
                boxSlots=widget.getDeclaredField("boxSlots");
                partySlots=widget.getDeclaredField("partySlots");
                boxSlots.setAccessible(true); partySlots.setAccessible(true);
                Class<?> slot=Class.forName("com.cobblemon.mod.common.client.gui.pc.StorageSlot");
                hovered=slot.getMethod("isHovered",int.class,int.class);
                pokemon=slot.getMethod("getPokemon");
            }
            Object widget=storage.invoke(screen);
            if(widget==null) return;
            Object target=null;
            for(var field:List.of(boxSlots,partySlots)) {
                for(Object slot:(List<?>)field.get(widget)) {
                    if(Boolean.TRUE.equals(hovered.invoke(slot,event.getMouseX(),event.getMouseY()))) {
                        target=pokemon.invoke(slot);
                        if(target!=null) break;
                    }
                }
                if(target!=null) break;
            }
            if(target==null) return;
            Object species=target.getClass().getMethod("getSpecies").invoke(target);
            String key=species.getClass().getMethod("getResourceIdentifier").invoke(species).toString().toLowerCase(Locale.ROOT);
            Object form=target.getClass().getMethod("getForm").invoke(target);
            String formName=form.getClass().getMethod("getName").invoke(form).toString().toLowerCase(Locale.ROOT);
            var lines=new ArrayList<Component>();
            if(ClientOptions.SPECIES.get()) lines.add(Component.translatable("nimmerland_pokemon_info.species_source",index.getOrDefault(key,"Unknown")));
            String formSource=index.get(key+"#"+formName);
            if(ClientOptions.FORM.get() && formSource!=null) lines.add(Component.translatable("nimmerland_pokemon_info.form_source",formSource));
            if(ClientOptions.RAW_IDS.get()) lines.add(Component.literal(key+(formName.isEmpty()?"":"#"+formName)));
            if(lines.isEmpty()) return;
            // Shift is deliberate: avoid replacing ordinary PC hover information.
            if(net.minecraft.client.gui.screens.Screen.hasShiftDown()) {
                event.getGuiGraphics().renderComponentTooltip(Minecraft.getInstance().font,lines,event.getMouseX(),event.getMouseY());
            }
        } catch(ReflectiveOperationException | RuntimeException | LinkageError e) {
            unavailable=true;
            com.mojang.logging.LogUtils.getLogger().warn("PC origin overlay disabled: incompatible Cobblemon API",e);
        }
    }
}
