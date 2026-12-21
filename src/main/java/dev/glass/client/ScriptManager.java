package dev.glass.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Value;
import org.graalvm.polyglot.proxy.ProxyExecutable;
import org.graalvm.polyglot.proxy.ProxyObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Embedded JavaScript runner. Scripts receive only the small Glass API exposed
 * through guest proxy objects; Java host classes and host access stay disabled.
 */
public final class ScriptManager {
    private static final List<LoadedScript> LOADED = new ArrayList<>();

    private ScriptManager() {}

    public static void loadAll() {
        unloadAll();
        Path directory = MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config").resolve("glassclient").resolve("scripts");
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            log("Cannot create scripts directory: " + exception.getMessage());
            return;
        }

        try (Stream<Path> files = Files.list(directory)) {
            files.filter(path -> Files.isRegularFile(path) &&
                    path.getFileName().toString().toLowerCase().endsWith(".js"))
                .sorted()
                .forEach(ScriptManager::loadFile);
        } catch (IOException exception) {
            log("Cannot scan scripts directory: " + exception.getMessage());
        }
    }

    private static void loadFile(Path file) {
        Context context = null;
        try {
            String source = Files.readString(file);
            List<Value> tickCallbacks = new ArrayList<>();
            context = Context.newBuilder("js")
                .allowHostAccess(HostAccess.NONE)
                .allowHostClassLookup(className -> false)
                .allowCreateThread(false)
                .allowNativeAccess(false)
                .build();

            Map<String, Object> api = new HashMap<>();
            api.put("log", (ProxyExecutable) args -> {
                if (args.length > 0) log("[" + file.getFileName() + "] " + safeString(args[0]));
                return null;
            });
            api.put("onTick", (ProxyExecutable) args -> {
                if (args.length > 0 && args[0].canExecute()) tickCallbacks.add(args[0]);
                return null;
            });
            api.put("toggleModule", (ProxyExecutable) args -> {
                if (args.length == 0) return false;
                String name = safeString(args[0]);
                if (!GlassClient.MODULES.containsKey(name)) return false;
                GlassClient.toggle(name);
                return GlassClient.enabled(name);
            });
            api.put("isEnabled", (ProxyExecutable) args -> {
                if (args.length == 0) return false;
                return GlassClient.enabled(safeString(args[0]));
            });
            api.put("getFps", (ProxyExecutable) args ->
                MinecraftClient.getInstance().getCurrentFps());
            api.put("getPosition", (ProxyExecutable) args -> {
                var player = MinecraftClient.getInstance().player;
                if (player == null) return null;
                Map<String, Object> position = new HashMap<>();
                position.put("x", player.getX());
                position.put("y", player.getY());
                position.put("z", player.getZ());
                return ProxyObject.fromMap(position);
            });
            api.put("notify", (ProxyExecutable) args -> {
                var player = MinecraftClient.getInstance().player;
                if (player != null && args.length > 0) {
                    player.sendMessage(Text.literal("§b[Glass] §f" + safeString(args[0])), false);
                }
                return null;
            });
            context.getBindings("js").putMember("glass", ProxyObject.fromMap(api));
            context.eval("js", source);
            LOADED.add(new LoadedScript(file.getFileName().toString(), context, tickCallbacks));
            log("Loaded script: " + file.getFileName());
        } catch (Exception exception) {
            if (context != null) context.close();
            log("Script failed (" + file.getFileName() + "): " + exception.getMessage());
        }
    }

    public static void tick() {
        for (LoadedScript script : LOADED) {
            for (Value callback : script.tickCallbacks()) {
                try {
                    callback.executeVoid();
                } catch (Exception exception) {
                    log("Tick error in " + script.name() + ": " + exception.getMessage());
                    script.tickCallbacks().clear();
                    break;
                }
            }
        }
    }

    public static void unloadAll() {
        for (LoadedScript script : LOADED) {
            try {
                script.context().close();
            } catch (Exception ignored) {
                // A failed script must not prevent the remaining scripts from unloading.
            }
        }
        LOADED.clear();
    }

    public static int loadedCount() {
        return LOADED.size();
    }

    private static String safeString(Value value) {
        try {
            return value.isString() ? value.asString() : value.toString();
        } catch (Exception ignored) {
            return "";
        }
    }

    private static void log(String message) {
        System.out.println("[Glass Client] " + message);
    }

    private record LoadedScript(String name, Context context, List<Value> tickCallbacks) {}
}
