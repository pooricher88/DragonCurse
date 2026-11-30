package com.madiig.dragoncurse.net;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.CurseState;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Net {
    public static final ResourceLocation STATE = DragonCurse.id("state");
    public static final ResourceLocation MARKER = DragonCurse.id("marker");
    public static final ResourceLocation PLACE_MARKER = DragonCurse.id("place_marker");

    /** Типи цілі мітки. */
    public static final int TARGET_BLOCK = 0, TARGET_ENTITY = 1, TARGET_POS = 2;
    public static final int MARKER_KINDS = 6; // 0..5 — типи, 6 — цифра

    private static final Map<UUID, Long> lastMarker = new HashMap<>();
    private static int markerCounter = 0;

    private Net() {}

    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(PLACE_MARKER, (server, player, handler, buf, responseSender) -> {
            int kind = buf.readVarInt();
            int digit = buf.readVarInt();
            int targetType = buf.readVarInt();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            int entityId = buf.readVarInt();
            server.execute(() -> handlePlaceMarker(server, player, kind, digit, targetType, x, y, z, entityId));
        });
    }

    private static void handlePlaceMarker(MinecraftServer server, ServerPlayer player, int kind, int digit,
                                          int targetType, double x, double y, double z, int entityId) {
        CurseState st = CurseState.get(server);
        if (st.roleOf(player.getUUID()) != Role.MUTE) {
            player.displayClientMessage(Component.literal("Мітки може ставити лише Німий").withStyle(ChatFormatting.RED), true);
            return;
        }
        long now = server.getTickCount();
        Long last = lastMarker.get(player.getUUID());
        if (last != null && now - last < 5) return; // антиспам
        lastMarker.put(player.getUUID(), now);

        if (kind < 0 || kind > MARKER_KINDS) return;
        if (kind == MARKER_KINDS && (digit < 1 || digit > 9)) return;
        if (player.position().distanceToSqr(x, y, z) > 80 * 80) return;
        if (targetType == TARGET_ENTITY) {
            Entity e = player.level().getEntity(entityId);
            if (e == null) targetType = TARGET_POS;
        }

        int id = ++markerCounter;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() != player.level()) continue;
            FriendlyByteBuf out = PacketByteBufs.create();
            out.writeVarInt(id);
            out.writeVarInt(kind);
            out.writeVarInt(digit);
            out.writeVarInt(targetType);
            out.writeDouble(x);
            out.writeDouble(y);
            out.writeDouble(z);
            out.writeVarInt(entityId);
            ServerPlayNetworking.send(p, MARKER, out);
        }
        player.level().playSound(null, x, y, z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 1.2f, 1.6f);
    }

    public static void sendState(ServerPlayer player, CurseState st) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(st.active);
        buf.writeBoolean(st.excaliburUnlocked);
        buf.writeVarInt(st.roleOf(player.getUUID()).ordinal());
        buf.writeVarInt(st.roles.size());
        st.roles.forEach((id, role) -> {
            buf.writeUUID(id);
            buf.writeVarInt(role.ordinal());
        });
        ServerPlayNetworking.send(player, STATE, buf);
    }

    public static void broadcastState(MinecraftServer server) {
        CurseState st = CurseState.get(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendState(p, st);
    }
}
