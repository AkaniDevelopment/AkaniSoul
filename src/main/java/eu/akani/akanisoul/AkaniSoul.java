package eu.akani.akanisoul;

import eu.akani.akanisoul.command.*;
import eu.akani.akanisoul.config.Config;
import eu.akani.akanisoul.database.DatabaseManager;
import eu.akani.akanisoul.database.SoulRepository;
import eu.akani.akanisoul.gui.SoulDetailGui;
import eu.akani.akanisoul.gui.SoulOverviewGui;
import eu.akani.akanisoul.listener.SoulInteractListener;
import eu.akani.akanisoul.listener.SoulPlaceListener;
import eu.akani.akanisoul.placeholder.SoulExpansion;
import org.bukkit.plugin.java.JavaPlugin;

public class AkaniSoul extends JavaPlugin {

    private Config pluginConfig;
    private DatabaseManager databaseManager;
    private SoulRepository soulRepository;

    @Override
    public void onEnable() {
        pluginConfig = new Config(this);

        databaseManager = new DatabaseManager(pluginConfig);
        soulRepository = new SoulRepository(databaseManager);
        soulRepository.createTables();

        SoulPlaceListener placeListener = new SoulPlaceListener(this);
        getServer().getPluginManager().registerEvents(placeListener, this);
        getServer().getPluginManager().registerEvents(new SoulInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new SoulOverviewGui(this), this);
        getServer().getPluginManager().registerEvents(new SoulDetailGui(this), this);

        getCommand("souls").setExecutor(new SoulCommand(this));
        getCommand("soulplace").setExecutor(new SoulPlaceCommand(placeListener));
        getCommand("soulremove").setExecutor(new SoulRemoveCommand(this));
        getCommand("souladmin").setExecutor(new SoulAdminCommand(this));

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new SoulExpansion(this).register();
            getLogger().info("PlaceholderAPI hooked.");
        }

        getLogger().info("AkaniSoul enabled on server: " + pluginConfig.getServerName());
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) databaseManager.close();
        getLogger().info("AkaniSoul disabled.");
    }

    public Config getPluginConfig() { return pluginConfig; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public SoulRepository getSoulRepository() { return soulRepository; }
}
