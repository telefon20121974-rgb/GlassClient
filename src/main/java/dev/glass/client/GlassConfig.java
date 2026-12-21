package dev.glass.client;

import net.minecraft.client.MinecraftClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream;
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;

/** Persists module toggles and named user profiles. */
public final class GlassConfig {
    private static final String FILE_NAME = "glassclient.properties";
    private static final ObjectMapper JSON = new ObjectMapper();

    private GlassConfig() {}

    public static void load() {
        loadFrom(configPath());
    }

    public static void save() {
        saveTo(configPath());
    }

    public static boolean saveProfile(String profileName) {
        Path path = profilePath(profileName);
        if (path == null) return false;
        try {
            Files.createDirectories(path.getParent());
            Map<String, Boolean> snapshot = new java.util.LinkedHashMap<>(GlassClient.MODULES);
            JSON.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), snapshot);
            return true;
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not export profile: " + exception.getMessage());
            return false;
        }
    }

    public static boolean loadProfile(String profileName) {
        Path path = profilePath(profileName);
        if (path == null || !Files.isRegularFile(path)) return false;
        try {
            Map<String, Boolean> values = JSON.readValue(path.toFile(),
                new TypeReference<Map<String, Boolean>>() {});
            values.forEach((name, enabled) -> {
                if (enabled != null && GlassClient.MODULES.containsKey(name)) {
                    GlassClient.MODULES.put(name, enabled);
                }
            });
            save();
            return true;
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not import profile: " + exception.getMessage());
            return false;
        }
    }


    public static boolean exportProfiles() {
        Path directory = profileDirectory();
        Path archive = directory.getParent().resolve("profiles-backup.zip");
        try {
            Files.createDirectories(directory);
            try (ZipArchiveOutputStream zip = new ZipArchiveOutputStream(Files.newOutputStream(archive));
                 Stream<Path> files = Files.list(directory)) {
                for (Path file : files.filter(path -> Files.isRegularFile(path) &&
                    path.getFileName().toString().matches("[A-Za-z0-9_-]{1,24}\\.json")).toList()) {
                    zip.putArchiveEntry(new ZipArchiveEntry(file.getFileName().toString()));
                    Files.copy(file, zip);
                    zip.closeArchiveEntry();
                }
                zip.finish();
            }
            return true;
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not export profiles: " + exception.getMessage());
            return false;
        }
    }

    public static boolean importProfiles() {
        Path directory = profileDirectory();
        Path archive = directory.getParent().resolve("profiles-backup.zip");
        if (!Files.isRegularFile(archive)) return false;
        try {
            Files.createDirectories(directory);
            long totalBytes = 0;
            byte[] buffer = new byte[8192];
            try (ZipArchiveInputStream zip = new ZipArchiveInputStream(Files.newInputStream(archive))) {
                ZipArchiveEntry entry;
                while ((entry = zip.getNextZipEntry()) != null) {
                    if (entry.isDirectory() ||
                        !entry.getName().matches("[A-Za-z0-9_-]{1,24}\\.json")) continue;
                    Path target = directory.resolve(entry.getName()).normalize();
                    if (!target.getParent().equals(directory.normalize())) continue;
                    try (OutputStream output = Files.newOutputStream(target)) {
                        int read;
                        long entryBytes = 0;
                        while ((read = zip.read(buffer)) != -1) {
                            entryBytes += read;
                            totalBytes += read;
                            if (entryBytes > 1_000_000 || totalBytes > 10_000_000) {
                                throw new IOException("Profile archive exceeds size limits");
                            }
                            output.write(buffer, 0, read);
                        }
                    }
                }
            }
            return true;
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not import profiles: " + exception.getMessage());
            return false;
        }
    }

    private static Path profileDirectory() {
        return MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config").resolve("glassclient").resolve("profiles");
    }

    private static void loadFrom(Path path) {
        if (!Files.isRegularFile(path)) return;
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
            for (String module : GlassClient.MODULES.keySet()) {
                String value = properties.getProperty("module." + module);
                if (value != null) {
                    GlassClient.MODULES.put(module, Boolean.parseBoolean(value));
                }
            }
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not load config: " + exception.getMessage());
        }
    }

    private static boolean saveTo(Path path) {
        Properties properties = new Properties();
        GlassClient.MODULES.forEach((name, enabled) ->
            properties.setProperty("module." + name, Boolean.toString(enabled)));

        try {
            Files.createDirectories(path.getParent());
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            try (OutputStream output = Files.newOutputStream(temporary)) {
                properties.store(output, "Glass Client settings");
            }
            try {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not save config: " + exception.getMessage());
            return false;
        }
    }

    private static Path profilePath(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,24}")) return null;
        return profileDirectory().resolve(name + ".json");
    }

    private static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config").resolve(FILE_NAME);
    }
}
