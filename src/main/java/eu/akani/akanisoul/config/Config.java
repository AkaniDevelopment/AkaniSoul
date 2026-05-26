package eu.akani.akanisoul.config;

import eu.akani.akanisoul.AkaniSoul;
import org.bukkit.configuration.file.FileConfiguration;

public class Config {

    private final AkaniSoul plugin;

    private String serverName;
    private String dbHost;
    private int dbPort;
    private String dbDatabase;
    private String dbUsername;
    private String dbPassword;
    private int poolSize;

    public Config(AkaniSoul plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration cfg = plugin.getConfig();

        serverName = cfg.getString("server-name", "default");
        dbHost = cfg.getString("database.host", "172.18.0.1");
        dbPort = cfg.getInt("database.port", 3306);
        dbDatabase = cfg.getString("database.database", "s1_mcdata");
        dbUsername = cfg.getString("database.username", "mc");
        dbPassword = cfg.getString("database.password", "passwort");
        poolSize = cfg.getInt("database.pool-size", 5);
    }

    public String getServerName() { return serverName; }
    public String getDbHost() { return dbHost; }
    public int getDbPort() { return dbPort; }
    public String getDbDatabase() { return dbDatabase; }
    public String getDbUsername() { return dbUsername; }
    public String getDbPassword() { return dbPassword; }
    public int getPoolSize() { return poolSize; }
}
