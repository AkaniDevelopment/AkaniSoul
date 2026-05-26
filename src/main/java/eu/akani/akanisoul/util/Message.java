package eu.akani.akanisoul.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;

public final class Message {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String PREFIX = "<gray>[<blue>Akani</blue>]</gray> ";

    private Message() {}

    public static void info(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + "<gray>" + text + "</gray>"));
    }

    public static void success(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + "<green>" + text + "</green>"));
    }

    public static void error(CommandSender sender, String text) {
        sender.sendMessage(MM.deserialize(PREFIX + "<red>" + text + "</red>"));
    }

    public static Component info(String text) {
        return MM.deserialize(PREFIX + "<gray>" + text + "</gray>");
    }

    public static Component success(String text) {
        return MM.deserialize(PREFIX + "<green>" + text + "</green>");
    }

    public static Component error(String text) {
        return MM.deserialize(PREFIX + "<red>" + text + "</red>");
    }
}
