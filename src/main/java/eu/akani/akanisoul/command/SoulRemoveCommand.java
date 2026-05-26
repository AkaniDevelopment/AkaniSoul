package eu.akani.akanisoul.command;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.listener.SoulPlaceListener;
import eu.akani.akanisoul.util.Message;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

public class SoulRemoveCommand implements CommandExecutor {

    private final AkaniSoul plugin;

    public SoulRemoveCommand(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            Message.error(sender, "Nur für Spieler.");
            return true;
        }

        Block target = player.getTargetBlockExact(8);
        if (target == null || !(target.getState() instanceof Skull skull)) {
            Message.error(player, "Kein registrierter Soul in Sichtlinie.");
            return true;
        }

        Integer soulId = skull.getPersistentDataContainer().get(SoulPlaceListener.SOUL_KEY, PersistentDataType.INTEGER);
        if (soulId == null) {
            Message.error(player, "Kein registrierter Soul in Sichtlinie.");
            return true;
        }

        final int finalId = soulId;
        final Block finalBlock = target;

        plugin.getSoulRepository().deleteSoul(finalId)
                .thenRun(() -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    finalBlock.breakNaturally();
                    Message.success(player, "Soul #" + finalId + " entfernt.");
                }))
                .exceptionally(ex -> {
                    plugin.getLogger().severe("Error removing soul: " + ex.getMessage());
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                            Message.error(player, "Fehler beim Entfernen des Souls."));
                    return null;
                });

        return true;
    }
}
