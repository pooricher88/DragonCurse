package com.madiig.dragoncurse.recipe;

import com.madiig.dragoncurse.DragonCurse;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public final class ModRecipes {
    public static final RecipeSerializer<MuteBookRecipe> MUTE_BOOK = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            DragonCurse.id("mute_book"), new SimpleCraftingRecipeSerializer<>(MuteBookRecipe::new));
    public static final RecipeSerializer<ExcaliburRecipe> EXCALIBUR = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
            DragonCurse.id("excalibur"), new SimpleCraftingRecipeSerializer<>(ExcaliburRecipe::new));

    private ModRecipes() {}

    public static void init() {}
}
