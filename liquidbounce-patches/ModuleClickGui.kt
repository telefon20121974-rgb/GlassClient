/*
 * ScallyClient native UI customization.
 * Based on LiquidBounce 0.35.2; distributed under GPL-3.0-or-later.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.utils.client.inGame
import org.lwjgl.glfw.GLFW

/**
 * Native Minecraft ClickGUI entry point. No browser, CEF, or WebView is used.
 */
object ModuleScallyGui : ClientModule(
    "ScallyGUI",
    Category.RENDER,
    bind = GLFW.GLFW_KEY_RIGHT_SHIFT,
    disableActivation = true
) {
    private val scale by float("Scale", 1f, 0.75f..1.5f)

    override fun onEnabled() {
        if (inGame) {
            mc.setScreen(ScallyClickGuiScreen())
        }
        super.onEnabled()
    }
}
