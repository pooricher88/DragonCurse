package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.curse.CurseManager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void dc$sharedTick(Player player, CallbackInfo ci) {
        if (CurseManager.foodTick(player, (FoodData) (Object) this)) ci.cancel();
    }
}
