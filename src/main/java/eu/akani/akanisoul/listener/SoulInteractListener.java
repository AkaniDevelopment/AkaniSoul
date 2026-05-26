package eu.akani.akanisoul.listener;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.util.Message;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.persistence.PersistentDataType;

public class SoulInteractListener implements Listener {

    private final AkaniSoul plugin;

    public SoulInteractListener(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;
        if (block.getType() != Material.PLAYER_HEAD && block.getType() != Material.PLAYER_WALL_HEAD) return;
        if (!(block.getState() instanceof Skull skull)) return;

        Integer soulId = skull.getPersistentDataContainer().get(SoulPlaceListener.SOUL_KEY, PersistentDataType.INTEGER);
        if (soulId == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        String serverName = plugin.getPluginConfig().getServerName();

        plugin.getSoulRepository().hasCollected(player.getUniqueId(), soulId)
                .thenCompose(already -> {
                    if (already) {
                        plugin.getServer().getScheduler().runTask(plugin, () ->
                                Message.error(player, "Diese Soul hast du bereits gefunden!"));
                        return java.util.concurrent.CompletableFuture.completedFuture(null);
                    }
                    return plugin.getSoulRepository().collectSoul(player.getUniqueId(), soulId)
                            .thenCompose(v -> plugin.getSoulRepository().countCollected(player.getUniqueId(), serverName)
                                    .thenCompose(collected -> plugin.getSoulRepository().countSoulsOnServer(serverName)
                                            .thenAccept(total -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                                                Location center = block.getLocation().add(0.5, 0.5, 0.5);
                                                block.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, center, 30, 0.3, 0.3, 0.3, 0.05);
                                                player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
                                                Message.success(player, "Soul gefunden! " + collected + "/" + total + " auf diesem Server.");
                                            }))));
                })
                .exceptionally(ex -> {
                    plugin.getLogger().severe("Error collecting soul: " + ex.getMessage());
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                            Message.error(player, "Fehler beim Sammeln des Souls."));
                    return null;
                });
    }
}
