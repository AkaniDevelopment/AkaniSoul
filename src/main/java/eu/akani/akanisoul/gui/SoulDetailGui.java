package eu.akani.akanisoul.gui;

import eu.akani.akanisoul.AkaniSoul;
import eu.akani.akanisoul.model.Soul;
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

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

public class SoulDetailGui implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final int PAGE_SIZE = 45;
    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd.MM.yyyy HH:mm");

    private static final NamespacedKey KEY_PAGE   = new NamespacedKey("akanisoul", "det_page");
    private static final NamespacedKey KEY_SERVER = new NamespacedKey("akanisoul", "det_server");
    private static final NamespacedKey KEY_LABEL  = new NamespacedKey("akanisoul", "det_label");
    private static final NamespacedKey KEY_ACTION = new NamespacedKey("akanisoul", "det_action");

    private final AkaniSoul plugin;

    public SoulDetailGui(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    public void open(Player player, String server, String label, int page) {
        CompletableFuture<List<Soul>> soulsFuture =
                plugin.getSoulRepository().getSoulsOnServer(server);
        CompletableFuture<List<Integer>> collectedFuture =
                plugin.getSoulRepository().getCollectedIds(player.getUniqueId(), server);

        CompletableFuture.allOf(soulsFuture, collectedFuture).thenCompose(v -> {
            List<Soul> souls = soulsFuture.join();
            Set<Integer> collectedIds = new HashSet<>(collectedFuture.join());

            // Fetch timestamps for collected souls async
            List<CompletableFuture<Map.Entry<Integer, Timestamp>>> tsFutures = souls.stream()
                    .filter(s -> collectedIds.contains(s.id()))
                    .map(s -> plugin.getSoulRepository().getCollectedAt(player.getUniqueId(), s.id())
                            .thenApply(ts -> Map.entry(s.id(), ts)))
                    .toList();

            return CompletableFuture.allOf(tsFutures.toArray(new CompletableFuture[0]))
                    .thenApply(ignored -> {
                        Map<Integer, Timestamp> timestamps = tsFutures.stream()
                                .map(CompletableFuture::join)
                                .filter(e -> e.getValue() != null)
                                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
                        return new LoadResult(souls, collectedIds, timestamps);
                    });
        }).thenAccept(result ->
                plugin.getServer().getScheduler().runTask(plugin, () ->
                        buildAndOpen(player, server, label, result.souls(), result.collected(), result.timestamps(), page))
        ).exceptionally(ex -> {
            plugin.getLogger().severe("Detail GUI error: " + ex.getMessage());
            return null;
        });
    }

    private void buildAndOpen(Player player, String server, String label,
                               List<Soul> souls, Set<Integer> collected,
                               Map<Integer, Timestamp> timestamps, int page) {
        int totalPages = souls.isEmpty() ? 1 : (int) Math.ceil(souls.size() / (double) PAGE_SIZE);
        int safePage = Math.max(0, Math.min(page, totalPages - 1));

        Inventory inv = Bukkit.createInventory(new DetailHolder(), 54,
                MM.deserialize("<gray>✦ <white>" + label + " <gray>— Souls"));

        ItemStack bg = GuiUtil.makeItem(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 54; i++) inv.setItem(i, bg);

        int start = safePage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, souls.size());

        for (int i = start; i < end; i++) {
            Soul soul = souls.get(i);
            boolean found = collected.contains(soul.id());
            ItemStack item;

            if (found) {
                Timestamp ts = timestamps.get(soul.id());
                String date = ts != null ? DATE_FMT.format(ts) : "Unbekannt";
                item = GuiUtil.makeItem(Material.LIME_WOOL,
                        "<green>Soul #" + soul.id(),
                        List.of(MM.deserialize("<dark_gray>Gefunden am " + date)));
            } else {
                item = GuiUtil.makeItem(Material.GRAY_WOOL,
                        "<gray>??? Soul #" + soul.id(),
                        List.of(MM.deserialize("<dark_gray>Noch nicht gefunden.")));
            }
            inv.setItem(i - start, item);
        }

        // Back button
        ItemStack back = GuiUtil.makeItem(Material.ARROW, "<gray>« Zurück", List.of());
        back.editMeta(meta -> meta.getPersistentDataContainer()
                .set(KEY_ACTION, PersistentDataType.STRING, "back"));
        inv.setItem(49, back);

        // Prev
        if (safePage > 0) {
            ItemStack prev = GuiUtil.makeItem(Material.ARROW, "<gray>« Vorherige Seite", List.of());
            prev.editMeta(meta -> {
                var pdc = meta.getPersistentDataContainer();
                pdc.set(KEY_ACTION, PersistentDataType.STRING, "prev");
                pdc.set(KEY_PAGE, PersistentDataType.INTEGER, safePage - 1);
                pdc.set(KEY_SERVER, PersistentDataType.STRING, server);
                pdc.set(KEY_LABEL, PersistentDataType.STRING, label);
            });
            inv.setItem(45, prev);
        }

        // Next
        if (safePage < totalPages - 1) {
            ItemStack next = GuiUtil.makeItem(Material.ARROW, "<gray>Nächste Seite »", List.of());
            next.editMeta(meta -> {
                var pdc = meta.getPersistentDataContainer();
                pdc.set(KEY_ACTION, PersistentDataType.STRING, "next");
                pdc.set(KEY_PAGE, PersistentDataType.INTEGER, safePage + 1);
                pdc.set(KEY_SERVER, PersistentDataType.STRING, server);
                pdc.set(KEY_LABEL, PersistentDataType.STRING, label);
            });
            inv.setItem(53, next);
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof DetailHolder)) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        var pdc = clicked.getItemMeta().getPersistentDataContainer();
        String action = pdc.get(KEY_ACTION, PersistentDataType.STRING);
        if (action == null) return;

        switch (action) {
            case "back" -> plugin.getServer().getScheduler().runTask(plugin, () ->
                    new SoulOverviewGui(plugin).open(player));
            case "prev", "next" -> {
                String server = pdc.get(KEY_SERVER, PersistentDataType.STRING);
                String label  = pdc.get(KEY_LABEL, PersistentDataType.STRING);
                Integer nextPage = pdc.get(KEY_PAGE, PersistentDataType.INTEGER);
                if (server != null && label != null && nextPage != null) {
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                            open(player, server, label, nextPage));
                }
            }
        }
    }

    private record LoadResult(List<Soul> souls, Set<Integer> collected, Map<Integer, Timestamp> timestamps) {}

    public static class DetailHolder implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() { throw new UnsupportedOperationException(); }
    }
}
