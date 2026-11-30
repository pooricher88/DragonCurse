package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.client.render.BlindEffect;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void dc$noItemName(GuiGraphics g, CallbackInfo ci) {
        if (BlindEffect.active()) ci.cancel();
    }
}
