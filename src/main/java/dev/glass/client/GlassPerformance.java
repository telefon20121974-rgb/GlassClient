package dev.glass.client;

import net.minecraft.client.MinecraftClient;

/**
 * Reversible client-side performance profile.
 * It only changes local video options and never sends modified gameplay packets.
 */
public final class GlassPerformance {
    private static boolean enabled;
    private static boolean captured;
    private static int originalViewDistance;
    private static int originalSimulationDistance;
    private static int originalBiomeBlend;
    private static double originalEntityDistance;

    private GlassPerformance() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        if (enabled == value) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null) {
            enabled = value;
            return;
        }

        if (value) {
            capture(mc);
            apply(mc);
        } else {
            restore(mc);
        }
        enabled = value;
    }

    public static void tick(MinecraftClient mc) {
        if (enabled && mc != null && mc.options != null) {
            // Keep the selected low-load profile in place if another screen or mod changes it.
            if (mc.options.getViewDistance().getValue() > 8) mc.options.getViewDistance().setValue(8);
            if (mc.options.getSimulationDistance().getValue() > 5) mc.options.getSimulationDistance().setValue(5);
            if (mc.options.getBiomeBlendRadius().getValue() > 0) mc.options.getBiomeBlendRadius().setValue(0);
            if (mc.options.getEntityDistanceScaling().getValue() > 0.75) {
                mc.options.getEntityDistanceScaling().setValue(0.75);
            }
        }
    }

    private static void capture(MinecraftClient mc) {
        if (captured) return;
        originalViewDistance = mc.options.getViewDistance().getValue();
        originalSimulationDistance = mc.options.getSimulationDistance().getValue();
        originalBiomeBlend = mc.options.getBiomeBlendRadius().getValue();
        originalEntityDistance = mc.options.getEntityDistanceScaling().getValue();
        captured = true;
    }

    private static void apply(MinecraftClient mc) {
        mc.options.getViewDistance().setValue(Math.min(originalViewDistance, 8));
        mc.options.getSimulationDistance().setValue(Math.min(originalSimulationDistance, 5));
        mc.options.getBiomeBlendRadius().setValue(0);
        mc.options.getEntityDistanceScaling().setValue(Math.min(originalEntityDistance, 0.75));
    }

    private static void restore(MinecraftClient mc) {
        if (!captured) return;
        mc.options.getViewDistance().setValue(originalViewDistance);
        mc.options.getSimulationDistance().setValue(originalSimulationDistance);
        mc.options.getBiomeBlendRadius().setValue(originalBiomeBlend);
        mc.options.getEntityDistanceScaling().setValue(originalEntityDistance);
        captured = false;
    }
}
