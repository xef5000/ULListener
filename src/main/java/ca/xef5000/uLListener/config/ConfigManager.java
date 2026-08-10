package ca.xef5000.uLListener.config;

import ca.xef5000.ultimateLogger.api.FilterCondition;
import ca.xef5000.ultimateLogger.utils.FilterSerializer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads and indexes the {@code listeners} defined in {@code config.yml}.
 * <p>
 * Condition strings are parsed by reusing UltimateLogger's own
 * {@link FilterSerializer#deserialize}, so a listener matches with exactly the same semantics as a
 * webhook condition.
 */
public final class ConfigManager {

    private final JavaPlugin plugin;

    // Index for fast lookup at match time.
    private final Map<String, List<ListenerDef>> byType = new HashMap<>();
    private final List<ListenerDef> wildcard = new ArrayList<>();
    private List<ListenerDef> all = List.of();
    private boolean verbose = true;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    /** Reload from disk and rebuild the index. */
    public void reload() {
        plugin.reloadConfig();
        load();
    }

    private void load() {
        byType.clear();
        wildcard.clear();
        verbose = plugin.getConfig().getBoolean("settings.verbose", true);

        ConfigurationSection listeners = plugin.getConfig().getConfigurationSection("listeners");
        if (listeners == null) {
            all = List.of();
            plugin.getLogger().info("No 'listeners' section configured; ULListener is active but has nothing to do.");
            return;
        }

        List<ListenerDef> built = new ArrayList<>();
        for (String id : listeners.getKeys(false)) {
            ConfigurationSection section = listeners.getConfigurationSection(id);
            if (section == null) {
                continue;
            }
            try {
                ListenerDef def = parseListener(id, section);
                built.add(def);
                if ("*".equals(def.logType())) {
                    wildcard.add(def);
                } else {
                    byType.computeIfAbsent(def.logType(), k -> new ArrayList<>()).add(def);
                }
            } catch (Exception ex) {
                plugin.getLogger().warning("Skipping listener '" + id + "': " + ex.getMessage());
            }
        }
        all = Collections.unmodifiableList(built);

        if (verbose) {
            plugin.getLogger().info("Loaded " + all.size() + " listener(s).");
        }
    }

    private ListenerDef parseListener(String id, ConfigurationSection section) {
        String logType = section.getString("log-type");
        if (logType == null || logType.isBlank()) {
            throw new IllegalArgumentException("missing or blank 'log-type'");
        }

        List<CommandDef> commands = parseCommands(section);
        if (commands.isEmpty()) {
            throw new IllegalArgumentException("no 'commands' defined");
        }

        return new ListenerDef(
                id,
                section.getBoolean("enabled", true),
                logType,
                parseConditions(section.getString("condition")),
                parseRunAs(section.getString("run-as", "CONSOLE")),
                section.getBoolean("cancel-log", false),
                Math.max(0, section.getLong("delay-ticks", 0)),
                commands
        );
    }

    /**
     * Parse a condition string. {@link FilterSerializer#deserialize} treats the token before the
     * first {@code ;}/{@code &} as a throwaway "filter prefix", so we prepend {@code ;} exactly like
     * UltimateLogger's own {@code ConfigManager} does — this keeps the real first condition.
     */
    private List<FilterCondition> parseConditions(String conditionStr) {
        if (conditionStr == null || conditionStr.isBlank()) {
            return List.of();
        }
        String prefixed = (conditionStr.startsWith(";") || conditionStr.startsWith("&"))
                ? conditionStr : ";" + conditionStr;
        return FilterSerializer.deserialize(prefixed).getValue();
    }

    private RunAs parseRunAs(String value) {
        if (value == null) {
            return RunAs.CONSOLE;
        }
        return "PLAYER".equalsIgnoreCase(value.trim()) ? RunAs.PLAYER : RunAs.CONSOLE;
    }

    @SuppressWarnings("unchecked")
    private List<CommandDef> parseCommands(ConfigurationSection section) {
        List<CommandDef> result = new ArrayList<>();
        List<?> raw = section.getList("commands");
        if (raw == null) {
            return result;
        }
        for (Object entry : raw) {
            if (entry instanceof String s) {
                if (!s.isBlank()) {
                    result.add(new CommandDef(s, 0));
                }
            } else if (entry instanceof Map<?, ?> map) {
                Object cmdObj = map.get("command");
                if (cmdObj == null) {
                    continue;
                }
                String cmd = cmdObj.toString();
                if (cmd.isBlank()) {
                    continue;
                }
                result.add(new CommandDef(cmd, parseDelay(map.get("delay"))));
            }
        }
        return result;
    }

    private long parseDelay(Object value) {
        if (value instanceof Number n) {
            return Math.max(0, n.longValue());
        }
        if (value instanceof String s) {
            try {
                return Math.max(0, Long.parseLong(s.trim()));
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        return 0;
    }

    /**
     * All listeners that should be evaluated for a log of the given type: the type-specific listeners
     * plus any {@code "*"} wildcard listeners. Returns an empty list if none apply.
     */
    public List<ListenerDef> getListenersFor(String logType) {
        List<ListenerDef> typeSpecific = byType.get(logType);
        if (typeSpecific == null || typeSpecific.isEmpty()) {
            return wildcard.isEmpty() ? List.of() : List.copyOf(wildcard);
        }
        if (wildcard.isEmpty()) {
            return List.copyOf(typeSpecific);
        }
        List<ListenerDef> combined = new ArrayList<>(typeSpecific.size() + wildcard.size());
        combined.addAll(typeSpecific);
        combined.addAll(wildcard);
        return combined;
    }

    /** All loaded listeners, in config order. */
    public List<ListenerDef> getAll() {
        return all;
    }

    /** Look up a single listener by id, or {@code null}. */
    public ListenerDef getById(String id) {
        for (ListenerDef def : all) {
            if (def.id().equals(id)) {
                return def;
            }
        }
        return null;
    }

    public boolean isVerbose() {
        return verbose;
    }
}
