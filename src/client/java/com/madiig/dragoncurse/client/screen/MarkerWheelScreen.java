package com.madiig.dragoncurse.client.screen;

import com.madiig.dragoncurse.client.DragonCurseClient;
import com.madiig.dragoncurse.client.MarkerKinds;
import com.madiig.dragoncurse.net.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/** Колесо міток Німого: внутрішнє кільце — типи міток, зовнішнє — цифри 1–9. */
public class MarkerWheelScreen extends Screen {
    private static final int KINDS = MarkerKinds.LABELS.length;
    private static final int INNER = 62;
    private static final int OUTER = 118;

    private final int targetType;
    private final double tx, ty, tz;
    private final int entityId;
    private final Component targetName;
    private int selKind = -1;
    private int selDigit = -1;

    private MarkerWheelScreen(int targetType, double x, double y, double z, int entityId, Component name) {
        super(Component.literal("Мітки"));
        this.targetType = targetType;
        this.tx = x;
        this.ty = y;
        this.tz = z;
        this.entityId = entityId;
        this.targetName = name;
    }

    /** Визначає, на що дивиться Німий (до 64 блоків), і відкриває колесо. */
    public static void open() {
        Minecraft mc = Minecraft.getInstance();
        Entity cam = mc.getCameraEntity();
        if (cam == null || mc.level == null) return;
        float pt = mc.getFrameTime();
        double range = 64.0;
        HitResult block = cam.pick(range, pt, false);
        Vec3 eye = cam.getEyePosition(pt);
        Vec3 look = cam.getViewVector(1f);
        Vec3 end = eye.add(look.scale(range));
        double maxSq = block.getType() != HitResult.Type.MISS ? block.getLocation().distanceToSqr(eye) : range * range;
        AABB box = cam.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult ehr = ProjectileUtil.getEntityHitResult(cam, eye, end, box,
                e -> !e.isSpectator() && e.isPickable() && e != cam, maxSq);
        MarkerWheelScreen s;
        if (ehr != null) {
            Entity e = ehr.getEntity();
            s = new MarkerWheelScreen(Net.TARGET_ENTITY, e.getX(), e.getY(), e.getZ(), e.getId(), e.getName());
        } else if (block instanceof BlockHitResult bhr && block.getType() == HitResult.Type.BLOCK) {
            var pos = bhr.getBlockPos();
            s = new MarkerWheelScreen(Net.TARGET_BLOCK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, -1,
                    mc.level.getBlockState(pos).getBlock().getName());
        } else {
            s = new MarkerWheelScreen(Net.TARGET_POS, cam.getX(), cam.getY() + 2.6, cam.getZ(), -1, Component.literal("над собою"));
        }
        mc.setScreen(s);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void updateSelection(int mx, int my) {
        int cx = width / 2, cy = height / 2;
        double dx = mx - cx, dy = my - cy;
        double r = Math.sqrt(dx * dx + dy * dy);
        double a = (Math.atan2(dy, dx) + Math.PI / 2 + Math.PI * 2) % (Math.PI * 2);
        selKind = -1;
        selDigit = -1;
        if (r < 24) return;
        if (r < (INNER + OUTER) / 2.0) selKind = (int) (a / (Math.PI * 2 / KINDS)) % KINDS;
        else selDigit = (int) (a / (Math.PI * 2 / 9)) % 9 + 1;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        updateSelection(mx, my);
        int cx = width / 2, cy = height / 2;
        g.fill(cx - 4, cy - 1, cx + 5, cy + 1, 0xAAFFFFFF);
        g.fill(cx, cy - 4, cx + 1, cy + 5, 0xAAFFFFFF);

        for (int i = 0; i < KINDS; i++) {
            double a = (i + 0.5) * (Math.PI * 2 / KINDS) - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * INNER), y = cy + (int) (Math.sin(a) * INNER);
            drawLabel(g, x, y, MarkerKinds.LABELS[i], MarkerKinds.COLORS[i], i == selKind, false);
        }
        for (int d = 1; d <= 9; d++) {
            double a = (d - 0.5) * (Math.PI * 2 / 9) - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * OUTER), y = cy + (int) (Math.sin(a) * OUTER);
            drawLabel(g, x, y, String.valueOf(d), MarkerKinds.DIGIT_COLOR, d == selDigit, true);
        }
        g.drawCenteredString(font, Component.literal("Ціль: ").append(targetName), cx, cy + OUTER + 22, 0xFFFFFF);
        g.drawCenteredString(font, Component.literal("Відпусти клавішу або клацни, щоб поставити • Esc — скасувати"),
                cx, cy + OUTER + 34, 0x999999);
        super.render(g, mx, my, pt);
    }

    private void drawLabel(GuiGraphics g, int x, int y, String text, int color, boolean selected, boolean big) {
        int w = font.width(text);
        int padX = big ? 8 : 5, padY = big ? 7 : 4;
        int bg = selected ? 0xE0000000 | (color & 0xFFFFFF) : 0xB0101018;
        g.fill(x - w / 2 - padX, y - 4 - padY, x + w / 2 + padX + 1, y + 4 + padY, bg);
        g.renderOutline(x - w / 2 - padX, y - 4 - padY, w + padX * 2 + 1, 8 + padY * 2, 0xFF000000 | color);
        g.drawCenteredString(font, text, x, y - 4, selected ? 0x000000 : color);
    }

    private void confirm() {
        if (selKind >= 0) send(selKind, 0);
        else if (selDigit > 0) send(Net.MARKER_KINDS, selDigit);
        onClose();
    }

    private void send(int kind, int digit) {
        FriendlyByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(kind);
        buf.writeVarInt(digit);
        buf.writeVarInt(targetType);
        buf.writeDouble(tx);
        buf.writeDouble(ty);
        buf.writeDouble(tz);
        buf.writeVarInt(entityId);
        ClientPlayNetworking.send(Net.PLACE_MARKER, buf);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        updateSelection((int) mx, (int) my);
        confirm();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) {
            send(Net.MARKER_KINDS, key - GLFW.GLFW_KEY_0);
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (DragonCurseClient.WHEEL_KEY.matches(key, scan)) {
            confirm();
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }
}
