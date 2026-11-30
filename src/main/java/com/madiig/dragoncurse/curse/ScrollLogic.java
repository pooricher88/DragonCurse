package com.madiig.dragoncurse.curse;

import com.madiig.dragoncurse.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

public final class ScrollLogic {
    private ScrollLogic() {}

    public static void unlock(MinecraftServer server, @Nullable ServerPlayer reader) {
        CurseState st = CurseState.get(server);
        st.excaliburUnlocked = true;
        st.setDirty();
        Net.broadcastState(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            CurseManager.title(p, Component.literal("Креслення прочитано").withStyle(ChatFormatting.GOLD),
                    Component.literal("Німий згадав, як кується Екскалібур").withStyle(ChatFormatting.YELLOW));
            p.playNotifySound(SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.MASTER, 1f, 0.7f);
            p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.MASTER, 0.8f, 1.2f);
        }
    }
}
