package eu.akani.akanisoul.command;

import eu.akani.akanisoul.listener.SoulPlaceListener;
import eu.akani.akanisoul.util.Message;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SoulPlaceCommand implements CommandExecutor {

    private final SoulPlaceListener placeListener;

    public SoulPlaceCommand(SoulPlaceListener placeListener) {
        this.placeListener = placeListener;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            Message.error(sender, "Nur für Spieler.");
            return true;
        }
        placeListener.togglePlacementMode(player);
        return true;
    }
}
