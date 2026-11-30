package com.madiig.dragoncurse.mixin;

import com.madiig.dragoncurse.curse.CurseManager;
import com.mojang.brigadier.ParseResults;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** Блокує текстові команди (/msg, /say, /me ...) під час прокляття. */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Unique
    private static final Set<String> DC$BLOCKED = Set.of("msg", "tell", "w", "me", "say", "teammsg", "tm", "tellraw", "title");

    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void dc$blockTextCommands(ParseResults<CommandSourceStack> parse, String command, CallbackInfoReturnable<Integer> cir) {
        CommandSourceStack src = parse.getContext().getSource();
        if (src.getPlayer() == null) return;
        if (!CurseManager.isActive(src.getServer())) return;
        String c = command.startsWith("/") ? command.substring(1) : command;
        int sp = c.indexOf(' ');
        String root = (sp < 0 ? c : c.substring(0, sp)).toLowerCase();
        if (root.startsWith("minecraft:")) root = root.substring("minecraft:".length());
        if (DC$BLOCKED.contains(root)) {
            src.sendFailure(Component.literal("Прокляття: текстовий зв'язок заблоковано").withStyle(ChatFormatting.DARK_RED));
            cir.setReturnValue(0);
        }
    }
}
