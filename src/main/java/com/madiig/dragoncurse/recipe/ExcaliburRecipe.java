package com.madiig.dragoncurse.recipe;

import com.madiig.dragoncurse.curse.CurseState;
import com.madiig.dragoncurse.curse.LocalRole;
import com.madiig.dragoncurse.item.ModItems;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Крафт Екскалібура (завжди однаковий, працює лише після прочитання сувою):
 * [Небесна кара V] [Золотий блок] [Гострота V]
 * [Алмаз]          [Золотий меч]  [Золотий блок]
 * [Стрижень іфрита][Алмаз]        [Погибель членистоногих V]
 */
public class ExcaliburRecipe extends CustomRecipe {
    public ExcaliburRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public static final List<Predicate<ItemStack>> PATTERN = List.<Predicate<ItemStack>>of(
            s -> book(s, Enchantments.SMITE), s -> s.is(Items.GOLD_BLOCK), s -> book(s, Enchantments.SHARPNESS),
            s -> s.is(Items.DIAMOND), s -> s.is(Items.GOLDEN_SWORD), s -> s.is(Items.GOLD_BLOCK),
            s -> s.is(Items.BLAZE_ROD), s -> s.is(Items.DIAMOND), s -> book(s, Enchantments.BANE_OF_ARTHROPODS)
    );

    /** Предмети для показу в Книзі Пам'яті. */
    public static ItemStack[] displayStacks() {
        return new ItemStack[]{
                ebook(Enchantments.SMITE), new ItemStack(Items.GOLD_BLOCK), ebook(Enchantments.SHARPNESS),
                new ItemStack(Items.DIAMOND), new ItemStack(Items.GOLDEN_SWORD), new ItemStack(Items.GOLD_BLOCK),
                new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.DIAMOND), ebook(Enchantments.BANE_OF_ARTHROPODS)
        };
    }

    public static ItemStack ebook(Enchantment e) {
        return EnchantedBookItem.createForEnchantment(new EnchantmentInstance(e, 5));
    }

    private static boolean book(ItemStack s, Enchantment e) {
        if (!s.is(Items.ENCHANTED_BOOK)) return false;
        Map<Enchantment, Integer> m = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(s));
        Integer lvl = m.get(e);
        return lvl != null && lvl >= 5;
    }

    @Override
    public boolean matches(CraftingContainer c, Level level) {
        if (c.getWidth() != 3 || c.getHeight() != 3) return false;
        boolean unlocked = level instanceof ServerLevel sl ? CurseState.get(sl.getServer()).excaliburUnlocked : LocalRole.excaliburUnlocked;
        if (!unlocked) return false;
        for (int i = 0; i < 9; i++) {
            if (!PATTERN.get(i).test(c.getItem(i))) return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer c, RegistryAccess access) {
        return new ItemStack(ModItems.EXCALIBUR);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= 3 && h >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.EXCALIBUR;
    }
}
