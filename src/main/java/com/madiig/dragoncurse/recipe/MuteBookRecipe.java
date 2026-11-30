package com.madiig.dragoncurse.recipe;

import com.madiig.dragoncurse.item.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Звичайна книга в сітці 2x2 інвентаря → Книга Пам'яті. У верстаті не працює. */
public class MuteBookRecipe extends CustomRecipe {
    public MuteBookRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        if (c.getWidth() != 2 || c.getHeight() != 2) return false;
        int books = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) continue;
            if (s.is(Items.BOOK) && !s.hasTag()) books++;
            else return false;
        }
        return books == 1;
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        return new ItemStack(ModItems.CURSE_BOOK);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w == 2 && h == 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MUTE_BOOK;
    }
}
