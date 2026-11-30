package com.madiig.dragoncurse.curse;

import com.madiig.dragoncurse.Role;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Збережений стан прокляття для світу. */
public class CurseState extends SavedData {
    public static final String NAME = "dragoncurse_state";

    public boolean active = false;
    public boolean excaliburUnlocked = false;
    public boolean curseLifted = false;
    public final Map<UUID, Role> roles = new HashMap<>();

    public float sharedHealth = 20f;
    public int sharedFood = 20;
    public float sharedSaturation = 5f;
    public int regenTimer = 0;

    public static CurseState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(CurseState::load, CurseState::new, NAME);
    }

    public Role roleOf(UUID id) {
        return roles.getOrDefault(id, Role.NONE);
    }

    public static CurseState load(CompoundTag tag) {
        CurseState s = new CurseState();
        s.active = tag.getBoolean("active");
        s.excaliburUnlocked = tag.getBoolean("excalibur");
        s.curseLifted = tag.getBoolean("lifted");
        s.sharedHealth = tag.contains("hp") ? tag.getFloat("hp") : 20f;
        s.sharedFood = tag.contains("food") ? tag.getInt("food") : 20;
        s.sharedSaturation = tag.contains("sat") ? tag.getFloat("sat") : 5f;
        ListTag list = tag.getList("roles", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            s.roles.put(e.getUUID("id"), Role.byId(e.getString("role")));
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("active", active);
        tag.putBoolean("excalibur", excaliburUnlocked);
        tag.putBoolean("lifted", curseLifted);
        tag.putFloat("hp", sharedHealth);
        tag.putInt("food", sharedFood);
        tag.putFloat("sat", sharedSaturation);
        ListTag list = new ListTag();
        roles.forEach((id, role) -> {
            CompoundTag e = new CompoundTag();
            e.putUUID("id", id);
            e.putString("role", role.id);
            list.add(e);
        });
        tag.put("roles", list);
        return tag;
    }
}
