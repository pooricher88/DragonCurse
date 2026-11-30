package com.madiig.dragoncurse.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ExcaliburItem extends SwordItem {
    public static final Tier TIER = new Tier() {
        @Override public int getUses() { return 4000; }
        @Override public float getSpeed() { return 10f; }
        @Override public float getAttackDamageBonus() { return 6f; }
        @Override public int getLevel() { return 4; }
        @Override public int getEnchantmentValue() { return 25; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.GOLD_BLOCK); }
    };

    public ExcaliburItem(Properties props) {
        super(TIER, 4, -2.2f, props);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Знімає усі прокляття").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        tooltip.add(Component.literal("Єдина зброя, що ранить безсмертного Дракона").withStyle(ChatFormatting.DARK_PURPLE));
    }
}
