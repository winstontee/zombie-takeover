package com.capybarasurvival.rules;

/** Which way to point the HUD's alarm arrow. */
public final class Compass {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private Compass() {}

    /**
     * The arrow towards a point {@code dx, dz} blocks away, for someone facing Minecraft yaw {@code yaw}
     * (0 = south/+z, a bigger yaw turns right). Up means straight ahead.
     */
    public static String arrow(double dx, double dz, float yaw) {
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = ((target - yaw) % 360 + 540) % 360 - 180;
        return ARROWS[Math.floorMod((int) Math.round(rel / 45), 8)];
    }
}
