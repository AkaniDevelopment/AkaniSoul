package eu.akani.akanisoul.command;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.gui.SoulOverviewGui;
import eu.akani.akanisoul.util.Message;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SoulCommand implements CommandExecutor {

    private final AkaniSoul plugin;

    public SoulCommand(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            Message.error(sender, "Nur für Spieler.");
            return true;
        }
        new SoulOverviewGui(plugin).open(player);
        return true;
    }
}
