package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.LocalRole;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Глухий чує звуки гри дуже тихо. */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
    @Inject(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At("RETURN"), cancellable = true)
    private void dc$deaf(float volume, SoundSource source, CallbackInfoReturnable<Float> cir) {
        if (LocalRole.effective() == Role.DEAF && source != SoundSource.MASTER) {
            cir.setReturnValue(cir.getReturnValue() * 0.1f);
        }
    }
}
