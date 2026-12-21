/*
 * ScallyClient native UI customization.
 * Based on LiquidBounce 0.35.2; distributed under GPL-3.0-or-later.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.utils.client.inGame
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text
import org.lwjgl.glfw.GLFW

/**
 * Native Minecraft ClickGUI entry point. No browser, CEF, or WebView is used.
 */
object ModuleClickGui : ClientModule(
    "ScallyGUI",
    Category.RENDER,
    bind = GLFW.GLFW_KEY_RIGHT_SHIFT,
    disableActivation = true
 ) {
    // Compatibility hooks used by LiquidBounce subsystems removed with the browser GUI.
    val isInSearchBar: Boolean
        get() = false

    fun reload(restart: Boolean = false) = Unit

    class ClickScreen : Screen(Text.literal("ScallyClient"))

    override fun onEnabled() {
        if (inGame) {
            mc.setScreen(ScallyClickGuiScreen())
        }
        super.onEnabled()
    }
}
