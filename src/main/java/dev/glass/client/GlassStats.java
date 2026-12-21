package dev.glass.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Persistent per-session statistics stored in a small local SQLite database. */
public final class GlassStats {
    private static Connection connection;
    private static long sessionId = -1;
    private static final long startedAt = System.currentTimeMillis();
    private static int ticks;
    private static int kills;
    private static int deaths;
    private static boolean deathCounted;
    private static LivingEntity trackedTarget;

    private GlassStats() {}

    public static void initialize() {
        try {
            Path database = MinecraftClient.getInstance().runDirectory.toPath()
                .resolve("config").resolve("glassclient").resolve("stats.db");
            Files.createDirectories(database.getParent());
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + database);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        started_at INTEGER NOT NULL,
                        ended_at INTEGER,
                        playtime_seconds INTEGER NOT NULL DEFAULT 0,
                        kills INTEGER NOT NULL DEFAULT 0,
                        deaths INTEGER NOT NULL DEFAULT 0
                    )
                    """);
            }
            try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO sessions(started_at) VALUES(?)")) {
                insert.setLong(1, startedAt);
                insert.executeUpdate();
            }
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery("SELECT last_insert_rowid()")) {
                if (result.next()) sessionId = result.getLong(1);
            }
        } catch (Exception exception) {
            System.err.println("[Glass Client] Statistics database unavailable: " + exception.getMessage());
            connection = null;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (mc.player.getHealth() <= 0.0F) {
            if (!deathCounted) {
                deaths++;
                deathCounted = true;
            }
        } else {
            deathCounted = false;
        }

        if (trackedTarget != null && !trackedTarget.isAlive()) {
            kills++;
            trackedTarget = null;
        }
        if (GlassClient.currentTarget != null && GlassClient.currentTarget.isAlive()) {
            trackedTarget = GlassClient.currentTarget;
        }

        if (++ticks % 200 == 0) persist(false);
    }

    public static int getKills() { return kills; }
    public static int getDeaths() { return deaths; }
    public static long getPlaytimeSeconds() {
        return Math.max(0, (System.currentTimeMillis() - startedAt) / 1000L);
    }

    public static List<SessionSummary> getRecentSessions() {
        List<SessionSummary> sessions = new ArrayList<>();
        if (connection != null) {
            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(
                     "SELECT started_at, playtime_seconds, kills, deaths FROM sessions ORDER BY id DESC LIMIT 8")) {
                while (result.next()) {
                    sessions.add(new SessionSummary(result.getLong(1), result.getLong(2),
                        result.getInt(3), result.getInt(4)));
                }
            } catch (Exception exception) {
                System.err.println("[Glass Client] Could not read session history: " + exception.getMessage());
            }
        }
        if (sessions.isEmpty()) {
            sessions.add(new SessionSummary(startedAt, getPlaytimeSeconds(), kills, deaths));
        }
        return sessions;
    }

    public record SessionSummary(long startedAt, long playtimeSeconds, int kills, int deaths) {}

    private static void persist(boolean ending) {
        if (connection == null || sessionId < 0) return;
        try (PreparedStatement update = connection.prepareStatement(
            "UPDATE sessions SET ended_at=?, playtime_seconds=?, kills=?, deaths=? WHERE id=?")) {
            update.setObject(1, ending ? System.currentTimeMillis() : null);
            update.setLong(2, getPlaytimeSeconds());
            update.setInt(3, kills);
            update.setInt(4, deaths);
            update.setLong(5, sessionId);
            update.executeUpdate();
        } catch (Exception exception) {
            System.err.println("[Glass Client] Could not update statistics: " + exception.getMessage());
        }
    }

    public static void close() {
        if (connection == null) return;
        persist(true);
        try {
            connection.close();
        } catch (Exception exception) {
            System.err.println("[Glass Client] Could not close statistics database: " + exception.getMessage());
        } finally {
            connection = null;
        }
    }
}
