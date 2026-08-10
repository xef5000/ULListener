package ca.xef5000.uLListener.command;

import ca.xef5000.uLListener.config.CommandDef;
import ca.xef5000.uLListener.config.ConfigManager;
import ca.xef5000.uLListener.config.ListenerDef;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Handles {@code /ullistener} (alias {@code /ull}): {@code reload}, {@code list}, {@code info <id>},
 * {@code test <id>} (dry-run preview), and {@code help}.
 */
public final class ULListenerCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList("reload", "list", "info", "test", "help");

    private final ConfigManager configManager;

    public ULListenerCommand(ConfigManager configManager) {
        this.configManager = configManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("ullistener.admin")) {
            sender.sendMessage(color("&cYou do not have permission."));
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                configManager.reload();
                sender.sendMessage(color("&aULListener reloaded. &f" + configManager.getAll().size() + "&a listener(s) loaded."));
            }
            case "list" -> sendList(sender);
            case "info" -> {
                if (requireId(sender, label, args)) {
                    ListenerDef def = configManager.getById(args[1]);
                    if (def == null) {
                        sender.sendMessage(color("&cNo listener named '" + args[1] + "'."));
                    } else {
                        sendInfo(sender, def);
                    }
                }
            }
            case "test" -> {
                if (requireId(sender, label, args)) {
                    ListenerDef def = configManager.getById(args[1]);
                    if (def == null) {
                        sender.sendMessage(color("&cNo listener named '" + args[1] + "'."));
                    } else {
                        sender.sendMessage(color("&eDry-run for listener &f" + def.id() + " &e(commands are NOT executed):"));
                        sendInfo(sender, def);
                        sender.sendMessage(color("&7Placeholders like {player_name} would be filled from the matched log."));
                    }
                }
            }
            default -> sender.sendMessage(color("&cUnknown subcommand. Use &7/" + label + " help&c for usage."));
        }
        return true;
    }

    private void sendList(CommandSender sender) {
        List<ListenerDef> all = configManager.getAll();
        if (all.isEmpty()) {
            sender.sendMessage(color("&eNo listeners configured."));
            return;
        }
        sender.sendMessage(color("&6ULListener listeners (&f" + all.size() + "&6):"));
        for (ListenerDef def : all) {
            sender.sendMessage(color(" &7- &f" + def.id()
                    + " &7[log-type=&f" + def.logType()
                    + "&7, enabled=&f" + def.enabled()
                    + "&7, conditions=&f" + def.conditions().size()
                    + "&7, commands=&f" + def.commands().size() + "&7]"));
        }
    }

    private void sendInfo(CommandSender sender, ListenerDef def) {
        sender.sendMessage(color("&6=== Listener: &f" + def.id() + " &6==="));
        sender.sendMessage(color(" &7enabled: &f" + def.enabled()));
        sender.sendMessage(color(" &7log-type: &f" + def.logType()));
        sender.sendMessage(color(" &7run-as: &f" + def.runAs()));
        sender.sendMessage(color(" &7cancel-log: &f" + def.cancelLog()));
        sender.sendMessage(color(" &7delay-ticks: &f" + def.initialDelayTicks()));
        sender.sendMessage(color(" &7conditions (&f" + def.conditions().size() + "&7):"));
        if (def.conditions().isEmpty()) {
            sender.sendMessage(color("   &7(none — always matches this log type)"));
        } else {
            for (var condition : def.conditions()) {
                sender.sendMessage(color("   &7- [&f" + condition.logicalOperator() + "&7] "
                        + condition.key() + " " + condition.comparator() + " " + condition.value()));
            }
        }
        sender.sendMessage(color(" &7commands (&f" + def.commands().size() + "&7):"));
        for (CommandDef cmd : def.commands()) {
            String suffix = cmd.delayTicks() > 0 ? color(" &7(delay=&f" + cmd.delayTicks() + "&7)") : "";
            sender.sendMessage(color("   &7- &f" + cmd.command()) + suffix);
        }
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(color("&6ULListener commands:"));
        sender.sendMessage(color(" &7/&f" + label + " reload &7- reload the config"));
        sender.sendMessage(color(" &7/&f" + label + " list &7- list all listeners"));
        sender.sendMessage(color(" &7/&f" + label + " info <id> &7- show a listener's parsed configuration"));
        sender.sendMessage(color(" &7/&f" + label + " test <id> &7- dry-run preview (does not run commands)"));
        sender.sendMessage(color(" &7/&f" + label + " help &7- this message"));
    }

    private boolean requireId(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(color("&cUsage: /" + label + " " + args[0] + " <id>"));
            return false;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("ullistener.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(prefix)).collect(Collectors.toList());
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("test"))) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return configManager.getAll().stream()
                    .map(ListenerDef::id)
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    private static String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
