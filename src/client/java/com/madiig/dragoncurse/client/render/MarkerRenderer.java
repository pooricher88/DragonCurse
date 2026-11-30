package com.madiig.dragoncurse.client.render;

import com.madiig.dragoncurse.client.ClientState;
import com.madiig.dragoncurse.client.MarkerKinds;
import com.madiig.dragoncurse.net.Net;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Iterator;

/** Малює мітки Німого у світі (видно крізь стіни, у тому числі Сліпому). */
public final class MarkerRenderer {
    private MarkerRenderer() {}

    public static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || ClientState.markers.isEmpty()) return;
        long now = mc.level.getGameTime();
        float pt = ctx.tickDelta();
        Camera cam = ctx.camera();
        Vec3 camPos = cam.getPosition();
        PoseStack ps = ctx.matrixStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        Font font = mc.font;

        Iterator<ClientState.Marker> it = ClientState.markers.iterator();
        while (it.hasNext()) {
            ClientState.Marker m = it.next();
            long age = now - m.createdAt;
            if (age > MarkerKinds.LIFETIME_TICKS || age < -20) {
                it.remove();
                continue;
            }
            double x = m.x, y = m.y, z = m.z;
            AABB box = null;
            if (m.targetType == Net.TARGET_ENTITY) {
                Entity e = mc.level.getEntity(m.entityId);
                if (e != null) {
                    Vec3 p = e.getPosition(pt);
                    x = p.x;
                    y = p.y + e.getBbHeight() + 0.6;
                    z = p.z;
                    box = e.getBoundingBox().move(p.subtract(e.position())).inflate(0.1);
                }
            } else if (m.targetType == Net.TARGET_BLOCK) {
                box = new AABB(Math.floor(m.x), Math.floor(m.y), Math.floor(m.z),
                        Math.floor(m.x) + 1, Math.floor(m.y) + 1, Math.floor(m.z) + 1).inflate(0.02);
                x = Math.floor(m.x) + 0.5;
                y = Math.floor(m.y) + 1.6;
                z = Math.floor(m.z) + 0.5;
            }
            int color = MarkerKinds.color(m.kind);
            float fade = age > MarkerKinds.LIFETIME_TICKS - 40 ? (MarkerKinds.LIFETIME_TICKS - age) / 40f : 1f;
            int alpha = (int) (255 * Math.max(0.15f, fade));

            if (box != null) {
                ps.pushPose();
                ps.translate(-camPos.x, -camPos.y, -camPos.z);
                float r = ((color >> 16) & 255) / 255f, g = ((color >> 8) & 255) / 255f, b = (color & 255) / 255f;
                LevelRenderer.renderLineBox(ps, buf.getBuffer(RenderType.lines()), box, r, g, b, alpha / 255f);
                ps.popPose();
            }

            double dist = camPos.distanceTo(new Vec3(x, y, z));
            float scale = (float) Math.max(1.0, dist / 7.0);
            float bob = (float) Math.sin((now + pt) * 0.15) * 0.08f;
            ps.pushPose();
            ps.translate(x - camPos.x, y - camPos.y + bob, z - camPos.z);
            ps.mulPose(cam.rotation());
            boolean digit = m.kind == Net.MARKER_KINDS;
            float base = digit ? 0.06f : 0.03f;
            ps.scale(-base * scale, -base * scale, base * scale);
            Matrix4f mat = ps.last().pose();
            Component text = Component.literal(MarkerKinds.label(m.kind, m.digit));
            float w = font.width(text);
            int argb = (alpha << 24) | color;
            font.drawInBatch(text, -w / 2f, 0, argb, false, mat, buf, Font.DisplayMode.SEE_THROUGH, 0x60000000, 0xF000F0);
            if (!digit || dist > 6) {
                Component d = Component.literal(String.format("%.0f м", dist));
                font.drawInBatch(d, -font.width(d) / 2f, 10, (alpha << 24) | 0xCCCCCC, false, mat, buf,
                        Font.DisplayMode.SEE_THROUGH, 0x40000000, 0xF000F0);
            }
            ps.popPose();
        }
        buf.endBatch();
    }
}
