package com.zombietakeover.item;

/** Which mouse clicks a gun in hand takes over from their normal job. */
public final class GunControls {
    private GunControls() {}

    /** Right-click aims, except at a block: chests, doors and buttons still open with a gun in hand. */
    public static boolean cancelsUse(boolean lookingAtBlock) { return !lookingAtBlock; }

    /** Left-click is the trigger: it never breaks blocks or punches. */
    public static boolean cancelsAttack(boolean lookingAtBlock) { return true; }
}
