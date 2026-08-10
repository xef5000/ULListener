package ca.xef5000.uLListener.config;

/**
 * A single command to run when a listener matches.
 *
 * @param command    the command template, with {@code {placeholder}} tokens resolved at match time
 * @param delayTicks ticks to wait <em>after</em> the previous command before running this one
 */
public record CommandDef(String command, long delayTicks) {
}
