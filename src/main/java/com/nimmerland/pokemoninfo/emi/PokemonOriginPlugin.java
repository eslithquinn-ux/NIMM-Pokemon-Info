package com.nimmerland.pokemoninfo.emi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.nimmerland.pokemoninfo.ClientLifecycle;
import com.nimmerland.pokemoninfo.ClientOptions;
import com.nimmerland.pokemoninfo.OriginSync;
import com.nimmerland.pokemoninfo.NimmerlandPokemonInfo;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.serializer.EmiIngredientSerializer;
import dev.emi.emi.api.widget.WidgetHolder;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

@EmiEntrypoint
public final class PokemonOriginPlugin implements EmiPlugin {
    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
        ResourceLocation.fromNamespaceAndPath(NimmerlandPokemonInfo.MOD_ID, "pokemon_origin"),
        EmiStack.of(Items.KNOWLEDGE_BOOK));
    @Override public void initialize(EmiInitRegistry registry) {
        registry.addIngredientSerializer(OriginStack.class, new Serializer());
    }

    @Override public void register(EmiRegistry registry) {
        var snapshot = OriginSync.clientSnapshot();
        if (!ClientOptions.current().emi() || snapshot.isEmpty()) return;
        registry.addCategory(CATEGORY);
        snapshot.forEach((key, source) -> {
            var stack = new OriginStack(key);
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
        public ResourceLocation getId() { return ResourceLocation.fromNamespaceAndPath(NimmerlandPokemonInfo.MOD_ID, "/"+stack.getId().getPath()); }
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
            var tooltip = stack.getTooltipText();
            for (Component text : tooltip) {
                for (var line : font.split(text, 156)) {
                    if (y + 10 > widgets.getHeight()) {
                        widgets.addTooltipText(tooltip, 0, 0, widgets.getWidth(), widgets.getHeight());
                        return;
                    }
                    widgets.addText(line,2,y,0x404040,false);
                    y+=10;
                }
            }
        }
    }

    // A favorite is an identifier. Never persist one server's source labels into another session.
    private static final class Serializer implements EmiIngredientSerializer<OriginStack> {
        @Override public String getType() { return "nimmerland_pokemon_info:origin"; }

        @Override public JsonElement serialize(OriginStack stack) {
            var json = new JsonObject();
            json.addProperty("type", getType());
            json.addProperty("key", stack.key);
            return json;
        }

        @Override public EmiIngredient deserialize(JsonElement json) {
            if (!ClientOptions.current().emi() || !json.isJsonObject()) return EmiStack.EMPTY;
            var id = json.getAsJsonObject().get("key");
            if (id == null || !id.isJsonPrimitive() || !id.getAsJsonPrimitive().isString()) return EmiStack.EMPTY;
            String key = id.getAsString();
            return OriginSync.clientSnapshot().containsKey(key) ? new OriginStack(key) : EmiStack.EMPTY;
        }
    }

    private static final class OriginStack extends EmiStack {
        private final String key;
        private final ResourceLocation id;
        private final Component name;
        private final CobblemonVisuals visual;

        OriginStack(String key) {
            this.key = key;
            id = ResourceLocation.fromNamespaceAndPath(NimmerlandPokemonInfo.MOD_ID,
                "pokemon/" + HexFormat.of().formatHex(key.getBytes(StandardCharsets.UTF_8)));
            String[] parts = key.split("#", 2);
            String fallback = readable(parts[0].substring(parts[0].indexOf(':') + 1));
            String translation = ClientLifecycle.translation(parts[0]);
            var title = translation == null ? Component.literal(fallback) :
                Component.translatableWithFallback(translation, fallback);
            name = parts.length > 1 ? title.append(" (" + readable(parts[1]) + ")") : title;
            visual = new CobblemonVisuals();
        }

        private OriginStack(OriginStack original) {
            key = original.key;
            id = original.id;
            name = original.name;
            visual = original.visual;
            comparison = original.comparison;
            amount = original.amount;
            chance = original.chance;
            setRemainder(original.getRemainder());
        }

        @Override public EmiStack copy() { return new OriginStack(this); }
        @Override public boolean isEmpty() { return false; }
        @Override public DataComponentPatch getComponentChanges() { return DataComponentPatch.EMPTY; }
        @Override public Object getKey() { return id; }
        @Override public ResourceLocation getId() { return id; }
        @Override public Component getName() { return name; }

        @Override public List<Component> getTooltipText() {
            String source = OriginSync.clientSnapshot().getOrDefault(key, "Unknown");
            return List.of(name, Component.literal(key.contains("#") ? "Form definition" : "Species definition"),
                Component.literal("Observed source: " + source), Component.literal("ID: " + key),
                Component.literal("Information only"));
        }

        @Override public List<ClientTooltipComponent> getTooltip() {
            return getTooltipText().stream().map(t -> ClientTooltipComponent.create(t.getVisualOrderText())).toList();
        }

        @Override public void render(GuiGraphics graphics, int x, int y, float delta, int flags) {
            visual.icon(key).render(graphics, x, y, delta, flags);
        }
    }
}
