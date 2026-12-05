package io.github.mrs1302.portalsymmetry;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

public final class PortalSymmetryPlugin extends JavaPlugin implements TabExecutor {

    private PortalStore store;
    private boolean enabled;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();

        getServer().getPluginManager().registerEvents(new PortalListener(this), this);

        var command = getCommand("portalsymmetry");
        if (command != null) {
            command.setExecutor(this);
            command.setTabCompleter(this);
        }

        getLogger().info("Portal symmetry " + (enabled ? "enabled" : "disabled by config") + ".");
    }

    private void reloadSettings() {
        reloadConfig();
        enabled = getConfig().getBoolean("enabled", true);
        int matchDistance = Math.max(0, getConfig().getInt("match-distance", 4));
        int maxLinks = Math.max(1, getConfig().getInt("max-links-per-player", 32));
        store = new PortalStore(this, matchDistance, maxLinks);
    }

    boolean isFeatureEnabled() {
        return enabled;
    }

    PortalStore getStore() {
        return store;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (!sender.hasPermission("portalsymmetry.admin")) {
            sender.sendMessage("You do not have permission to use this command.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("Usage: /" + label + " <status|reload|clear>");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> {
                sender.sendMessage("PortalSymmetry " + getPluginMeta().getVersion() + ": " + (enabled ? "enabled" : "disabled"));
                if (sender instanceof Player player) {
                    sender.sendMessage("Remembered routes: " + store.size(player));
                }
            }
            case "reload" -> {
                reloadSettings();
                sender.sendMessage("PortalSymmetry reloaded: " + (enabled ? "enabled" : "disabled"));
            }
            case "clear" -> {
                if (sender instanceof Player player) {
                    store.clear(player);
                    sender.sendMessage("Cleared your remembered portal routes.");
                } else {
                    sender.sendMessage("This subcommand requires a player.");
                }
            }
            default -> sender.sendMessage("Usage: /" + label + " <status|reload|clear>");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        if (args.length != 1 || !sender.hasPermission("portalsymmetry.admin")) {
            return List.of();
        }
        return List.of("status", "reload", "clear").stream()
                .filter(it -> it.startsWith(args[0].toLowerCase(Locale.ROOT)))
                .toList();
    }
}
