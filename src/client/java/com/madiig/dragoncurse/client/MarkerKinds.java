package com.madiig.dragoncurse.client;

public final class MarkerKinds {
    public static final String[] LABELS = {"▼ Сюди", "⚠ Небезпека", "★ Взяти", "⚒ Скрафтити", "♥ Їжа", "✖ Ні"};
    public static final int[] COLORS = {0xFFFFFF, 0xFF4040, 0xFFD700, 0x40E0FF, 0x55FF55, 0xB0B0B0};
    public static final int DIGIT_COLOR = 0xFF80FF;
    public static final int LIFETIME_TICKS = 240;

    private MarkerKinds() {}

    public static String label(int kind, int digit) {
        if (kind >= 0 && kind < LABELS.length) return LABELS[kind];
        return String.valueOf(digit);
    }

    public static int color(int kind) {
        if (kind >= 0 && kind < COLORS.length) return COLORS[kind];
        return DIGIT_COLOR;
    }
}
