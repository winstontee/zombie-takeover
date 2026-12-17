package com.zombietakeover.match;

/** Who may start a new match in the same world. */
public final class NewMatch {
    private NewMatch() {}

    /** Anyone once the match is over; operators at any time once one has started. */
    public static boolean allowed(boolean started, boolean finished, boolean operator) {
        return started && (finished || operator);
    }
}
