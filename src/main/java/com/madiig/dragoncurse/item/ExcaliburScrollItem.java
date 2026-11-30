package com.madiig.dragoncurse.item;

import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.CurseState;
import com.madiig.dragoncurse.curse.ScrollLogic;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ExcaliburScrollItem extends Item {
    public ExcaliburScrollItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            CurseState st = CurseState.get(sp.server);
            Role r = st.active ? st.roleOf(sp.getUUID()) : Role.NONE;
            if (r == Role.BLIND) {
                sp.displayClientMessage(Component.literal("Ти щось тримаєш... але читати ти все одно не вмієш")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
                return InteractionResultHolder.fail(stack);
            }
            if (st.excaliburUnlocked) {
                sp.displayClientMessage(Component.literal("Креслення вже прочитане — крафт є в Книзі Пам'яті")
                        .withStyle(ChatFormatting.YELLOW), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!sp.getAbilities().instabuild) stack.shrink(1);
            ScrollLogic.unlock(sp.server, sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Стародавнє креслення меча, що вбиває безсмертних").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("ПКМ — прочитати. Крафт з'явиться в Книзі Пам'яті").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
