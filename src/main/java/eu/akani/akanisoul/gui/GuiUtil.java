package eu.akani.akanisoul.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class GuiUtil {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private GuiUtil() {}

    public static ItemStack makeItem(Material mat, String mmName, List<Component> lore) {
        ItemStack item = new ItemStack(mat);
        item.editMeta(meta -> {
            meta.displayName(MM.deserialize(mmName));
            if (!lore.isEmpty()) meta.lore(lore);
        });
        return item;
    }
}
