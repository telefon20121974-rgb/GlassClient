/*
 * ScallyClient in-game performance preset.
 * Applies real Minecraft 1.21.8 GameOptions and restores the exact previous values.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.minecraft.client.MinecraftClient
import net.minecraft.client.option.CloudRenderMode
import net.minecraft.client.option.GraphicsMode
import net.minecraft.particle.ParticlesMode

object ScallyPerformanceMode {
    private data class Snapshot(
        val graphics: GraphicsMode,
        val clouds: CloudRenderMode,
        val particles: ParticlesMode,
        val shadows: Boolean,
        val ambientOcclusion: Boolean,
        val viewDistance: Int,
        val simulationDistance: Int,
        val entityDistance: Double
    )

    var enabled: Boolean = false
        private set
    private var snapshot: Snapshot? = null

    fun toggle(): Boolean {
        if (enabled) {
            disable()
        } else {
            enable()
        }
        return enabled
    }

    fun enable() {
        if (enabled) return
        val options = MinecraftClient.getInstance().options
        snapshot = Snapshot(
            options.graphicsMode.value,
            options.cloudRenderMode.value,
            options.particles.value,
            options.entityShadows.value,
            options.ao.value,
            options.viewDistance.value,
            options.simulationDistance.value,
            options.entityDistanceScaling.value
        )
        options.graphicsMode.setValue(GraphicsMode.FAST)
        options.cloudRenderMode.setValue(CloudRenderMode.OFF)
        options.particles.setValue(ParticlesMode.MINIMAL)
        options.entityShadows.setValue(false)
        options.ao.setValue(false)
        options.viewDistance.setValue(minOf(options.viewDistance.value, 8))
        options.simulationDistance.setValue(minOf(options.simulationDistance.value, 5))
        options.entityDistanceScaling.setValue(minOf(options.entityDistanceScaling.value, 0.75))
        enabled = true
        options.write()
    }

    fun disable() {
        if (!enabled) return
        val options = MinecraftClient.getInstance().options
        snapshot?.let { old ->
            options.graphicsMode.setValue(old.graphics)
            options.cloudRenderMode.setValue(old.clouds)
            options.particles.setValue(old.particles)
            options.entityShadows.setValue(old.shadows)
            options.ao.setValue(old.ambientOcclusion)
            options.viewDistance.setValue(old.viewDistance)
            options.simulationDistance.setValue(old.simulationDistance)
            options.entityDistanceScaling.setValue(old.entityDistance)
        }
        snapshot = null
        enabled = false
        options.write()
    }
}
