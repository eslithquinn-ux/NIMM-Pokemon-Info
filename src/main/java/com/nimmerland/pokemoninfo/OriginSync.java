package com.nimmerland.pokemoninfo;

import java.util.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class OriginSync {
    private OriginSync() {}
    private static volatile Map<String,String> clientIndex = Map.of();
    private static Map<String,String> staging = new HashMap<>();
    private static final int MAX_ENTRIES = 128;
    private static final int MAX_SNAPSHOT = 100_000;
    private static boolean receiving;
    public static Map<String,String> clientSnapshot() { return clientIndex; }
    public static void clearClient() { clientIndex = Map.of(); staging = new HashMap<>(); receiving=false; }

    public record Batch(boolean first, boolean last, Map<String,String> entries) implements CustomPacketPayload {
        public static final Type<Batch> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("nimmerland_pokemon_info","origin_batch"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Batch> CODEC = new StreamCodec<>() {
            public Batch decode(RegistryFriendlyByteBuf buf) {
                boolean first = buf.readBoolean(), last = buf.readBoolean();
                int size = buf.readVarInt();
                if (size < 0 || size > MAX_ENTRIES) throw new IllegalArgumentException("Invalid origin batch size");
                Map<String,String> entries = new HashMap<>();
                for (int i=0;i<size;i++) entries.put(buf.readUtf(512),buf.readUtf(1024));
                return new Batch(first,last,entries);
            }
            public void encode(RegistryFriendlyByteBuf buf,Batch batch) {
                buf.writeBoolean(batch.first()); buf.writeBoolean(batch.last());
                buf.writeVarInt(batch.entries().size());
                batch.entries().forEach((key,value)->{buf.writeUtf(key,512);buf.writeUtf(value,1024);});
            }
        };
        @Override public Type<Batch> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Batch.TYPE,Batch.CODEC,(batch,context)->{
            context.enqueueWork(()->{
                if(batch.first()) { staging = new HashMap<>(); receiving=true; }
                if(!receiving) return;
                if(staging.size()+batch.entries().size()>MAX_SNAPSHOT) {
                    staging.clear(); receiving=false;
                    com.mojang.logging.LogUtils.getLogger().warn("Discarded oversized Pokémon origin snapshot");
                    return;
                }
                staging.putAll(batch.entries());
                if(batch.last()) {clientIndex = Map.copyOf(staging); staging = new HashMap<>(); receiving=false; refreshEmi();}
            });
        });
    }
    private static void refreshEmi() {
        if (!net.neoforged.fml.ModList.get().isLoaded("emi") || !ClientOptions.EMI.get()) return;
        try {
            Class.forName("com.nimmerland.pokemoninfo.emi.EmiRefresh").getMethod("refresh").invoke(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not refresh optional EMI index",e);
        }
    }
    public static void send(ServerPlayer player) {
        if (!player.connection.hasChannel(Batch.TYPE)) return;
        var entries = OriginIndex.snapshot().entrySet().stream().filter(e->e.getKey().length()<=512).toList();
        if(entries.size()>MAX_SNAPSHOT) {
            com.mojang.logging.LogUtils.getLogger().warn("Origin index exceeds synchronization limit; sending empty snapshot");
            PacketDistributor.sendToPlayer(player,new Batch(true,true,Map.of())); return;
        }
        if(entries.isEmpty()) {PacketDistributor.sendToPlayer(player,new Batch(true,true,Map.of()));return;}
        for(int start=0;start<entries.size();start+=MAX_ENTRIES) {
            int end=Math.min(start+MAX_ENTRIES,entries.size());
            Map<String,String> batch=new LinkedHashMap<>();
            for(int i=start;i<end;i++) {
                var e=entries.get(i);
                String label=SourceLabels.describe(e.getValue());
                if(label.length()>1024) label=label.substring(0,1021)+"...";
                batch.put(e.getKey(),label);
            }
            PacketDistributor.sendToPlayer(player,new Batch(start==0,end==entries.size(),batch));
        }
    }
}
