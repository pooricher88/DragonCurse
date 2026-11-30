package com.madiig.dragoncurse.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(FoodData.class)
public interface FoodDataAccessor {
    @Accessor("exhaustionLevel")
    float dc$getExhaustion();

    @Accessor("exhaustionLevel")
    void dc$setExhaustion(float value);
}
