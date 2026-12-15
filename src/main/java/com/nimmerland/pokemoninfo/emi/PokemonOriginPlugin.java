package com.nimmerland.pokemoninfo.emi;

import com.nimmerland.pokemoninfo.OriginSync;
import com.nimmerland.pokemoninfo.ClientOptions;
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
import java.util.Locale;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import java.util.HexFormat;
import java.nio.charset.StandardCharsets;

@EmiEntrypoint
public final class PokemonOriginPlugin implements EmiPlugin {
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
        ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info","pokemon_origin"),
        EmiStack.of(Items.KNOWLEDGE_BOOK));
    @Override public void register(EmiRegistry registry) {
        if (!ClientOptions.EMI.get()) return;
        registry.addCategory(CATEGORY);
        OriginSync.clientSnapshot().forEach((key, source) -> {
            var stack = new OriginStack(key, source);
            registry.addEmiStack(stack);
            registry.addRecipe(new OriginPage(stack));
            registry.addAlias(stack, Component.literal(source));
            registry.addAlias(stack, Component.literal(key));
        });
    }

    private static String readable(String id) {
        String[] parts = id.replace('_',' ').replace('-',' ').split(" +");
        return java.util.Arrays.stream(parts).filter(s->!s.isEmpty())
            .map(s->s.substring(0,1).toUpperCase(Locale.ROOT)+s.substring(1))
            .collect(java.util.stream.Collectors.joining(" "));
    }
    private record OriginPage(OriginStack stack) implements EmiRecipe {
        public EmiRecipeCategory getCategory() { return CATEGORY; }
        public ResourceLocation getId() { return ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info","/"+stack.getId().getPath()); }
        public List<EmiIngredient> getInputs() { return List.of(); }
        public List<EmiStack> getOutputs() { return List.of(stack); }
        public int getDisplayWidth() { return 160; }
        public int getDisplayHeight() { return 108; }
        public boolean supportsRecipeTree() { return false; }
        public boolean hideCraftable() { return true; }
        public void addWidgets(WidgetHolder widgets) {
            widgets.addSlot(stack, 0, 0);
            var font = Minecraft.getInstance().font;
            int y = 22;
            for (Component text : stack.getTooltipText()) {
                for (var line : font.split(text, 156)) {
                    if (y + 10 > widgets.getHeight()) {
                        widgets.addTooltipText(stack.getTooltipText(),0,0,widgets.getWidth(),widgets.getHeight());
                        return;
                    }
                    widgets.addText(line,2,y,0x404040,false);
                    y+=10;
                }
            }
        }
    }

    private static final class OriginStack extends EmiStack {
        private final String key, source;
        private volatile CobblemonVisuals.Visual visual;
        private volatile boolean resolved;
        private synchronized CobblemonVisuals.Visual visual() {
            if (!resolved) { visual = CobblemonVisuals.resolve(key); resolved = true; }
            return visual;
        }
        OriginStack(String key, String source) { this.key=key; this.source=source; }
        @Override public EmiStack copy() { var copy = new OriginStack(key,source); copy.visual=visual; copy.resolved=resolved; return copy; }
        @Override public boolean isEmpty() { return false; }
        @Override public DataComponentPatch getComponentChanges() { return DataComponentPatch.EMPTY; }
        @Override public Object getKey() { return getId(); }
        @Override public ResourceLocation getId() {
            return ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info","pokemon/"+HexFormat.of().formatHex(key.getBytes(StandardCharsets.UTF_8)));
        }
        @Override public Component getName() { var v = visual();
            if (v != null) return v.name();
            String[] parts = key.split("#",2);
            String species = parts[0].substring(parts[0].indexOf(':')+1);
            return Component.literal(readable(species)+(parts.length>1?" ("+readable(parts[1])+")":"")); }
        @Override public List<Component> getTooltipText() {
            return List.of(getName(), Component.literal(key.contains("#")?"Form definition":"Species definition"), Component.literal("Observed source: "+source), Component.literal("ID: "+key), Component.literal("Information only"));
        }
        @Override public List<ClientTooltipComponent> getTooltip() {
            return getTooltipText().stream().map(t->ClientTooltipComponent.create(t.getVisualOrderText())).toList();
        }
        @Override public void render(GuiGraphics graphics,int x,int y,float delta,int flags) {
            var v = visual();
            if (v != null && !v.icon().isEmpty()) {
                EmiStack.of(v.icon()).render(graphics,x,y,delta,flags);
                return;
            }
            EmiStack.of(key.contains("#") ? Items.ENCHANTED_BOOK : Items.KNOWLEDGE_BOOK).render(graphics,x,y,delta,flags);
        }
    }
}
