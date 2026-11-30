package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.client.render.BlindEffect;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Для Сліпого предмети в інтерфейсі малюються суцільним силуетом (далі шейдер робить з нього контур). */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("HEAD"))
    private void dc$silhouetteStart(LivingEntity e, Level l, ItemStack s, int x, int y, int seed, int z, CallbackInfo ci) {
        if (BlindEffect.active()) RenderSystem.setShaderColor(0f, 0f, 0f, 1f);
    }

    @Inject(method = "renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;IIII)V",
            at = @At("RETURN"))
    private void dc$silhouetteEnd(LivingEntity e, Level l, ItemStack s, int x, int y, int seed, int z, CallbackInfo ci) {
        if (BlindEffect.active()) RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}
