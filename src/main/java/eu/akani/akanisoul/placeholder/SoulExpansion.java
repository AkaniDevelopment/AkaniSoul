package eu.akani.akanisoul.placeholder;

import eu.akani.akanisoul.AkaniSoul;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class SoulExpansion extends PlaceholderExpansion {

    private final AkaniSoul plugin;

    public SoulExpansion(AkaniSoul plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() { return "akanisoul"; }

    @Override
    public @NotNull String getAuthor() { return "Akani"; }

    @Override
    public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }

    @Override
    public boolean persist() { return true; }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "0";

        // %akanisoul_found%
        if (params.equals("found")) {
            try {
                return String.valueOf(
                        plugin.getSoulRepository().countCollectedAll(player.getUniqueId()).get());
            } catch (Exception e) {
                return "0";
            }
        }

        // %akanisoul_found_<server>%
        if (params.startsWith("found_")) {
            String server = params.substring(6);
            try {
                return String.valueOf(
                        plugin.getSoulRepository().countCollected(player.getUniqueId(), server).get());
            } catch (Exception e) {
                return "0";
            }
        }

        // %akanisoul_total_<server>%
        if (params.startsWith("total_")) {
            String server = params.substring(6);
            try {
                return String.valueOf(
                        plugin.getSoulRepository().countSoulsOnServer(server).get());
            } catch (Exception e) {
                return "0";
            }
        }

        return null;
    }
}
