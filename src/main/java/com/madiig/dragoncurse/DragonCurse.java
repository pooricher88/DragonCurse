package com.madiig.dragoncurse;

import com.madiig.dragoncurse.curse.CurseCommands;
import com.madiig.dragoncurse.curse.CurseManager;
import com.madiig.dragoncurse.curse.CurseState;
import com.madiig.dragoncurse.entity.ModEntities;
import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.net.Net;
import com.madiig.dragoncurse.recipe.ModRecipes;
import com.madiig.dragoncurse.recipe.RecipeRandomizer;
import com.madiig.dragoncurse.world.ModStructures;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.block.CraftingTableBlock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DragonCurse implements ModInitializer {
    public static final String MOD_ID = "dragoncurse";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Клієнт підставляє сюди відкриття Книги Пам'яті. */
    public static Runnable openBookHook = null;

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModItems.init();
        ModEntities.init();
        ModRecipes.init();
        ModStructures.init();
        Net.init();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> CurseCommands.register(dispatcher));

        ServerLifecycleEvents.SERVER_STARTED.register(RecipeRandomizer::apply);
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, rm, success) -> RecipeRandomizer.apply(server));
        ServerTickEvents.END_SERVER_TICK.register(CurseManager::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CurseManager.onJoin(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> CurseManager.onRespawn(newP));

        // текстовий чат заблоковано
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            if (!CurseManager.isActive(sender.server)) return true;
            sender.displayClientMessage(Component.literal("Прокляття: текстовий чат заблоковано. Говоріть голосом (окрім Німого)")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return false;
        });

        // верстатом користується лише Сліпий
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide || player.isCreative() || player.isSpectator()) return InteractionResult.PASS;
            if (!(level.getBlockState(hit.getBlockPos()).getBlock() instanceof CraftingTableBlock)) return InteractionResult.PASS;
            if (player.isSecondaryUseActive() && !player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
            CurseState st = CurseState.get(sp.server);
            if (!st.active) return InteractionResult.PASS;
            Role r = st.roleOf(sp.getUUID());
            if (r == Role.BLIND || r == Role.NONE) return InteractionResult.PASS;
            sp.displayClientMessage(Component.literal("Ти не пам'ятаєш, як працювати з верстатом. Лише Сліпий може крафтити тут")
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        });

        // смерть Дракона знімає прокляття
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof EnderDragon && entity.getServer() != null && CurseManager.isActive(entity.getServer())) {
                CurseManager.stop(entity.getServer(), true);
            }
        });

        if (com.madiig.dragoncurse.test.SmokeTest.enabled()) {
            ServerLifecycleEvents.SERVER_STARTED.register(srv -> { if (srv.isDedicatedServer()) com.madiig.dragoncurse.test.SmokeTest.runServer(srv); });
            ServerTickEvents.END_SERVER_TICK.register(server -> {
                if (server.isDedicatedServer() && server.getTickCount() == 300) com.madiig.dragoncurse.test.SmokeTest.countIfrits(server);
            });
        }

        LOGGER.info("Прокляття Дракона завантажено");
    }
}
