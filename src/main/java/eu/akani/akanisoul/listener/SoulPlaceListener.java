package eu.akani.akanisoul.listener;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.util.Message;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class SoulPlaceListener implements Listener {

    public static final NamespacedKey SOUL_KEY = new NamespacedKey("akanisoul", "soul_id");

    private final AkaniSoul plugin;
    private final Set<UUID> placementMode = new HashSet<>();

    public SoulPlaceListener(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    public void togglePlacementMode(Player player) {
        if (placementMode.remove(player.getUniqueId())) {
            Message.info(player, "Placement-Modus deaktiviert.");
        } else {
            placementMode.add(player.getUniqueId());
            Message.info(player, "Placement-Modus aktiviert. Platziere Spielerköpfe um Souls zu registrieren.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (!placementMode.contains(player.getUniqueId())) return;

        Block block = event.getBlockPlaced();
        if (block.getType() != Material.PLAYER_HEAD && block.getType() != Material.PLAYER_WALL_HEAD) return;

        String serverName = plugin.getPluginConfig().getServerName();
        String world = block.getWorld().getName();
        int x = block.getX(), y = block.getY(), z = block.getZ();

        plugin.getSoulRepository().registerSoul(serverName, world, x, y, z, player.getUniqueId())
                .thenCompose(soul -> {
                    if (soul == null) return java.util.concurrent.CompletableFuture.completedFuture(null);
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (block.getState() instanceof Skull skull) {
                            skull.getPersistentDataContainer().set(SOUL_KEY, PersistentDataType.INTEGER, soul.id());
                            skull.update();
                        }
                    });
                    return plugin.getSoulRepository().countSoulsOnServer(serverName)
                            .thenAccept(count -> plugin.getServer().getScheduler().runTask(plugin, () ->
                                    Message.success(player, "Soul #" + soul.id() + " registriert. Gesamt auf diesem Server: " + count)));
                })
                .exceptionally(ex -> {
                    plugin.getLogger().severe("Error registering soul: " + ex.getMessage());
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                            Message.error(player, "Fehler beim Registrieren des Souls."));
                    return null;
                });
    }
}
