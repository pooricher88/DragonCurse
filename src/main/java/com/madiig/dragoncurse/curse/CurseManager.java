package com.madiig.dragoncurse.curse;

import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.mixin.FoodDataAccessor;
import com.madiig.dragoncurse.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;

import java.util.*;

/** Логіка прокляття: ролі, спільне здоров'я та голод. */
public final class CurseManager {
    private static final Map<UUID, Float> lastHealth = new HashMap<>();
    private static final Map<UUID, Integer> lastFood = new HashMap<>();
    private static final Map<UUID, Float> lastSat = new HashMap<>();

    private CurseManager() {}

    public static boolean isActive(MinecraftServer server) {
        return server != null && CurseState.get(server).active;
    }

    public static Role role(Player player) {
        if (!(player instanceof ServerPlayer sp)) return Role.NONE;
        CurseState st = CurseState.get(sp.server);
        if (!st.active) return Role.NONE;
        return st.roleOf(player.getUUID());
    }

    // ------------------------------------------------------------------ старт / стоп

    public static int start(MinecraftServer server) {
        CurseState st = CurseState.get(server);
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        Collections.shuffle(players);
        List<Role> pool = new ArrayList<>(List.of(Role.BLIND, Role.DEAF, Role.MUTE));
        Collections.shuffle(pool);
        st.roles.clear();
        for (int i = 0; i < players.size(); i++) {
            st.roles.put(players.get(i).getUUID(), i < pool.size() ? pool.get(i) : Role.NONE);
        }
        st.active = true;
        st.curseLifted = false;
        resetShared(st);
        st.setDirty();

        for (ServerPlayer p : players) {
            p.setHealth(p.getMaxHealth());
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(5f);
            lastHealth.remove(p.getUUID());
            lastFood.remove(p.getUUID());
            lastSat.remove(p.getUUID());
            Role r = st.roleOf(p.getUUID());
            announceRole(p, r);
            if (r == Role.MUTE) giveBook(p);
        }
        server.getPlayerList().broadcastSystemMessage(Component.literal(
                "Ви пішли на Дракона без Екскалібура і програли. Дракон прокляв вас і стер вам пам'ять... " +
                "Лише Німий пам'ятає крафти. Креслення Екскалібура сховане у Пекельній фортеці, під охороною Мега Іфрита.")
                .withStyle(ChatFormatting.DARK_PURPLE), false);
        Net.broadcastState(server);
        return players.size();
    }

    public static void stop(MinecraftServer server, boolean lifted) {
        CurseState st = CurseState.get(server);
        st.active = false;
        st.curseLifted = lifted;
        st.setDirty();
        Net.broadcastState(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (lifted) {
                title(p, Component.literal("Прокляття знято!").withStyle(ChatFormatting.GOLD),
                        Component.literal("Ви знову бачите, чуєте і говорите").withStyle(ChatFormatting.YELLOW));
                p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1f, 1f);
            }
        }
    }

    public static void setRole(MinecraftServer server, ServerPlayer player, Role role) {
        CurseState st = CurseState.get(server);
        st.roles.put(player.getUUID(), role);
        st.setDirty();
        lastHealth.remove(player.getUUID());
        lastFood.remove(player.getUUID());
        lastSat.remove(player.getUUID());
        if (st.active) {
            announceRole(player, role);
            if (role == Role.MUTE && !hasBook(player)) giveBook(player);
        }
        Net.broadcastState(server);
    }

    private static void resetShared(CurseState st) {
        st.sharedHealth = 20f;
        st.sharedFood = 20;
        st.sharedSaturation = 5f;
        st.regenTimer = 0;
    }

    private static void announceRole(ServerPlayer p, Role r) {
        title(p, Component.literal(r.uaName).withStyle(r.color, ChatFormatting.BOLD),
                Component.literal(r.description()).withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(Component.literal("Твоя роль: ").append(Component.literal(r.uaName).withStyle(r.color, ChatFormatting.BOLD))
                .append(Component.literal(" — " + r.description()).withStyle(ChatFormatting.GRAY)));
        p.playNotifySound(SoundEvents.WITHER_SPAWN, SoundSource.MASTER, 0.5f, 0.6f);
    }

    public static void title(ServerPlayer p, Component title, Component sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    public static boolean hasBook(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
            if (p.getInventory().getItem(i).is(ModItems.CURSE_BOOK)) return true;
        return false;
    }

    public static void giveBook(ServerPlayer p) {
        ItemStack book = new ItemStack(ModItems.CURSE_BOOK);
        if (!p.getInventory().add(book)) p.drop(book, false);
    }

    // ------------------------------------------------------------------ події гравців

    public static void onJoin(ServerPlayer player) {
        lastHealth.remove(player.getUUID());
        lastFood.remove(player.getUUID());
        lastSat.remove(player.getUUID());
        Net.sendState(player, CurseState.get(player.server));
    }

    public static void onRespawn(ServerPlayer player) {
        CurseState st = CurseState.get(player.server);
        if (!st.active) return;
        if (st.sharedHealth <= 0f) {
            resetShared(st);
            st.setDirty();
        }
        lastHealth.remove(player.getUUID());
        lastFood.remove(player.getUUID());
        lastSat.remove(player.getUUID());
        Net.sendState(player, st);
    }

    private static boolean participates(ServerPlayer p, CurseState st) {
        return st.roleOf(p.getUUID()) != Role.NONE && !p.isSpectator() && !p.isCreative();
    }

    // ------------------------------------------------------------------ спільне здоров'я та голод

    /** Викликається в кінці кожного тіку сервера. */
    public static void tick(MinecraftServer server) {
        CurseState st = CurseState.get(server);
        if (!st.active) return;
        List<ServerPlayer> part = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (participates(p, st) && p.isAlive() && p.getHealth() > 0) part.add(p);

        if (part.isEmpty()) return;

        float hp = st.sharedHealth;
        int food = st.sharedFood;
        float sat = st.sharedSaturation;
        for (ServerPlayer p : part) {
            Role r = st.roleOf(p.getUUID());
            Float lh = lastHealth.get(p.getUUID());
            if (lh != null) {
                float d = p.getHealth() - lh;
                if (d < 0) hp += d;
                else if (d > 0 && r == Role.DEAF) hp += d;
            }
            if (r == Role.DEAF) {
                Integer lf = lastFood.get(p.getUUID());
                Float ls = lastSat.get(p.getUUID());
                if (lf != null && p.getFoodData().getFoodLevel() > lf) food += p.getFoodData().getFoodLevel() - lf;
                if (ls != null && p.getFoodData().getSaturationLevel() > ls) sat += p.getFoodData().getSaturationLevel() - ls;
            }
        }
        hp = Math.min(hp, 20f);
        food = Math.max(0, Math.min(food, 20));
        sat = Math.max(0f, Math.min(sat, food));
        st.sharedHealth = hp;
        st.sharedFood = food;
        st.sharedSaturation = sat;
        if (server.getTickCount() % 100 == 0) st.setDirty();

        if (hp <= 0f) {
            st.sharedHealth = 0f;
            st.setDirty();
            server.getPlayerList().broadcastSystemMessage(
                    Component.literal("Спільне життя вичерпано. Прокляття забирає всіх...").withStyle(ChatFormatting.DARK_RED), false);
            for (ServerPlayer p : part) p.kill();
            return;
        }

        for (ServerPlayer p : part) {
            float target = Math.min(hp, p.getMaxHealth());
            if (p.getHealth() != target) p.setHealth(target);
            lastHealth.put(p.getUUID(), p.getHealth());
            FoodData fd = p.getFoodData();
            fd.setFoodLevel(food);
            fd.setSaturation(sat);
            lastFood.put(p.getUUID(), food);
            lastSat.put(p.getUUID(), sat);
        }
    }

    /**
     * Замінює ванільний FoodData.tick для учасників прокляття.
     * @return true якщо ванільну логіку треба скасувати
     */
    public static boolean foodTick(Player player, FoodData data) {
        if (!(player instanceof ServerPlayer sp)) return false;
        CurseState st = CurseState.get(sp.server);
        if (!st.active || !participates(sp, st)) return false;

        FoodDataAccessor acc = (FoodDataAccessor) data;
        Difficulty diff = sp.level().getDifficulty();
        float ex = acc.dc$getExhaustion();
        if (ex > 4f) {
            acc.dc$setExhaustion(ex - 4f);
            if (diff != Difficulty.PEACEFUL) {
                if (st.sharedSaturation > 0f) st.sharedSaturation = Math.max(st.sharedSaturation - 1f, 0f);
                else st.sharedFood = Math.max(st.sharedFood - 1, 0);
            }
        }

        if (st.roleOf(sp.getUUID()) == Role.DEAF) {
            boolean regen = sp.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
            st.regenTimer++;
            if (regen && st.sharedSaturation > 0f && sp.isHurt() && st.sharedFood >= 20) {
                if (st.regenTimer >= 10) {
                    float f = Math.min(st.sharedSaturation, 6f);
                    sp.heal(f / 6f);
                    acc.dc$setExhaustion(acc.dc$getExhaustion() + f);
                    st.regenTimer = 0;
                }
            } else if (regen && st.sharedFood >= 18 && sp.isHurt()) {
                if (st.regenTimer >= 80) {
                    sp.heal(1f);
                    acc.dc$setExhaustion(acc.dc$getExhaustion() + 6f);
                    st.regenTimer = 0;
                }
            } else if (st.sharedFood <= 0) {
                if (st.regenTimer >= 80) {
                    if (sp.getHealth() > 10f || diff == Difficulty.HARD || sp.getHealth() > 1f && diff == Difficulty.NORMAL)
                        sp.hurt(sp.damageSources().starve(), 1f);
                    st.regenTimer = 0;
                }
            } else {
                st.regenTimer = 0;
            }
        }
        return true;
    }

    /** Чи може гравець їсти (у проклятті — тільки Глухий). */
    public static boolean canEat(Player player) {
        if (player.isCreative() || player.isSpectator()) return true;
        if (!(player instanceof ServerPlayer sp)) {
            if (!player.level().isClientSide) return true;
            return !LocalRole.active || LocalRole.role == Role.NONE || LocalRole.role == Role.DEAF;
        }
        CurseState st = CurseState.get(sp.server);
        if (!st.active || !participates(sp, st)) return true;
        if (st.roleOf(sp.getUUID()) == Role.DEAF) return true;
        sp.displayClientMessage(Component.literal("Лише Глухий може поповнювати спільний голод").withStyle(ChatFormatting.RED), true);
        return false;
    }
}
