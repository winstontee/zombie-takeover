package com.zombietakeover.item;

/** One shooter's trigger: turns "button down or up this tick" into shots, per fire mode. */
public final class Trigger {
    public enum Action { NONE, FIRE, CHARGED }

    private boolean wasDown;
    private int heldTicks;
    private long lastShot = Long.MIN_VALUE / 2;

    public Action step(GunStats s, boolean down, long now) {
        boolean pressed = down && !wasDown;
        boolean released = !down && wasDown;
        int held = heldTicks;
        wasDown = down;
        heldTicks = down ? (pressed ? 0 : heldTicks + 1) : 0;
        boolean ready = now - lastShot >= s.interval();
        Action a = Action.NONE;
        switch (s.mode()) {
            case SINGLE -> { if (pressed && ready) a = Action.FIRE; }
            case AUTO -> {
                if (down && heldTicks >= s.windup() && ready) a = Action.FIRE;
            }
            case CHARGE -> {
                if (down && heldTicks == s.windup()) a = Action.CHARGED;
                if (released && held >= s.windup() && ready) a = Action.FIRE;
            }
        }
        if (a == Action.FIRE) lastShot = now;
        return a;
    }

    /** Let go of everything (item switched, died, reloading). */
    public void reset() {
        wasDown = false;
        heldTicks = 0;
    }

    public int heldTicks() { return heldTicks; }

    public boolean down() { return wasDown; }
}
