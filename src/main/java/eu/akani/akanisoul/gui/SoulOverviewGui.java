package eu.akani.akanisoul.gui;

import eu.akani.akanisoul.AkaniSoul;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class SoulOverviewGui implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final NamespacedKey KEY_SERVER = new NamespacedKey("akanisoul", "ov_server");

    static final List<String> SERVERS = List.of("lobby", "citybuild", "smp", "farmwelt");
    static final List<String> SERVER_LABELS = List.of("Lobby", "Citybuild", "SMP", "Farmwelt");
    private static final int[] SERVER_SLOTS = {20, 22, 24, 26};

    private final AkaniSoul plugin;

    public SoulOverviewGui(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        List<CompletableFuture<int[]>> futures = SERVERS.stream()
                .map(server ->
                        plugin.getSoulRepository().countCollected(player.getUniqueId(), server)
                                .thenCombine(plugin.getSoulRepository().countSoulsOnServer(server),
                                        (col, tot) -> new int[]{col, tot}))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenRun(() -> {
                    int[][] data = futures.stream().map(CompletableFuture::join).toArray(int[][]::new);
                    plugin.getServer().getScheduler().runTask(plugin, () -> buildAndOpen(player, data));
                })
                .exceptionally(ex -> {
                    plugin.getLogger().severe("Overview GUI load error: " + ex.getMessage());
                    return null;
                });
    }

    private void buildAndOpen(Player player, int[][] data) {
        Inventory inv = Bukkit.createInventory(new OverviewHolder(), 54,
                MM.deserialize("<gray>✦ <white>Souls <gray>✦"));

        ItemStack bg = GuiUtil.makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, bg);

        for (int i = 0; i < SERVERS.size(); i++) {
            int col = data[i][0];
            int tot = data[i][1];
            String label = SERVER_LABELS.get(i);
            String server = SERVERS.get(i);

            List<Component> lore;
            if (tot == 0) {
                lore = List.of(MM.deserialize("<gray>Noch keine Souls versteckt."));
            } else {
                int pct = (int) (col * 100.0 / tot);
                lore = Arrays.asList(
                        MM.deserialize("<gray>Souls gefunden: <white>" + col + "<gray>/<white>" + tot),
                        MM.deserialize("<gray>Fortschritt: <white>" + pct + "%"),
                        Component.empty(),
                        MM.deserialize("<dark_gray>Klicke für Details")
                );
            }

            ItemStack item = GuiUtil.makeItem(Material.COMPASS,
                    "<b><color:#00bcd4>" + label + "</color></b>", lore);
            item.editMeta(meta -> meta.getPersistentDataContainer()
                    .set(KEY_SERVER, PersistentDataType.STRING, server));
            inv.setItem(SERVER_SLOTS[i], item);
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof OverviewHolder)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        String server = clicked.getItemMeta().getPersistentDataContainer()
                .get(KEY_SERVER, PersistentDataType.STRING);
        if (server == null) return;

        int idx = SERVERS.indexOf(server);
        if (idx < 0) return;
        String label = SERVER_LABELS.get(idx);

        plugin.getServer().getScheduler().runTask(plugin, () ->
                new SoulDetailGui(plugin).open(player, server, label, 0));
    }

    public static class OverviewHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() { throw new UnsupportedOperationException(); }
    }
}
