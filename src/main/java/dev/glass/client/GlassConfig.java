package dev.glass.client;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persists module toggles between game launches. */
public final class GlassConfig {
    private static final String FILE_NAME = "glassclient.properties";

    private GlassConfig() {}

    public static void load() {
        Path path = configPath();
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

    public static void save() {
        Path path = configPath();
        Properties properties = new Properties();
        GlassClient.MODULES.forEach((name, enabled) ->
            properties.setProperty("module." + name, Boolean.toString(enabled)));

        try {
            Files.createDirectories(path.getParent());
            try (OutputStream output = Files.newOutputStream(path)) {
                properties.store(output, "Glass Client settings");
            }
        } catch (IOException exception) {
            System.err.println("[Glass Client] Could not save config: " + exception.getMessage());
        }
    }

    private static Path configPath() {
        return MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config")
            .resolve(FILE_NAME);
    }
}
