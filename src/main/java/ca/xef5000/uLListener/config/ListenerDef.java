package ca.xef5000.uLListener.config;

import ca.xef5000.ultimateLogger.api.FilterCondition;

import java.util.List;

/**
 * One configured listener: a log type plus matching conditions plus the commands to run on a match.
 *
 * @param id                the config key identifying this listener
 * @param enabled           whether this listener is active
 * @param logType           the UltimateLogger log type to match, or {@code "*"} for any log type
 * @param conditions        parsed filter conditions (UltimateLogger grammar); empty means always match
 * @param runAs             who the commands run as
 * @param cancelLog         if true, a match cancels {@code LogQueuedEvent} (stops storage and UL webhooks)
 * @param initialDelayTicks ticks to wait before the first command
 * @param commands          the commands to execute on match
 */
public record ListenerDef(String id, boolean enabled, String logType,
                          List<FilterCondition> conditions, RunAs runAs,
                          boolean cancelLog, long initialDelayTicks,
                          List<CommandDef> commands) {
}
