package net.neoforged.fml.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import java.util.concurrent.locks.ReentrantLock;

/** Test-only access to FML's sealed loaded-config implementation. No game, filesystem or mod container. */
public final class ConfigFixture {
    public static ModConfig client(IConfigSpec spec) {
        return new ModConfig(ModConfig.Type.CLIENT, spec, null, "fixture.toml", new ReentrantLock());
    }

    public static IConfigSpec.ILoadedConfig loaded(ModConfig client, CommentedConfig data) {
        return new LoadedConfig(data, null, client);
    }
}
