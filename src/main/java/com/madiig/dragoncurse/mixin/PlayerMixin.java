package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.curse.CurseManager;
import com.madiig.dragoncurse.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void dc$onlyDeafEats(boolean canAlwaysEat, CallbackInfoReturnable<Boolean> cir) {
        if (!CurseManager.canEat((Player) (Object) this)) cir.setReturnValue(false);
    }

    /** Книга Пам'яті зникає, якщо її викинути. */
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At("HEAD"), cancellable = true)
    private void dc$bookVanishes(ItemStack stack, boolean dropAround, boolean includeThrower, CallbackInfoReturnable<ItemEntity> cir) {
        if (!stack.is(ModItems.CURSE_BOOK)) return;
        Player self = (Player) (Object) this;
        if (self.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, self.getX(), self.getEyeY() - 0.3, self.getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            sl.playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1f, 1f);
            self.displayClientMessage(Component.literal("Книга розсипалась на попіл... Поклади звичайну книгу в сітку крафта інвентаря, щоб відновити")
                    .withStyle(ChatFormatting.DARK_AQUA), false);
        }
        cir.setReturnValue(null);
    }
}
