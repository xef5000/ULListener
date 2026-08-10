package ca.xef5000.uLListener.listener;

import ca.xef5000.uLListener.config.ConfigManager;
import ca.xef5000.uLListener.config.ListenerDef;
import ca.xef5000.uLListener.execution.CommandExecutor;
import ca.xef5000.uLListener.filter.ConditionMatcher;
import ca.xef5000.ultimateLogger.api.events.LogQueuedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.List;

/**
 * Listens to UltimateLogger's {@link LogQueuedEvent} and dispatches commands for every matching
 * listener. The handler intentionally does not set {@code ignoreCancelled} — we may be the ones
 * cancelling the log, and we still want to process all matching listeners regardless.
 */
public final class LogListener implements Listener {

    private final ConfigManager configManager;
    private final CommandExecutor commandExecutor;

    public LogListener(ConfigManager configManager, CommandExecutor commandExecutor) {
        this.configManager = configManager;
        this.commandExecutor = commandExecutor;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onLogQueued(LogQueuedEvent event) {
        String logType = event.getLogType();
        List<ListenerDef> candidates = configManager.getListenersFor(logType);
        if (candidates.isEmpty()) {
            return;
        }

        boolean cancel = false;
        for (ListenerDef def : candidates) {
            if (!def.enabled() || def.commands().isEmpty()) {
                continue;
            }
            if (ConditionMatcher.matches(event.getData(), def.conditions())) {
                commandExecutor.execute(def, logType, event.getData());
                if (def.cancelLog()) {
                    cancel = true;
                }
            }
        }

        if (cancel) {
            // Stops UltimateLogger from storing the log and from firing its own webhooks.
            event.setCancelled(true);
        }
    }
}
