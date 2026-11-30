package com.madiig.dragoncurse.client;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.client.render.BlindEffect;
import com.madiig.dragoncurse.test.SmokeTest;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;

/** CI-перевірка клієнта: шейдери Сліпого компілюються, міксини застосовуються. */
public final class ClientSmokeTest {
    private static int ticks = 0;

    private ClientSmokeTest() {}

    public static void init() {
        if (!SmokeTest.enabled()) return;
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (++ticks != 200) return;
            boolean ok = true;
            for (String id : new String[]{"shaders/post/blind_world.json", "shaders/post/blind_gray.json"}) {
                try {
                    PostChain c = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), DragonCurse.id(id));
                    c.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
                    c.process(0f);
                    mc.getMainRenderTarget().bindWrite(true);
                    c.close();
                    DragonCurse.LOGGER.info("DC_SMOKE shader ok " + id);
                } catch (Throwable t) {
                    ok = false;
                    DragonCurse.LOGGER.error("DC_SMOKE_FAIL shader " + id, t);
                }
            }
            for (String cls : new String[]{
                    "net.minecraft.client.gui.screens.inventory.AbstractContainerScreen",
                    "net.minecraft.client.gui.components.toasts.RecipeToast",
                    "net.minecraft.client.sounds.SoundEngine",
                    "net.minecraft.client.gui.Gui",
                    "net.minecraft.world.entity.boss.enderdragon.EnderDragon",
                    "net.minecraft.world.food.FoodData",
                    "net.minecraft.server.network.ServerGamePacketListenerImpl",
                    "net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure"}) {
                try {
                    Class.forName(cls);
                } catch (Throwable t) {
                    ok = false;
                    DragonCurse.LOGGER.error("DC_SMOKE_FAIL class " + cls, t);
                }
            }
            try {
                mc.setScreen(new com.madiig.dragoncurse.client.screen.CurseBookScreen());
                mc.setScreen(null);
            } catch (Throwable t) {
                ok = false;
                DragonCurse.LOGGER.error("DC_SMOKE_FAIL book screen", t);
            }
            BlindEffect.reset();
            DragonCurse.LOGGER.info(ok ? "DC_SMOKE_CLIENT_OK" : "DC_SMOKE_CLIENT_FAIL");
            mc.stop();
        });
    }
}
