package com.zombietakeover.client;

/** Colours and text for the magazine count by the hotbar. */
public final class AmmoHud {
    public static final int WHITE = 0xFFFFFF, YELLOW = 0xFFFF55, RED = 0xFF5555;

    private AmmoHud() {}

    /** Red when empty, yellow in the last quarter of the magazine. */
    public static int color(int mag, int size) {
        if (mag <= 0) return RED;
        return mag * 4 <= size ? YELLOW : WHITE;
    }

    public static String magText(int mag, int size) { return mag + " / " + size; }
}
