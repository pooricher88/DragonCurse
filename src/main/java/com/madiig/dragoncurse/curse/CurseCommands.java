package com.madiig.dragoncurse.curse;

import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.item.ModItems;
import com.madiig.dragoncurse.recipe.RecipeRandomizer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

public final class CurseCommands {
    private CurseCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("curse")
                .then(Commands.literal("start").requires(CurseCommands::canStart).executes(c -> {
                    int n = CurseManager.start(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> Component.literal("Прокляття накладено на " + n + " гравців"), true);
                    return n;
                }))
                .then(Commands.literal("stop").requires(CurseCommands::isHost).executes(c -> {
                    CurseManager.stop(c.getSource().getServer(), false);
                    c.getSource().sendSuccess(() -> Component.literal("Прокляття вимкнено"), true);
                    return 1;
                }))
                .then(Commands.literal("role").requires(CurseCommands::isHost)
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("role", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                Arrays.stream(Role.values()).map(r -> r.id), b))
                                        .executes(c -> {
                                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                                            Role r = Role.byId(StringArgumentType.getString(c, "role"));
                                            CurseManager.setRole(c.getSource().getServer(), p, r);
                                            c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + " тепер " + r.uaName), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("info").executes(c -> {
                    CurseState st = CurseState.get(c.getSource().getServer());
                    StringBuilder sb = new StringBuilder();
                    sb.append("Активне: ").append(st.active ? "так" : "ні")
                            .append(" | Екскалібур відкрито: ").append(st.excaliburUnlocked ? "так" : "ні")
                            .append(String.format(" | ХП: %.1f  Їжа: %d  Насичення: %.1f", st.sharedHealth, st.sharedFood, st.sharedSaturation));
                    for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers())
                        sb.append("\n - ").append(p.getGameProfile().getName()).append(": ").append(st.roleOf(p.getUUID()).uaName);
                    sb.append("\nЗамін у крафтах: ").append(RecipeRandomizer.lastSummary);
                    c.getSource().sendSuccess(() -> Component.literal(sb.toString()).withStyle(ChatFormatting.YELLOW), false);
                    return 1;
                }))
                .then(Commands.literal("give").requires(CurseCommands::isHost)
                        .then(Commands.literal("book").executes(c -> give(c.getSource(), new ItemStack(ModItems.CURSE_BOOK))))
                        .then(Commands.literal("scroll").executes(c -> give(c.getSource(), new ItemStack(ModItems.EXCALIBUR_SCROLL))))
                        .then(Commands.literal("excalibur").executes(c -> give(c.getSource(), new ItemStack(ModItems.EXCALIBUR)))))
                .then(Commands.literal("unlock").requires(CurseCommands::isHost).executes(c -> {
                    ScrollLogic.unlock(c.getSource().getServer(), null);
                    return 1;
                })));
    }

    /** Оператор або власник світу (хост LAN / одиночної гри) — навіть без читів. */
    public static boolean isHost(CommandSourceStack s) {
        if (s.hasPermission(2)) return true;
        ServerPlayer p = s.getPlayer();
        return p != null && s.getServer().isSingleplayerOwner(p.getGameProfile());
    }

    /** Почати гру може хост, а якщо прокляття ще не накладене — будь-хто. */
    private static boolean canStart(CommandSourceStack s) {
        return isHost(s) || !CurseState.get(s.getServer()).active;
    }

    private static int give(CommandSourceStack src, ItemStack stack) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!p.getInventory().add(stack)) p.drop(stack, false);
        return 1;
    }
}
