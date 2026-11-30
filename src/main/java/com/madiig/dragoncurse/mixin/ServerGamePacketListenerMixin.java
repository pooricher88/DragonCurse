package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.curse.CurseManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Таблички, книги і перейменування теж передають текст — блокуємо. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerMixin {
    @Shadow
    public ServerPlayer player;

    private boolean dc$blocked() {
        if (player == null || player.isCreative()) return false;
        if (!CurseManager.isActive(player.server)) return false;
        player.displayClientMessage(Component.literal("Прокляття: писати ви не можете").withStyle(ChatFormatting.DARK_RED), true);
        return true;
    }

    @Inject(method = "handleSignUpdate", at = @At("HEAD"), cancellable = true)
    private void dc$sign(ServerboundSignUpdatePacket packet, CallbackInfo ci) {
        if (dc$blocked()) ci.cancel();
    }

    @Inject(method = "handleEditBook", at = @At("HEAD"), cancellable = true)
    private void dc$book(ServerboundEditBookPacket packet, CallbackInfo ci) {
        if (dc$blocked()) ci.cancel();
    }

    @Inject(method = "handleRenameItem", at = @At("HEAD"), cancellable = true)
    private void dc$rename(ServerboundRenameItemPacket packet, CallbackInfo ci) {
        if (dc$blocked()) ci.cancel();
    }
}
