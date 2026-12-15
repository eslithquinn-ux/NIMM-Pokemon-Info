package com.nimmerland.pokemoninfo;

import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.cobblemon.mod.common.client.gui.pc.PCGUI;
import com.cobblemon.mod.common.client.gui.pc.StorageSlot;
import com.cobblemon.mod.common.client.gui.pc.StorageWidget;
import com.cobblemon.mod.common.client.gui.pokedex.PokedexGUI;
import com.cobblemon.mod.common.client.gui.summary.Summary;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.EnumSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = NimmerlandPokemonInfo.MOD_ID, value = Dist.CLIENT)
public final class OriginOverlays {
    private static final Component LABEL = Component.translatable("nimmerland_pokemon_info.summary_origin");
    private enum View { PC, SUMMARY, POKEDEX }
    private static final EnumSet<View> disabled = EnumSet.noneOf(View.class);

    // Kotlin exposes public methods for the values, but these four selectors have no getters.
    private static Field field(Class<?> owner, String name, Class<?> type) {
        try {
            Field field = owner.getDeclaredField(name);
            if (field.getType() != type || !field.trySetAccessible()) throw new NoSuchFieldException(name);
            return field;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read " + owner.getName() + "." + name, e);
        }
    }

    private static final class Slots {
        static final Field BOX = field(StorageWidget.class, "boxSlots", ArrayList.class);
        static final Field PARTY = field(StorageWidget.class, "partySlots", ArrayList.class);
    }

    private static final class Dex {
        static final Field ENTRY = field(PokedexGUI.class, "selectedEntry", PokedexEntry.class);
        static final Field FORM = field(PokedexGUI.class, "selectedForm", PokedexForm.class);
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        var index = OriginSync.clientSnapshot();
        if (index.isEmpty()) return;
        View view = switch (event.getScreen()) {
            case Summary ignored -> View.SUMMARY;
            case PCGUI ignored -> View.PC;
            case PokedexGUI ignored -> View.POKEDEX;
            default -> null;
        };
        if (view == null || disabled.contains(view)) return;
        var options = ClientOptions.current();
        if (!options.species() && !options.form() && !options.rawIds()) return;
        boolean formOnly = !options.species() && !options.rawIds();
        try {
            switch (view) {
                case SUMMARY -> {
                    if (!options.summary()) return;
                    var pokemon = ((Summary) event.getScreen()).getSelectedPokemon$common();
                    if (pokemon == null) return;
                    if (!formOnly && !labelHovered(event)) return;
                    var origin = OriginDisplay.of(pokemon, index);
                    if (!formOnly || (origin.form() != null && labelHovered(event))) tooltip(event, origin);
                }
                case PC -> {
                    if (!options.pc() || !Screen.hasShiftDown()) return;
                    var storage = ((PCGUI) event.getScreen()).getStorage();
                    if (!storage.getScreenLoaded() || storage.getDisplayConfirmRelease()) return;
                    Pokemon target = hovered(storage, Slots.BOX, event);
                    if (target == null) target = hovered(storage, Slots.PARTY, event);
                    if (target != null) tooltip(event, OriginDisplay.of(target, index));
                }
                case POKEDEX -> {
                    if (!options.pokedex()) return;
                    var dex = (PokedexGUI) event.getScreen();
                    var entry = (PokedexEntry) Dex.ENTRY.get(dex);
                    var form = (PokedexForm) Dex.FORM.get(dex);
                    if (entry == null || form == null) return;
                    if (!formOnly && !labelHovered(event)) return;
                    var origin = OriginDisplay.of(entry.getSpeciesId().toString(), form.getDisplayForm(), index);
                    if (formOnly && (origin.form() == null || !labelHovered(event))) return;
                    if (dex.getSufficientlyKnownForms(entry, dex.getTabInfoIndex()).contains(form)) tooltip(event, origin);
                }
            }
        } catch (IllegalAccessException | RuntimeException | LinkageError failure) {
            disabled.add(view);
            LogUtils.getLogger().warn("Disabled {} origin overlay for this session", view, failure);
        }
    }

    private static Pokemon hovered(StorageWidget storage, Field field, ScreenEvent.Render.Post event)
            throws IllegalAccessException {
        var slots = (ArrayList<?>) field.get(storage);
        for (int i = 0; i < slots.size(); i++) {
            var slot = (StorageSlot) slots.get(i);
            if (slot.isHovered(event.getMouseX(), event.getMouseY())) {
                var pokemon = slot.getPokemon();
                return pokemon != null && slot.shouldRender() ? pokemon : null;
            }
        }
        return null;
    }

    private static boolean labelHovered(ScreenEvent.Render.Post event) {
        var font = Minecraft.getInstance().font;
        var graphics = event.getGuiGraphics();
        int right = 12 + font.width(LABEL), bottom = 10 + font.lineHeight;
        graphics.fill(4, 4, right, bottom, 0xCC202028);
        graphics.drawString(font, LABEL, 8, 7, 0xFFE0D4FF, true);
        return event.getMouseX() >= 4 && event.getMouseX() < right
            && event.getMouseY() >= 4 && event.getMouseY() < bottom;
    }

    private static void tooltip(ScreenEvent.Render.Post event, OriginDisplay origin) {
        var lines = origin.lines();
        if (!lines.isEmpty()) event.getGuiGraphics().renderComponentTooltip(
            Minecraft.getInstance().font, lines, event.getMouseX(), event.getMouseY());
    }
}
