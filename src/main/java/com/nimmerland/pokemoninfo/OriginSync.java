package com.nimmerland.pokemoninfo;

import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class OriginSync {
    private OriginSync() {}

    // At most 128 * (3 * (512 + 1024) + 4) + 18 bytes, below 1 MiB.
    static final int PAGE = 128, MAX_KEYS = 100_000, MAX_KEY = 512, MAX_LABEL = 1024;
    static final int MAX_CHARS = 4 * 1024 * 1024;
    private static final AtomicLong GENERATION = new AtomicLong();
    private static final Receiver CLIENT = new Receiver();

    public static Map<String, String> clientSnapshot() { return CLIENT.snapshot(); }
    static void clearClient() { CLIENT.reset(); }

    public static String limit(String value, int max) {
        if (value.length() <= max) return value;
        int end = max - 3;
        if (Character.isHighSurrogate(value.charAt(end - 1))) end--;
        return value.substring(0, end) + "...";
    }

    /** Constructed once per resource reload, shared by every connection. */
    static List<Batch> split(Map<String, String> labels) {
        long generation = GENERATION.incrementAndGet();
        var result = new ArrayList<Batch>();
        var page = new LinkedHashMap<String, String>();
        int total = 0, chars = 0, offset = 0, shortened = 0;
        for (String key : labels.keySet()) {
            if (key.length() <= MAX_KEY && OriginKeys.valid(key)) total++;
        }
        if (total != labels.size()) {
            LogUtils.getLogger().warn("Skipped {} malformed or overlong sync keys", labels.size() - total);
        }
        for (var entry : labels.entrySet()) {
            String key = entry.getKey();
            if (total != labels.size() && (key.length() > MAX_KEY || !OriginKeys.valid(key))) continue;
            String label = limit(entry.getValue(), MAX_LABEL);
            if (label.length() != entry.getValue().length()) shortened++;
            chars += key.length() + label.length();
            if (total > MAX_KEYS || chars > MAX_CHARS) {
                LogUtils.getLogger().warn("Origin sync limits exceeded, sending empty snapshot ({} keys)", total);
                return List.of(new Batch(generation, 0, 0, Map.of()));
            }
            page.put(key, label);
            if (page.size() == PAGE) {
                result.add(new Batch(generation, offset, total, page));
                offset += PAGE;
                page.clear();
            }
        }
        if (shortened > 0) LogUtils.getLogger().warn("Shortened {} long origin labels for sync", shortened);
        if (!page.isEmpty() || total == 0) result.add(new Batch(generation, offset, total, page));
        return List.copyOf(result);
    }

    record Batch(long generation, int offset, int total, Map<String, String> entries) implements CustomPacketPayload {
        static final Type<Batch> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            NimmerlandPokemonInfo.MOD_ID, "origin_batch_v2"));

        Batch {
            validate(offset, total, entries.size());
            entries = Map.copyOf(entries);
        }

        private static void validate(int offset, int total, int size) {
            if (total < 0 || total > MAX_KEYS || offset < 0 || offset % PAGE != 0
                || offset > total || (offset == total && total != 0) || size != Math.min(PAGE, total - offset)) {
                throw new IllegalArgumentException("Invalid origin batch bounds");
            }
        }

        static final StreamCodec<FriendlyByteBuf, Batch> CODEC = new StreamCodec<>() {
            public Batch decode(FriendlyByteBuf buf) {
                long generation = buf.readLong();
                int offset = buf.readVarInt(), total = buf.readVarInt(), size = buf.readVarInt();
                validate(offset, total, size);
                var entries = new HashMap<String, String>();
                for (int i = 0; i < size; i++) {
                    String key = buf.readUtf(MAX_KEY);
                    if (!OriginKeys.valid(key) || entries.put(key, buf.readUtf(MAX_LABEL)) != null) {
                        throw new IllegalArgumentException("Invalid or duplicate origin key");
                    }
                }
                return new Batch(generation, offset, total, entries);
            }

            public void encode(FriendlyByteBuf buf, Batch batch) {
                buf.writeLong(batch.generation);
                buf.writeVarInt(batch.offset);
                buf.writeVarInt(batch.total);
                buf.writeVarInt(batch.entries.size());
                batch.entries.forEach((key, value) -> {
                    buf.writeUtf(key, MAX_KEY);
                    buf.writeUtf(value, MAX_LABEL);
                });
            }
        };

        @Override public Type<Batch> type() { return TYPE; }
    }

    /** Only the client main thread mutates staging. EMI workers only see immutable snapshots. */
    static final class Receiver {
        private volatile Map<String, String> published = Map.of();
        private Map<String, String> staging;
        private long generation;
        private int total, chars;

        Map<String, String> snapshot() { return published; }

        void reset() {
            staging = null;
            published = Map.of();
        }

        boolean receive(Batch batch) {
            if (batch.offset == 0) {
                generation = batch.generation;
                total = batch.total;
                chars = 0;
                staging = new HashMap<>();
            }
            if (staging == null || generation != batch.generation || total != batch.total || staging.size() != batch.offset) {
                staging = null;
                return false;
            }
            for (var entry : batch.entries.entrySet()) {
                chars += entry.getKey().length() + entry.getValue().length();
                if (chars > MAX_CHARS || staging.putIfAbsent(entry.getKey(), entry.getValue()) != null) {
                    staging = null;
                    return false;
                }
            }
            if (staging.size() == total) {
                published = Map.copyOf(staging);
                staging = null;
            }
            return true;
        }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        // NeoForge's default MAIN handler already enqueues. Complete before the following recipe update.
        event.registrar("2").optional().playToClient(Batch.TYPE, Batch.CODEC, (batch, context) -> {
            if (context.listener().isAcceptingMessages() && !CLIENT.receive(batch)) {
                LogUtils.getLogger().warn("Discarded inconsistent origin snapshot at offset {}", batch.offset);
            }
        });
    }

    static void send(ServerPlayer player) {
        if (player.connection.hasChannel(Batch.TYPE)) {
            for (var batch : OriginIndex.snapshot().batches()) PacketDistributor.sendToPlayer(player, batch);
        }
    }
}
