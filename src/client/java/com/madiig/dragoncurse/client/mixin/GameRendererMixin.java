package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.client.render.BlindEffect;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** Сліпий не бачить власних рук. */
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void dc$noHands(PoseStack poseStack, Camera camera, float partialTick, CallbackInfo ci) {
        if (BlindEffect.active()) ci.cancel();
    }

    /** Після інтерфейсу — все чорно-біле для Сліпого. */
    @Inject(method = "render", at = @At("TAIL"))
    private void dc$grayHud(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        BlindEffect.renderHud(partialTick);
    }

    @Inject(method = "resize", at = @At("TAIL"))
    private void dc$resize(int w, int h, CallbackInfo ci) {
        BlindEffect.reset();
    }

    @Inject(method = "onResourceManagerReload", at = @At("TAIL"))
    private void dc$reload(ResourceManager rm, CallbackInfo ci) {
        BlindEffect.reset();
    }
}
