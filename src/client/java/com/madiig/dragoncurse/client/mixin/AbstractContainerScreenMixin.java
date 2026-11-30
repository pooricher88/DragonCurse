package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.client.render.BlindEffect;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Сліпий не може прочитати назви предметів. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
    private void dc$noTooltip(GuiGraphics g, int x, int y, CallbackInfo ci) {
        if (BlindEffect.active()) ci.cancel();
    }
}
