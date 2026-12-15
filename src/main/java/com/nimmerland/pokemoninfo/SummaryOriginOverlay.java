package com.nimmerland.pokemoninfo;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import java.util.Locale;
import java.util.ArrayList;

@EventBusSubscriber(modid=NimmerlandPokemonInfo.MOD_ID,value=Dist.CLIENT)
public final class SummaryOriginOverlay {
    private static final String SUMMARY = "com.cobblemon.mod.common.client.gui.summary.Summary";
    private static java.lang.reflect.Method selected;
    private static boolean unavailable;
    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!ClientOptions.SUMMARY.get()) return;
        var screen=event.getScreen();
        if (!screen.getClass().getName().equals(SUMMARY) || unavailable) return;
        var index=OriginSync.clientSnapshot();
        if(index.isEmpty()) return;
        try {
            if(selected==null) selected=screen.getClass().getMethod("getSelectedPokemon$common");
            Object pokemon=selected.invoke(screen);
            if(pokemon==null) return;
            Object species=pokemon.getClass().getMethod("getSpecies").invoke(pokemon);
            String key=species.getClass().getMethod("getResourceIdentifier").invoke(species).toString().toLowerCase(Locale.ROOT);
            Object form=pokemon.getClass().getMethod("getForm").invoke(pokemon);
            String formName=form.getClass().getMethod("getName").invoke(form).toString().toLowerCase(Locale.ROOT);
            var lines=new ArrayList<Component>();
            if(ClientOptions.SPECIES.get()) lines.add(Component.translatable("nimmerland_pokemon_info.species_source",index.getOrDefault(key,"Unknown")));
            String formSource=index.get(key+"#"+formName);
            if(ClientOptions.FORM.get() && formSource!=null) lines.add(Component.translatable("nimmerland_pokemon_info.form_source",formSource));
            if(ClientOptions.RAW_IDS.get()) lines.add(Component.literal(key+(formName.isEmpty()?"":"#"+formName)));
            if(lines.isEmpty()) return;
            var font=Minecraft.getInstance().font;
            var graphics=event.getGuiGraphics();
            int x=4,y=4;
            Component label=Component.translatable("nimmerland_pokemon_info.summary_origin");
            int width=font.width(label)+8;
            graphics.fill(x,y,x+width,y+font.lineHeight+6,0xCC202028);
            graphics.drawString(font,label,x+4,y+3,0xFFE0D4FF,true);
            if(event.getMouseX()>=x && event.getMouseX()<x+width && event.getMouseY()>=y && event.getMouseY()<y+font.lineHeight+6) {
                graphics.renderComponentTooltip(font,lines,event.getMouseX(),event.getMouseY());
            }
        } catch(ReflectiveOperationException | RuntimeException | LinkageError e) {
            unavailable=true;
            com.mojang.logging.LogUtils.getLogger().warn("Summary origin overlay disabled: incompatible Cobblemon API",e);
        }
    }
}
