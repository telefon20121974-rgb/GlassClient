package dev.glass.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;

/**
 * Reversible client-side performance profile.
 * It only changes local video options and never sends modified gameplay packets.
 */
public final class GlassPerformance {
    private static boolean enabled;
    private static boolean captured;
    private static int enforcementTicks;
    private static int originalViewDistance;
    private static int originalSimulationDistance;
    private static int originalBiomeBlend;
    private static double originalEntityDistance;
    private static boolean originalVsync;
    private static boolean originalEntityShadows;
    private static boolean originalAmbientOcclusion;
    private static int originalMaxFps;
    private static int originalMipmapLevels;
    private static CloudRenderMode originalCloudMode;
    private static GraphicsMode originalGraphicsMode;
    private static ParticlesMode originalParticles;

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
        if (enabled && mc != null && mc.options != null && ++enforcementTicks % 20 == 0) {
            // Keep the selected low-load profile in place if another screen or mod changes it.
            if (mc.options.getViewDistance().getValue() > 6) mc.options.getViewDistance().setValue(6);
            if (mc.options.getSimulationDistance().getValue() > 4) mc.options.getSimulationDistance().setValue(4);
            if (mc.options.getBiomeBlendRadius().getValue() > 0) mc.options.getBiomeBlendRadius().setValue(0);
            if (mc.options.getEntityDistanceScaling().getValue() > 0.5) {
                mc.options.getEntityDistanceScaling().setValue(0.5);
            }
        }
    }

    private static void capture(MinecraftClient mc) {
        if (captured) return;
        originalViewDistance = mc.options.getViewDistance().getValue();
        originalSimulationDistance = mc.options.getSimulationDistance().getValue();
        originalBiomeBlend = mc.options.getBiomeBlendRadius().getValue();
        originalEntityDistance = mc.options.getEntityDistanceScaling().getValue();
        originalVsync = mc.options.getEnableVsync().getValue();
        originalEntityShadows = mc.options.getEntityShadows().getValue();
        originalAmbientOcclusion = mc.options.getAo().getValue();
        originalMaxFps = mc.options.getMaxFps().getValue();
        originalMipmapLevels = mc.options.getMipmapLevels().getValue();
        originalCloudMode = mc.options.getCloudRenderMode().getValue();
        originalGraphicsMode = mc.options.getGraphicsMode().getValue();
        originalParticles = mc.options.getParticles().getValue();
        captured = true;
    }

    private static void apply(MinecraftClient mc) {
        mc.options.getViewDistance().setValue(Math.min(originalViewDistance, 6));
        mc.options.getSimulationDistance().setValue(Math.min(originalSimulationDistance, 4));
        mc.options.getBiomeBlendRadius().setValue(0);
        mc.options.getEntityDistanceScaling().setValue(Math.min(originalEntityDistance, 0.5));
        mc.options.getEnableVsync().setValue(false);
        mc.options.getMaxFps().setValue(Math.max(originalMaxFps, 260));
        mc.options.getEntityShadows().setValue(false);
        mc.options.getAo().setValue(false);
        mc.options.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        mc.options.getParticles().setValue(ParticlesMode.MINIMAL);
        mc.options.getGraphicsMode().setValue(GraphicsMode.FAST);
        mc.options.getMipmapLevels().setValue(Math.min(originalMipmapLevels, 2));
    }

    private static void restore(MinecraftClient mc) {
        if (!captured) return;
        mc.options.getViewDistance().setValue(originalViewDistance);
        mc.options.getSimulationDistance().setValue(originalSimulationDistance);
        mc.options.getBiomeBlendRadius().setValue(originalBiomeBlend);
        mc.options.getEntityDistanceScaling().setValue(originalEntityDistance);
        mc.options.getEnableVsync().setValue(originalVsync);
        mc.options.getEntityShadows().setValue(originalEntityShadows);
        mc.options.getAo().setValue(originalAmbientOcclusion);
        mc.options.getMaxFps().setValue(originalMaxFps);
        mc.options.getMipmapLevels().setValue(originalMipmapLevels);
        mc.options.getCloudRenderMode().setValue(originalCloudMode);
        mc.options.getGraphicsMode().setValue(originalGraphicsMode);
        mc.options.getParticles().setValue(originalParticles);
        captured = false;
    }
}
