package com.madiig.dragoncurse.client;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.client.render.BlindEffect;
import com.madiig.dragoncurse.client.render.MarkerRenderer;
import com.madiig.dragoncurse.client.render.MegaIfritRenderer;
import com.madiig.dragoncurse.client.screen.CurseBookScreen;
import com.madiig.dragoncurse.client.screen.MarkerWheelScreen;
import com.madiig.dragoncurse.curse.LocalRole;
import com.madiig.dragoncurse.entity.ModEntities;
import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.net.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.RecipeBookType;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

public class DragonCurseClient implements ClientModInitializer {
    public static KeyMapping WHEEL_KEY;

    @Override
    public void onInitializeClient() {
        WHEEL_KEY = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.dragoncurse.marker_wheel",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.dragoncurse"));

        ClientSmokeTest.init();

        DragonCurse.openBookHook = () -> Minecraft.getInstance().setScreen(new CurseBookScreen());

        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return DragonCurse.id("blind_shaders");
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                BlindEffect.reset();
            }
        });

        EntityRendererRegistry.register(ModEntities.MEGA_IFRIT, MegaIfritRenderer::new);

        // сувій невидимий для Сліпого
        FabricModelPredicateProviderRegistry.register(ModItems.EXCALIBUR_SCROLL, DragonCurse.id("hidden"),
                (stack, level, entity, seed) -> LocalRole.effective() == Role.BLIND ? 1f : 0f);

        ClientPlayNetworking.registerGlobalReceiver(Net.STATE, (client, handler, buf, sender) -> {
            buf.retain();
            client.execute(() -> {
                try {
                    Role before = LocalRole.effective();
                    ClientState.readState(buf);
                    if (before != LocalRole.effective()) BlindEffect.reset();
                } finally {
                    buf.release();
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.MARKER, (client, handler, buf, sender) -> {
            int id = buf.readVarInt(), kind = buf.readVarInt(), digit = buf.readVarInt(), tt = buf.readVarInt();
            double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
            int eid = buf.readVarInt();
            client.execute(() -> {
                if (client.level == null) return;
                ClientState.addMarker(new ClientState.Marker(id, kind, digit, tt, x, y, z, eid, client.level.getGameTime()));
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            ClientState.reset();
            BlindEffect.reset();
        }));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            // вийшли зі світу — знімаємо всі ефекти ролі
            if (mc.level == null && (LocalRole.active || LocalRole.role != Role.NONE)) {
                ClientState.reset();
                BlindEffect.reset();
            }
            while (WHEEL_KEY.consumeClick()) {
                if (mc.screen != null || mc.player == null) continue;
                if (LocalRole.effective() == Role.MUTE || (!LocalRole.active && mc.player.isCreative())) {
                    MarkerWheelScreen.open();
                } else {
                    mc.player.displayClientMessage(Component.literal("Мітки може ставити лише Німий").withStyle(ChatFormatting.GRAY), true);
                }
            }
        });

        // Сліпий: шейдер світу, потім мітки поверх
        WorldRenderEvents.LAST.register(ctx -> BlindEffect.renderWorld(ctx.tickDelta()));
        WorldRenderEvents.LAST.register(MarkerRenderer::render);

        // підпис ролей
        HudRenderCallback.EVENT.register((g, tickDelta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!LocalRole.active || mc.options.hideGui || mc.player == null) return;
            Role r = LocalRole.role;
            g.drawString(mc.font, Component.literal("Роль: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(r.uaName).withStyle(r.color, ChatFormatting.BOLD)), 4, 4, 0xFFFFFF, true);
            int y = 16;
            if (r == Role.MUTE) {
                g.drawString(mc.font, Component.literal("[" + WHEEL_KEY.getTranslatedKeyMessage().getString() + "] мітки")
                        .withStyle(ChatFormatting.AQUA), 4, y, 0xFFFFFF, true);
                y += 12;
            }
            if (mc.getConnection() != null) {
                for (var info : mc.getConnection().getOnlinePlayers()) {
                    UUID id = info.getProfile().getId();
                    if (id.equals(mc.player.getUUID())) continue;
                    Role pr = ClientState.roles.getOrDefault(id, Role.NONE);
                    if (pr == Role.NONE) continue;
                    g.drawString(mc.font, Component.literal(info.getProfile().getName() + " — ").withStyle(ChatFormatting.DARK_GRAY)
                            .append(Component.literal(pr.uaName).withStyle(pr.color)), 4, y, 0xFFFFFF, true);
                    y += 10;
                }
            }
        });

        // ванільна книга рецептів прихована під час прокляття
        ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
            if (LocalRole.active && client.player != null
                    && (screen instanceof InventoryScreen || screen instanceof CraftingScreen)) {
                client.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (LocalRole.active && (screen instanceof InventoryScreen || screen instanceof CraftingScreen)) {
                Screens.getButtons(screen).removeIf(b -> b instanceof ImageButton);
            }
        });
    }
}
