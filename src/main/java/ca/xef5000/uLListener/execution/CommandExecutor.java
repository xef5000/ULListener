package ca.xef5000.uLListener.execution;

import ca.xef5000.uLListener.config.CommandDef;
import ca.xef5000.uLListener.config.ListenerDef;
import ca.xef5000.uLListener.config.RunAs;
import ca.xef5000.ultimateLogger.api.LogData;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Resolves command placeholders and dispatches a listener's commands.
 * <p>
 * Placeholder substitution is pure and happens immediately (the event may have fired off the main
 * thread). Sender resolution and command dispatch touch live Bukkit state and are therefore run on
 * the main thread: a single task scheduled after the listener's {@code delay-ticks} resolves the
 * sender, then each command is scheduled at its cumulative offset.
 */
public final class CommandExecutor {

    private final JavaPlugin plugin;
    private final Logger logger;

    public CommandExecutor(JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    /**
     * Execute the commands of a matched listener.
     *
     * @param def     the listener that matched
     * @param logType the UltimateLogger log type that fired
     * @param data    the log payload, used for placeholder substitution and player resolution
     */
    public void execute(ListenerDef def, String logType, LogData data) {
        // Resolve placeholders up front (pure; safe on any thread).
        List<String> resolved = new ArrayList<>(def.commands().size());
        for (CommandDef cmd : def.commands()) {
            resolved.add(PlaceholderReplacer.replace(cmd.command(), logType, data));
        }

        final long initialDelay = def.initialDelayTicks();
        // All Bukkit state access happens inside this main-thread task.
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            CommandSender sender = resolveSender(def.runAs(), data);
            if (sender == null) {
                return;
            }
            long cumulative = 0;
            for (int i = 0; i < def.commands().size(); i++) {
                cumulative += def.commands().get(i).delayTicks();
                String command = normalize(resolved.get(i));
                if (command.isEmpty()) {
                    continue;
                }
                if (cumulative <= 0) {
                    dispatch(sender, def.id(), command);
                } else {
                    final CommandSender s = sender;
                    final String c = command;
                    final long at = cumulative;
                    Bukkit.getScheduler().runTaskLater(plugin, () -> dispatch(s, def.id(), c), at);
                }
            }
        }, initialDelay);
    }

    /** Resolve the sender for a {@link RunAs} setting on the main thread. Returns {@code null} (with a warning) if a player cannot be found. */
    private CommandSender resolveSender(RunAs runAs, LogData data) {
        if (runAs == RunAs.PLAYER) {
            UUID uuid = data.getUUID("player_uuid");
            Player player = uuid != null ? Bukkit.getPlayer(uuid) : null;
            if (player == null) {
                String name = data.getString("player_name");
                if (name != null && !name.isBlank()) {
                    player = Bukkit.getPlayerExact(name);
                }
            }
            if (player == null) {
                logger.warning("Listener with run-as: PLAYER could not resolve an online player "
                        + "(player_uuid/player_name missing or player offline); skipping its commands.");
                return null;
            }
            return player;
        }
        return Bukkit.getConsoleSender();
    }

    private void dispatch(CommandSender sender, String listenerId, String command) {
        try {
            Bukkit.dispatchCommand(sender, command);
        } catch (Exception ex) {
            logger.warning("Listener '" + listenerId + "' command failed ('" + command + "'): " + ex.getMessage());
        }
    }

    /** Strip a single leading slash (console-style dispatch) and trim. */
    private static String normalize(String command) {
        if (command == null) {
            return "";
        }
        String trimmed = command.trim();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1);
        }
        return trimmed;
    }
}
