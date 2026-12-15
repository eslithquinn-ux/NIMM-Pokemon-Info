package com.nimmerland.pokemoninfo.emi;

import dev.emi.emi.runtime.EmiReloadManager;

/** Isolated optional client integration. */
public final class EmiRefresh {
    public static void refresh() { EmiReloadManager.reload(); }
}
