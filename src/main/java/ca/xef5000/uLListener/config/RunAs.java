package ca.xef5000.uLListener.config;

/**
 * Who a listener's commands are executed as.
 */
public enum RunAs {
    /** Run as the server console (the default, and the only option when no player is involved). */
    CONSOLE,
    /** Run as the player named in the matched log (resolved from {@code player_uuid} / {@code player_name}). */
    PLAYER
}
