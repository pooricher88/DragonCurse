package com.madiig.dragoncurse.item;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.LocalRole;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CurseBookItem extends Item {
    public CurseBookItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            Role r = LocalRole.effective();
            if (!LocalRole.active || r == Role.MUTE) {
                if (DragonCurse.openBookHook != null) DragonCurse.openBookHook.run();
            } else {
                player.displayClientMessage(Component.literal("Літери розпливаються... лише Німий пам'ятає, що тут написано")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Пам'ять про всі крафти світу").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.literal("Читати може лише Німий").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Викинеш — зникне. Нова: звичайна книга в сітку інвентаря").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
