package com.madiig.dragoncurse.client.mixin;

import com.madiig.dragoncurse.curse.LocalRole;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Під час прокляття тости «Нові рецепти» не підказують крафти. */
@Mixin(RecipeToast.class)
public abstract class RecipeToastMixin {
    @Inject(method = "addOrUpdate", at = @At("HEAD"), cancellable = true)
    private static void dc$noToast(ToastComponent toasts, Recipe<?> recipe, CallbackInfo ci) {
        if (LocalRole.active) ci.cancel();
    }
}
