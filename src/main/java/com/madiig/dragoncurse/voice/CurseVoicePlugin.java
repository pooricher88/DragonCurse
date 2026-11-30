package com.madiig.dragoncurse.voice;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.Role;
import com.madiig.dragoncurse.curse.CurseState;
import com.madiig.dragoncurse.curse.LocalRole;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import net.minecraft.server.level.ServerPlayer;

/**
 * Інтеграція з Simple Voice Chat:
 *  - Німий не може говорити (пакети з його мікрофона відкидаються на сервері);
 *  - Глухий чує голоси дуже тихо і приглушено (обробка на його клієнті).
 */
public class CurseVoicePlugin implements VoicechatPlugin {
    /** Гучність для Глухого (0..1). */
    private static final float DEAF_GAIN = 0.18f;

    @Override
    public String getPluginId() {
        return DragonCurse.MOD_ID;
    }

    @Override
    public void registerEvents(EventRegistration reg) {
        reg.registerEvent(MicrophonePacketEvent.class, this::onMicrophone);
        reg.registerEvent(ClientSoundEvent.class, this::onOwnMic);
        reg.registerEvent(ClientReceiveSoundEvent.EntitySound.class, this::onReceive);
        reg.registerEvent(ClientReceiveSoundEvent.LocationalSound.class, this::onReceive);
        reg.registerEvent(ClientReceiveSoundEvent.StaticSound.class, this::onReceive);
    }

    // ---------------- сервер: німий мовчить
    private void onMicrophone(MicrophonePacketEvent event) {
        VoicechatConnection sender = event.getSenderConnection();
        if (sender == null) return;
        Object p = sender.getPlayer().getPlayer();
        if (!(p instanceof ServerPlayer sp)) return;
        CurseState st = CurseState.get(sp.server);
        if (st.active && st.roleOf(sp.getUUID()) == Role.MUTE) event.cancel();
    }

    // ---------------- клієнт: власний мікрофон німого глушимо ще до відправки
    private void onOwnMic(ClientSoundEvent event) {
        if (LocalRole.effective() != Role.MUTE) return;
        short[] audio = event.getRawAudio();
        if (audio != null) event.setRawAudio(new short[audio.length]);
    }

    // ---------------- клієнт: глухий чує тихо і приглушено
    private void onReceive(ClientReceiveSoundEvent event) {
        if (LocalRole.effective() != Role.DEAF) return;
        short[] audio = event.getRawAudio();
        if (audio == null) return;
        short[] out = new short[audio.length];
        float prev = 0f;
        // однополюсний фільтр низьких частот ("крізь вату") + зниження гучності
        float alpha = 0.08f;
        for (int i = 0; i < audio.length; i++) {
            prev = prev + alpha * (audio[i] - prev);
            float v = prev * DEAF_GAIN * 2.2f;
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, v));
        }
        event.setRawAudio(out);
    }
}
