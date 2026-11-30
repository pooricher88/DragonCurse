package com.madiig.dragoncurse.client;

import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.LocalRole;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ClientState {
    public static final Map<UUID, Role> roles = new HashMap<>();
    public static final List<Marker> markers = new ArrayList<>();

    private ClientState() {}

    public static void readState(FriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        boolean excal = buf.readBoolean();
        Role mine = Role.byOrdinal(buf.readVarInt());
        int n = buf.readVarInt();
        Map<UUID, Role> m = new HashMap<>();
        for (int i = 0; i < n; i++) m.put(buf.readUUID(), Role.byOrdinal(buf.readVarInt()));
        apply(active, excal, mine, m);
    }

    private static void apply(boolean active, boolean excal, Role mine, Map<UUID, Role> m) {
        LocalRole.active = active;
        LocalRole.excaliburUnlocked = excal;
        LocalRole.role = mine;
        roles.clear();
        roles.putAll(m);
    }

    public static void reset() {
        apply(false, false, Role.NONE, Map.of());
        markers.clear();
    }

    /** Мітка Німого. */
    public static final class Marker {
        public final int id, kind, digit, targetType, entityId;
        public final double x, y, z;
        public final long createdAt;

        public Marker(int id, int kind, int digit, int targetType, double x, double y, double z, int entityId, long createdAt) {
            this.id = id;
            this.kind = kind;
            this.digit = digit;
            this.targetType = targetType;
            this.x = x;
            this.y = y;
            this.z = z;
            this.entityId = entityId;
            this.createdAt = createdAt;
        }
    }

    public static void addMarker(Marker m) {
        markers.add(m);
        while (markers.size() > 8) markers.remove(0);
    }
}
