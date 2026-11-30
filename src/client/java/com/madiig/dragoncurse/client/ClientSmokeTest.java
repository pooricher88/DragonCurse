package com.madiig.dragoncurse.client;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.client.render.BlindEffect;
import com.madiig.dragoncurse.client.screen.CurseBookScreen;
import com.madiig.dragoncurse.curse.LocalRole;
import com.madiig.dragoncurse.net.Net;
import com.madiig.dragoncurse.test.SmokeTest;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** CI-перевірка клієнта: шейдери, міксини, скриншоти ролей у світі. */
public final class ClientSmokeTest {
    private static int ticks = 0;
    private static int worldTicks = 0;
    private static boolean titleDone = false;
    private static boolean ok = true;
    private static boolean exited = false;
    private static int exitTicks = 0;

    private ClientSmokeTest() {}

    public static void init() {
        if (!SmokeTest.enabled()) return;
        ClientTickEvents.END_CLIENT_TICK.register(ClientSmokeTest::tick);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
        DragonCurse.LOGGER.info("DC_SMOKE screenshot " + name);
    }

    private static void cmd(Minecraft mc, String c) {
        MinecraftServer s = mc.getSingleplayerServer();
        if (s != null) s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c));
    }

    private static void tick(Minecraft mc) {
        ticks++;
        if (!titleDone && ticks >= 100) {
            titleDone = true;
            for (String id : new String[]{"shaders/post/blind_world.json", "shaders/post/blind_gui.json"}) {
                try {
                    PostChain c = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), DragonCurse.id(id));
                    c.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
                    c.close();
                    DragonCurse.LOGGER.info("DC_SMOKE shader ok " + id);
                } catch (Throwable t) {
                    ok = false;
                    DragonCurse.LOGGER.error("DC_SMOKE_FAIL shader " + id, t);
                }
            }
            for (String cls : new String[]{
                    "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen",
                    "net.minecraft.client.gui.components.toasts.RecipeToast"}) {
                try {
                    Class.forName(cls);
                } catch (Throwable t) {
                    ok = false;
                    DragonCurse.LOGGER.error("DC_SMOKE_FAIL class " + cls, t);
                }
            }
        }
        if (mc.level == null || mc.player == null) {
            if (exited && ++exitTicks == 80) {
                shot(mc, "8_title_after_exit");
                DragonCurse.LOGGER.info("DC_SMOKE after exit active=" + LocalRole.active + " role=" + LocalRole.role);
                if (LocalRole.active) ok = false;
            }
            if (exited && exitTicks == 90) finish(mc);
            if (ticks > 6000) finish(mc);
            return;
        }
        worldTicks++;
        try {
            switch (worldTicks) {
                case 20 -> {
                    cmd(mc, "time set noon");
                    cmd(mc, "gamerule doDaylightCycle false");
                    cmd(mc, "weather clear");
                }
                case 100 -> shot(mc, "1_normal");
                case 101 -> {
                    LocalRole.active = true;
                    LocalRole.role = Role.BLIND;
                    BlindEffect.reset();
                    Vec3 look = mc.player.getViewVector(1f);
                    Vec3 p = mc.player.position().add(look.x * 3, 0, look.z * 3);
                    ClientState.addMarker(new ClientState.Marker(1, 3, 0, Net.TARGET_POS, p.x, p.y + 1, p.z, -1, mc.level.getGameTime()));
                }
                case 160 -> shot(mc, "2_blind_world");
                case 161 -> mc.player.getInventory().add(new net.minecraft.world.item.ItemStack(Items.DIAMOND_PICKAXE));
                case 162 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
                case 200 -> shot(mc, "3_blind_inventory");
                case 201 -> {
                    mc.setScreen(null);
                    LocalRole.role = Role.MUTE;
                    LocalRole.excaliburUnlocked = true;
                    BlindEffect.reset();
                    mc.setScreen(new CurseBookScreen());
                }
                case 240 -> shot(mc, "4_book");
                case 241 -> {
                    if (mc.screen instanceof CurseBookScreen b) b.selectForTest(Items.STONE_PICKAXE);
                }
                case 270 -> shot(mc, "5_book_stone_pickaxe");
                case 271 -> {
                    if (mc.screen instanceof CurseBookScreen b) b.selectForTest(com.madiig.dragoncurse.item.ModItems.EXCALIBUR);
                }
                case 300 -> shot(mc, "6_book_excalibur");
                case 301 -> mc.setScreen(null);
                case 330 -> shot(mc, "7_mute_hud");
                case 340 -> {
                    LocalRole.active = true;
                    LocalRole.role = Role.BLIND;
                }
                case 370 -> {
                    exited = true;
                    boolean local = mc.isLocalServer();
                    mc.level.disconnect();
                    if (local) mc.clearLevel(new net.minecraft.client.gui.screens.GenericDirtMessageScreen(
                            net.minecraft.network.chat.Component.literal("saving")));
                    else mc.clearLevel();
                    mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());
                }
                default -> {}
            }
        } catch (Throwable t) {
            ok = false;
            DragonCurse.LOGGER.error("DC_SMOKE_FAIL world step " + worldTicks, t);
            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        DragonCurse.LOGGER.info(ok && worldTicks > 0 ? "DC_SMOKE_CLIENT_OK" : "DC_SMOKE_CLIENT_FAIL worldTicks=" + worldTicks);
        mc.stop();
    }
}
