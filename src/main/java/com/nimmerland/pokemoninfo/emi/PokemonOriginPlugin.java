package com.nimmerland.pokemoninfo.emi;

import com.nimmerland.pokemoninfo.OriginSync;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import java.util.List;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;

@EmiEntrypoint
public final class PokemonOriginPlugin implements EmiPlugin {
    @Override public void register(EmiRegistry registry) {
        OriginSync.clientSnapshot().forEach((key, source) -> {
            var stack = new OriginStack(key, source);
            registry.addEmiStack(stack);
            registry.addAlias(stack, Component.literal(source));
            registry.addAlias(stack, Component.literal(key));
        });
    }

    private static final class OriginStack extends EmiStack {
        private final String key, source;
        OriginStack(String key, String source) { this.key=key; this.source=source; }
        @Override public EmiStack copy() { return new OriginStack(key,source); }
        @Override public boolean isEmpty() { return false; }
        @Override public DataComponentPatch getComponentChanges() { return DataComponentPatch.EMPTY; }
        @Override public Object getKey() { return getId(); }
        @Override public ResourceLocation getId() {
            return ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info","pokemon/"+HexFormat.of().formatHex(key.getBytes(StandardCharsets.UTF_8)));
        }
        @Override public Component getName() { return Component.literal(key); }
        @Override public List<Component> getTooltipText() {
            return List.of(getName(), Component.literal("Observed source: "+source), Component.literal("Information only"));
        }
        @Override public List<ClientTooltipComponent> getTooltip() {
            return getTooltipText().stream().map(t->ClientTooltipComponent.create(t.getVisualOrderText())).toList();
        }
        @Override public void render(GuiGraphics graphics,int x,int y,float delta,int flags) {
            EmiStack.of(Items.KNOWLEDGE_BOOK).render(graphics,x,y,delta,flags);
        }
    }
}
