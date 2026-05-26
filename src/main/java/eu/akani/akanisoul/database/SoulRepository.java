package eu.akani.akanisoul.database;

import eu.akani.akanisoul.model.Soul;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class SoulRepository {

    private final DatabaseManager db;

    public SoulRepository(DatabaseManager db) {
        this.db = db;
    }

    public void createTables() {
        try (Connection con = db.getConnection(); Statement stmt = con.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS akani_soul_locations (
                    id          INT AUTO_INCREMENT PRIMARY KEY,
                    server_name VARCHAR(32)  NOT NULL,
                    world       VARCHAR(64)  NOT NULL,
                    x           INT          NOT NULL,
                    y           INT          NOT NULL,
                    z           INT          NOT NULL,
                    placed_by   VARCHAR(36)  NOT NULL,
                    placed_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY unique_pos (server_name, world, x, y, z)
                )
            """);
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS akani_soul_collected (
                    player_uuid  VARCHAR(36) NOT NULL,
                    soul_id      INT         NOT NULL,
                    collected_at TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
                    PRIMARY KEY (player_uuid, soul_id),
                    FOREIGN KEY (soul_id) REFERENCES akani_soul_locations(id) ON DELETE CASCADE
                )
            """);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create tables", e);
        }
    }

    public CompletableFuture<Soul> registerSoul(String serverName, String world, int x, int y, int z, UUID placedBy) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "INSERT INTO akani_soul_locations (server_name, world, x, y, z, placed_by) VALUES (?, ?, ?, ?, ?, ?)",
                         Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, serverName);
                ps.setString(2, world);
                ps.setInt(3, x);
                ps.setInt(4, y);
                ps.setInt(5, z);
                ps.setString(6, placedBy.toString());
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        int id = rs.getInt(1);
                        return new Soul(id, serverName, world, x, y, z, placedBy.toString());
                    }
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return null;
        });
    }

    public CompletableFuture<Soul> getSoulById(int id) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT * FROM akani_soul_locations WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return mapSoul(rs);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return null;
        });
    }

    public CompletableFuture<Soul> getSoulAt(String serverName, String world, int x, int y, int z) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT * FROM akani_soul_locations WHERE server_name=? AND world=? AND x=? AND y=? AND z=?")) {
                ps.setString(1, serverName);
                ps.setString(2, world);
                ps.setInt(3, x);
                ps.setInt(4, y);
                ps.setInt(5, z);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return mapSoul(rs);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return null;
        });
    }

    public CompletableFuture<Void> deleteSoul(int id) {
        return CompletableFuture.runAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "DELETE FROM akani_soul_locations WHERE id = ?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Integer> countSoulsOnServer(String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT COUNT(*) FROM akani_soul_locations WHERE server_name = ?")) {
                ps.setString(1, serverName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return 0;
        });
    }

    public CompletableFuture<Boolean> hasCollected(UUID player, int soulId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT 1 FROM akani_soul_collected WHERE player_uuid=? AND soul_id=?")) {
                ps.setString(1, player.toString());
                ps.setInt(2, soulId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Void> collectSoul(UUID player, int soulId) {
        return CompletableFuture.runAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "INSERT IGNORE INTO akani_soul_collected (player_uuid, soul_id) VALUES (?, ?)")) {
                ps.setString(1, player.toString());
                ps.setInt(2, soulId);
                ps.executeUpdate();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }

    public CompletableFuture<Integer> countCollected(UUID player, String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement("""
                     SELECT COUNT(*) FROM akani_soul_collected sc
                     JOIN akani_soul_locations sl ON sc.soul_id = sl.id
                     WHERE sc.player_uuid = ? AND sl.server_name = ?
                 """)) {
                ps.setString(1, player.toString());
                ps.setString(2, serverName);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return 0;
        });
    }

    public CompletableFuture<Integer> countCollectedAll(UUID player) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT COUNT(*) FROM akani_soul_collected WHERE player_uuid = ?")) {
                ps.setString(1, player.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getInt(1);
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return 0;
        });
    }

    public CompletableFuture<List<Soul>> getSoulsOnServer(String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            List<Soul> souls = new ArrayList<>();
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT * FROM akani_soul_locations WHERE server_name = ? ORDER BY id ASC")) {
                ps.setString(1, serverName);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) souls.add(mapSoul(rs));
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return souls;
        });
    }

    public CompletableFuture<List<Integer>> getCollectedIds(UUID player, String serverName) {
        return CompletableFuture.supplyAsync(() -> {
            List<Integer> ids = new ArrayList<>();
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement("""
                     SELECT sc.soul_id FROM akani_soul_collected sc
                     JOIN akani_soul_locations sl ON sc.soul_id = sl.id
                     WHERE sc.player_uuid = ? AND sl.server_name = ?
                 """)) {
                ps.setString(1, player.toString());
                ps.setString(2, serverName);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) ids.add(rs.getInt("soul_id"));
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return ids;
        });
    }

    public CompletableFuture<Timestamp> getCollectedAt(UUID player, int soulId) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection con = db.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT collected_at FROM akani_soul_collected WHERE player_uuid=? AND soul_id=?")) {
                ps.setString(1, player.toString());
                ps.setInt(2, soulId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return rs.getTimestamp("collected_at");
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
            return null;
        });
    }

    private Soul mapSoul(ResultSet rs) throws SQLException {
        return new Soul(
                rs.getInt("id"),
                rs.getString("server_name"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"),
                rs.getString("placed_by")
        );
    }
}
