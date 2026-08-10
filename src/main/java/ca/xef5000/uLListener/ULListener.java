package ca.xef5000.uLListener;

import ca.xef5000.uLListener.command.ULListenerCommand;
import ca.xef5000.uLListener.config.ConfigManager;
import ca.xef5000.uLListener.execution.CommandExecutor;
import ca.xef5000.uLListener.listener.LogListener;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * ULListener — an UltimateLogger addon that runs commands when logs match conditions.
 * <p>
 * On enable it wires the config, the condition-matching event listener, and the {@code /ullistener}
 * command. UltimateLogger must be present (declared in {@code plugin.yml} via {@code depend}).
 */
public final class ULListener extends JavaPlugin {

    private ConfigManager configManager;

    @Override
    public void onEnable() {
        if (Bukkit.getPluginManager().getPlugin("UltimateLogger") == null) {
            getLogger().severe("UltimateLogger was not found! ULListener requires UltimateLogger to be installed. Disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        this.configManager = new ConfigManager(this);

        CommandExecutor commandExecutor = new CommandExecutor(this);
        getServer().getPluginManager().registerEvents(new LogListener(configManager, commandExecutor), this);

        ULListenerCommand commandHandler = new ULListenerCommand(configManager);
        var command = getCommand("ullistener");
        if (command != null) {
            command.setExecutor(commandHandler);
            command.setTabCompleter(commandHandler);
        } else {
            getLogger().severe("Command 'ullistener' is not registered — check plugin.yml.");
        }

        getLogger().info("ULListener enabled.");
    }

    @Override
    public void onDisable() {
        // Bukkit unregisters listeners automatically on disable.
    }

    /** @return the active config manager, or {@code null} before enable / after disable. */
    public ConfigManager getConfigManager() {
        return configManager;
    }
}
