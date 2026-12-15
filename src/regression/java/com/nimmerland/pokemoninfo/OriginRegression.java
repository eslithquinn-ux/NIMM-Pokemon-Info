package com.nimmerland.pokemoninfo;

import com.nimmerland.pokemoninfo.OriginSync.Batch;
import com.nimmerland.pokemoninfo.OriginSync.Receiver;
import com.electronwill.nightconfig.core.CommentedConfig;
import io.netty.buffer.Unpooled;
import net.neoforged.fml.config.ConfigFixture;
import net.neoforged.fml.event.config.ModConfigEvent;
import java.io.*;
import java.lang.reflect.Proxy;
import java.net.JarURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Predicate;
import java.util.jar.JarFile;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.objectweb.asm.*;

public final class OriginRegression {
    private static int checks;
    private static void check(boolean passed, String what) {
        if (!passed) throw new AssertionError(what);
        checks++;
    }

    private static void invalid(Runnable task) {
        try {
            task.run();
            throw new AssertionError("Invalid input accepted");
        } catch (IllegalArgumentException expected) {
            checks++;
        }
    }

    public static void main(String[] args) throws Exception {
        dependencies();
        boundaries();
        configuration();
        resources();
        network();
        System.out.println("Origin checks passed: " + checks);
    }

    private static void boundaries() throws IOException {
        for (String name : List.of("NimmerlandPokemonInfo", "OriginIndex", "OriginIndex$Snapshot", "SourceLabels",
                "OriginKeys", "OriginSync", "OriginSync$Batch", "OriginSync$Batch$1", "OriginSync$Receiver",
                "OriginDisplay", "ClientOptions", "jade/OriginPlugin$Data")) {
            try (var bytes = OriginRegression.class.getResourceAsStream(name + ".class")) {
                String pool = new String(Objects.requireNonNull(bytes).readAllBytes(), StandardCharsets.ISO_8859_1);
                check(!pool.contains("net/minecraft/client/") && !pool.contains("neoforge/client/")
                    && !pool.contains("com/cobblemon/mod/common/client/") && !pool.contains("dev/emi/")
                    && (name.startsWith("jade/") || !pool.contains("snownee/jade/")), name + " side dependencies");
            }
        }
    }

    private static void configuration() {
        var config = CommentedConfig.inMemory();
        var spec = ClientOptions.SPEC;
        check(!ClientOptions.current().emi(), "before config load");
        spec.correct(config);
        var client = ConfigFixture.client(spec);
        var loaded = ConfigFixture.loaded(client, config);
        spec.acceptConfig(loaded);
        ClientOptions.changed(new ModConfigEvent.Loading(client));
        var defaults = new ClientOptions(true, true, true, true, true, true, true, false);
        check(ClientOptions.current().equals(defaults), "defaults");
        for (String key : List.of("jade", "emi", "summary", "pc", "pokedex")) {
            config.set("integrations." + key, false);
            spec.acceptConfig(loaded);
            ClientOptions.changed(new ModConfigEvent.Reloading(client));
            var active = ClientOptions.current();
            check(active.equals(new ClientOptions(!key.equals("jade"), !key.equals("emi"), !key.equals("summary"),
                !key.equals("pc"), !key.equals("pokedex"), true, true, false)), key + " isolation");
            config.set("integrations." + key, true);
        }
        config.set("display.speciesOrigin", false);
        config.set("display.formOrigin", false);
        config.set("display.resourceIdentifiers", true);
        spec.acceptConfig(loaded);
        ClientOptions.changed(new ModConfigEvent.Reloading(client));
        check(ClientOptions.current().equals(new ClientOptions(true, true, true, true, true, false, false, true)), "raw only");
        spec.acceptConfig(null);
        ClientOptions.changed(new ModConfigEvent.Unloading(client));
        check(!ClientOptions.current().jade(), "config unload");
    }

    private static void dependencies() throws IOException {
        // Read classfiles only. No Kotlin singleton, registry, server or client initialization.
        String root = "com/cobblemon/mod/common/";
        String dex = "L" + root + "api/pokedex/entry/Pokedex";
        verifyFields(root + "client/gui/pokedex/PokedexGUI", Map.of(
            "selectedEntry", dex + "Entry;", "selectedForm", dex + "Form;"));
        verifyFields(root + "client/gui/pc/StorageWidget", Map.of(
            "boxSlots", "Ljava/util/ArrayList<L" + root + "client/gui/pc/BoxStorageSlot;>;",
            "partySlots", "Ljava/util/ArrayList<L" + root + "client/gui/pc/PartyStorageSlot;>;"));
        String resource = "/" + root + "api/pokemon/PokemonSpecies.class";
        var connection = (JarURLConnection) Objects.requireNonNull(OriginRegression.class.getResource(resource)).openConnection();
        connection.setUseCaches(false);
        int species = 0, forms = 0;
        try (JarFile jar = connection.getJarFile()) {
            for (var entry : Collections.list(jar.entries())) {
                String path = entry.getName();
                if (!path.startsWith("data/cobblemon/species/") || !path.endsWith(".json")) continue;
                try (var input = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                    var def = OriginKeys.parse("cobblemon", path, false, input);
                    if (def.invalidForms() > 0) throw new AssertionError(path);
                    species++;
                    forms += def.forms().size();
                    if (def.species().equals("cobblemon:charizard")) check(def.forms().contains("mega-x"), "Mega-X name");
                }
            }
        }
        check(species == 1025 && forms == 396, "Cobblemon 1.8.4 corpus");
        System.out.println("Parsed Cobblemon JAR: " + species + " species and " + forms + " forms");
    }

    private static void verifyFields(String owner, Map<String, String> expected) throws IOException {
        var found = new HashMap<String, String>();
        try (var bytes = OriginRegression.class.getResourceAsStream("/" + owner + ".class")) {
            new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                    if (expected.containsKey(name) && (access & Opcodes.ACC_STATIC) == 0) {
                        found.put(name, signature == null ? descriptor : signature);
                    }
                    return null;
                }
            }, ClassReader.SKIP_CODE);
        }
        check(found.equals(expected), owner + " fields " + found);
    }

    private static Resource resource(String pack, String json) {
        return new Resource(null, () -> new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8))) {
            @Override public String sourcePackId() { return pack; }
        };
    }

    @SuppressWarnings("unchecked")
    private static void resources() {
        var layers = Map.of(
            ResourceLocation.parse("nimm:species/sub/fox.json"), List.of(
                resource("file/base", "{}"), resource("file/top", "{\"forms\":[{\"name\":\"Ice\"}]}")),
            ResourceLocation.parse("addon:species_additions/form.json"), List.of(
                resource("file/extra", "{\"forms\":[{\"name\":\"Ice\"},null],\"target\":\"NIMM:Fox\"}")),
            ResourceLocation.parse("addon:species_additions/moves.json"), List.of(resource("file/patch", "{\"target\":\"FOX\"}")),
            ResourceLocation.parse("addon:species_additions/broken.json"), List.of(resource("file/bad", "{\"target\":12}")),
            ResourceLocation.parse("pixelmon:species/skip.json"), List.of(resource("file/bad", "{}")));
        var manager = (ResourceManager) Proxy.newProxyInstance(OriginRegression.class.getClassLoader(),
            new Class<?>[]{ResourceManager.class}, (proxy, method, args) -> {
                if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                if (method.getName().equals("equals")) return proxy == args[0];
                if (!method.getName().equals("listResourceStacks")) throw new AssertionError(method);
                var result = new TreeMap<ResourceLocation, List<Resource>>();
                layers.forEach((id, stack) -> {
                    if (id.getPath().startsWith(args[0] + "/") && ((Predicate<ResourceLocation>) args[1]).test(id)) {
                        result.put(id, stack);
                    }
                });
                return result;
            });
        var listener = new OriginIndex();
        var index = listener.prepare(manager, null);
        check(OriginIndex.labels().isEmpty(), "prepare must not publish");
        listener.apply(index, manager, null);
        check(OriginIndex.labels().isEmpty(), "apply is not proof of reload success");
        OriginIndex.activate(manager);
        check(OriginIndex.labels().size() == 2, "ignored namespace and modifier-only additions");
        check(index.packs().get("nimm:fox").equals(List.of("file/base", "file/top")), "observed layers");
        check(index.packs().get("nimm:fox#ice").equals(List.of("file/top", "file/extra")), "additions");
        var display = OriginDisplay.of("nimm:fox", "ICE", index.labels());
        check(display.form().equals("Datapack: top / Datapack: extra"), "form label");
        check(display.id().equals("nimm:fox#ice"), "raw ID");
        check(OriginDisplay.of("nimm:fox", "Other", index.labels()).form() == null, "exact match only");
        check(OriginDisplay.of("nimm:other", null, index.labels()).species().equals("Unknown"), "unknown");
        check(SourceLabels.label("mod/foo", id -> "Foo").equals("Foo"), "mod label");
        for (String id : List.of("mod_data", "mod_resources", "mod/foo,bar")) {
            check(SourceLabels.label(id, name -> "Wrong").contains("unresolved"), id);
        }
        check(SourceLabels.label("foo", id -> "Wrong").equals("foo"), "bare ID");
        check(OriginKeys.qualify("LUcARIO#MEGA").equals("cobblemon:lucario#mega"), "bare lookup");
        check(index.batches().getFirst().entries().equals(index.labels()), "labels in sync");
        var rejected = ResourceManager.Empty.INSTANCE;
        listener.apply(listener.prepare(rejected, null), rejected, null);
        check(OriginIndex.snapshot() == index, "failed reload cannot affect active data");
        listener.apply(index, manager, null);
        OriginIndex.activate(manager);
        check(OriginIndex.snapshot() == index, "select only matching manager");
        OriginIndex.activate(manager);
        check(OriginIndex.snapshot() == index, "repeat sync without reload");
        OriginIndex.clear();
        check(OriginIndex.labels().isEmpty(), "stop reset");
    }

    private static Map<String, String> entries(int n, String label) {
        var result = new LinkedHashMap<String, String>();
        for (int i = 0; i < n; i++) result.put("test:p" + i, label);
        return result;
    }

    private static void network() {
        var receiver = new Receiver();
        var input = entries(257, "Test");
        var pages = OriginSync.split(input);
        check(pages.size() == 3, "page count");
        var first = pages.getFirst();
        var last = pages.getLast();
        check(!receiver.receive(last), "missing start");
        check(receiver.receive(first) && receiver.snapshot().isEmpty(), "no partial publish");
        check(!receiver.receive(last), "gap");
        receiver.receive(first);
        check(!receiver.receive(new Batch(first.generation() + 1, 128, 257, pages.get(1).entries())), "mixed generations");
        receiver.receive(first);
        check(!receiver.receive(new Batch(first.generation(), 128, 257, first.entries())), "duplicate key");
        receiver.receive(first);
        check(!receiver.receive(new Batch(first.generation(), 128, 256, pages.get(1).entries())), "changed total");
        for (Batch batch : pages) check(receiver.receive(batch), "ordered batch");
        check(receiver.snapshot().equals(input), "complete");
        receiver.receive(first);
        check(!receiver.receive(last) && receiver.snapshot().equals(input), "preserve prior snapshot");
        receiver.receive(OriginSync.split(Map.of()).getFirst());
        check(receiver.snapshot().isEmpty(), "empty replaces old snapshot");
        receiver.receive(first);
        receiver.reset();
        check(!receiver.receive(pages.get(1)) && receiver.snapshot().isEmpty(), "disconnect reset");
        var replacement = OriginSync.split(entries(1, "New server"));
        receiver.receive(first);
        receiver.receive(replacement.getFirst());
        check(receiver.snapshot().equals(Map.of("test:p0", "New server")), "new start supersedes partial snapshot");
        receiver.reset();
        invalid(() -> new Batch(0, -128, 0, Map.of()));
        invalid(() -> new Batch(0, 0, 100001, Map.of()));
        invalid(() -> new Batch(0, 0, 2, Map.of("a:b", "test")));
        check(OriginSync.split(entries(128, "x")).size() == 1, "exact page boundary");
        check(OriginSync.split(entries(4200, "x".repeat(1024))).getFirst().total() == 0, "aggregate limit");
        var mixed = OriginSync.split(Map.of("a:b", "short", "a:" + "x".repeat(511), "long"));
        check(mixed.size() == 1 && mixed.getFirst().entries().equals(Map.of("a:b", "short")), "overlong key isolated");
        check(OriginSync.split(entries(100001, "x")).getFirst().total() == 0, "server key count limit");
        check(OriginSync.limit("abc😀defgh", 7).equals("abc..."), "safe truncation");

        var overflow = entries(4200, "x".repeat(1024));
        int offset = 0;
        var page = new HashMap<String, String>();
        for (var item : overflow.entrySet()) {
            page.put(item.getKey(), item.getValue());
            if (page.size() == 128 || offset + page.size() == overflow.size()) {
                boolean accepted = receiver.receive(new Batch(9, offset, overflow.size(), page));
                if (!accepted) break;
                offset += page.size();
                page.clear();
            }
        }
        check(offset < overflow.size() && receiver.snapshot().isEmpty(), "client aggregate budget");

        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var worst = new LinkedHashMap<String, String>();
            for (int i = 0; i < 128; i++) worst.put("x:y#" + (100 + i) + "界".repeat(505), "界".repeat(1024));
            var big = OriginSync.split(worst).getFirst();
            Batch.CODEC.encode(buf, big);
            check(buf.readableBytes() > 580000 && buf.readableBytes() < 1048576, "maximum page wire budget");
            check(Batch.CODEC.decode(buf).equals(big) && !buf.isReadable(), "wire round trip");
            buf.clear();
            buf.writeLong(1);
            buf.writeVarInt(0).writeVarInt(2).writeVarInt(2);
            buf.writeUtf("a:b").writeUtf("one").writeUtf("a:b").writeUtf("two");
            invalid(() -> Batch.CODEC.decode(buf));
            buf.clear();
            buf.writeLong(1);
            buf.writeVarInt(0).writeVarInt(129).writeVarInt(129);
            invalid(() -> Batch.CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }
}
