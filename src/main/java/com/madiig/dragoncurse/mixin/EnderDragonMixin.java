package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Дракон безсмертний — поранити його можна тільки Екскалібуром. */
@Mixin(EnderDragon.class)
public abstract class EnderDragonMixin {
    @Unique
    private long dc$lastWarn = 0;

    @Inject(method = "reallyHurt", at = @At("HEAD"), cancellable = true)
    private void dc$immortal(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (source.getEntity() instanceof Player p && p.getMainHandItem().is(ModItems.EXCALIBUR)
                && source.getDirectEntity() == p) return;
        EnderDragon self = (EnderDragon) (Object) this;
        if (!self.level().isClientSide) {
            long t = self.level().getGameTime();
            if (t - dc$lastWarn > 60) {
                dc$lastWarn = t;
                self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 2f, 0.5f);
                for (Player pl : self.level().players()) {
                    if (pl.distanceToSqr(self) < 200 * 200)
                        pl.displayClientMessage(Component.literal("Дракон безсмертний. Лише Екскалібур може його поранити.")
                                .withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            }
        }
        cir.setReturnValue(false);
    }
}
