package com.madiig.dragoncurse;

import net.minecraft.ChatFormatting;

public enum Role {
    NONE("Без ролі", "none", ChatFormatting.GRAY),
    BLIND("Сліпий", "blind", ChatFormatting.DARK_GRAY),
    DEAF("Глухий", "deaf", ChatFormatting.GOLD),
    MUTE("Німий", "mute", ChatFormatting.AQUA);

    public final String uaName;
    public final String id;
    public final ChatFormatting color;

    Role(String uaName, String id, ChatFormatting color) {
        this.uaName = uaName;
        this.id = id;
        this.color = color;
    }

    public static Role byId(String id) {
        for (Role r : values()) if (r.id.equalsIgnoreCase(id)) return r;
        return NONE;
    }

    public static Role byOrdinal(int o) {
        Role[] v = values();
        return o >= 0 && o < v.length ? v[o] : NONE;
    }

    public String description() {
        return switch (this) {
            case BLIND -> "Ти бачиш лише контури на 5 блоків. Тільки ти можеш крафтити у верстаті.";
            case DEAF -> "Ти майже нічого не чуєш. Тільки ти поповнюєш спільне здоров'я та голод.";
            case MUTE -> "Ти не можеш говорити. Лише ти пам'ятаєш крафти (Книга Пам'яті) і ставиш мітки [G].";
            case NONE -> "Ти спостерігач прокляття.";
        };
    }
}
