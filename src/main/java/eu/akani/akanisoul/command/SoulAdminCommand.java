package eu.akani.akanisoul.command;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.util.Message;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public class SoulAdminCommand implements CommandExecutor {

    private final AkaniSoul plugin;

    public SoulAdminCommand(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            Message.info(sender, "Verwendung: /souladmin reload");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            plugin.getPluginConfig().load();
            plugin.getDatabaseManager().reconnect(plugin.getPluginConfig());
            plugin.getSoulRepository().createTables();
            Message.success(sender, "AkaniSoul Config und Datenbank neu geladen.");
        } else {
            Message.error(sender, "Unbekannter Unterbefehl. Verwendung: /souladmin reload");
        }

        return true;
    }
}
