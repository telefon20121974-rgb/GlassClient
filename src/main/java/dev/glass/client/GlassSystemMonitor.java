package dev.glass.client;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;

/** Lightweight sampled system telemetry for the optional System HUD. */
public final class GlassSystemMonitor {
    private static CentralProcessor processor;
    private static GlobalMemory memory;
    private static long[] previousCpuTicks;
    private static double cpuLoad;
    private static long usedMemory;
    private static long totalMemory;
    private static String hudText = "CPU --  RAM --/-- MB";
    private static int tickCounter;
    private static boolean initialized;

    private GlassSystemMonitor() {}

    public static void initialize() {
        if (initialized) return;
        initialized = true;
        try {
            SystemInfo system = new SystemInfo();
            processor = system.getHardware().getProcessor();
            memory = system.getHardware().getMemory();
            previousCpuTicks = processor.getSystemCpuLoadTicks();
            sampleMemory();
        } catch (Throwable throwable) {
            processor = null;
            memory = null;
            System.err.println("[Glass Client] System monitor unavailable: " + throwable.getMessage());
        }
    }

    public static void tick() {
        if (processor == null || memory == null || ++tickCounter % 20 != 0) return;
        try {
            cpuLoad = Math.max(0.0, processor.getSystemCpuLoadBetweenTicks(previousCpuTicks));
            previousCpuTicks = processor.getSystemCpuLoadTicks();
            sampleMemory();
        } catch (Throwable throwable) {
            // Keep the last valid sample; telemetry must never interrupt the game loop.
        }
    }

    private static void sampleMemory() {
        totalMemory = memory.getTotal();
        usedMemory = Math.max(0, totalMemory - memory.getAvailable());
        hudText = String.format(java.util.Locale.ROOT, "CPU %.0f%%  RAM %d/%d MB",
            cpuLoad * 100.0, usedMemory / (1024L * 1024L), totalMemory / (1024L * 1024L));
    }

    public static double getCpuPercent() { return cpuLoad * 100.0; }
    public static long getUsedMemory() { return usedMemory; }
    public static long getTotalMemory() { return totalMemory; }
    public static boolean isInitialized() { return initialized; }
    public static String getHudText() { return hudText; }
    public static boolean isAvailable() { return processor != null && memory != null; }
}
