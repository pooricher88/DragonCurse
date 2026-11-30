package com.madiig.dragoncurse.client.render;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.LocalRole;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

/**
 * Зір Сліпого: світ — білі контури на чорному тлі лише на 5 блоків (шейдер по буферу глибини),
 * а інтерфейс — чорний з білою облямівкою, предмети — силуети.
 */
public final class BlindEffect {
    private static final ResourceLocation WORLD_ID = DragonCurse.id("shaders/post/blind_world.json");
    private static final ResourceLocation GRAY_ID = DragonCurse.id("shaders/post/blind_gui.json");
    private static PostChain world;
    private static PostChain gray;
    private static int lastW = -1, lastH = -1;
    private static boolean failed = false;

    private BlindEffect() {}

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && LocalRole.effective() == Role.BLIND;
    }

    private static PostChain load(ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        try {
            PostChain c = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), id);
            c.resize(mc.getWindow().getWidth(), mc.getWindow().getHeight());
            return c;
        } catch (Exception e) {
            DragonCurse.LOGGER.error("Не вдалося завантажити шейдер " + id, e);
            failed = true;
            return null;
        }
    }

    private static void ensure() {
        if (failed) return;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
        if (world == null) world = load(WORLD_ID);
        if (gray == null) gray = load(GRAY_ID);
        if (w != lastW || h != lastH) {
            if (world != null) world.resize(w, h);
            if (gray != null) gray.resize(w, h);
            lastW = w;
            lastH = h;
        }
    }

    public static void renderWorld(float partialTick) {
        if (!active()) return;
        ensure();
        if (world == null) return;
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        world.process(partialTick);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        RenderSystem.enableDepthTest();
    }

    public static void renderHud(float partialTick) {
        if (!active()) return;
        ensure();
        if (gray == null) return;
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        gray.process(partialTick);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    public static void reset() {
        if (world != null) world.close();
        if (gray != null) gray.close();
        world = null;
        gray = null;
        lastW = lastH = -1;
        failed = false;
    }
}
