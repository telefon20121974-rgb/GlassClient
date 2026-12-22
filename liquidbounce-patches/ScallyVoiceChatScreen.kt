package net.ccbluex.liquidbounce.features.module.modules.render

import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

class ScallyVoiceChatScreen(private val parent: Screen) : Screen(Text.literal("Scally Voice Chat")) {
    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        context.fill(0, 0, width, height, 0xD9081020.toInt())
        val panelWidth = minOf(420, width - 24)
        val left = (width - panelWidth) / 2
        context.fill(left - 2, 34, left + panelWidth + 2, height - 34, 0xFF5BC8F2.toInt())
        context.fill(left, 36, left + panelWidth, height - 36, 0xF00D1828.toInt())
        context.fill(left + 1, 37, left + panelWidth - 1, 76, 0xFF173149.toInt())
        context.drawText(textRenderer, Text.literal("SCALLY TEAM  /  VOICE CHAT"), left + 16, 52, 0xFFF0FAFF.toInt(), false)

        val installed = FabricLoader.getInstance().isModLoaded("voicechat")
        context.fill(left + 16, 96, left + panelWidth - 16, 128, if (installed) 0xAA174A43.toInt() else 0xAA4B3030.toInt())
        context.drawText(textRenderer, Text.literal(if (installed) "SIMPLE VOICE CHAT  •  BUNDLED & LOADED" else "SIMPLE VOICE CHAT  •  NOT LOADED"),
            left + 26, 108, if (installed) 0xFF9FF0D0.toInt() else 0xFFFFC5B8.toInt(), false)
        context.drawText(textRenderer, Text.literal("Official Simple Voice Chat is bundled inside ScallyClient as a nested Fabric mod."),
            left + 16, 150, 0xFFD8EAF5.toInt(), false)
        context.drawText(textRenderer, Text.literal("No separate client-side mod installation is needed."),
            left + 16, 168, 0xFF9BB6C7.toInt(), false)
        context.drawText(textRenderer, Text.literal("The server must also run a compatible Simple Voice Chat server mod/plugin."),
            left + 16, 186, 0xFF9BB6C7.toInt(), false)

        context.fill(left + panelWidth - 106, height - 82, left + panelWidth - 16, height - 52, 0xFF245A79.toInt())
        context.drawText(textRenderer, Text.literal("BACK"), left + panelWidth - 80, height - 72, 0xFFFFFFFF.toInt(), false)
        super.render(context, mouseX, mouseY, delta)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button == 0) {
            val panelWidth = minOf(420, width - 24)
            val left = (width - panelWidth) / 2
            if (mouseX.toInt() in (left + panelWidth - 106)..(left + panelWidth - 16) &&
                mouseY.toInt() in (height - 82)..(height - 52)) {
                client?.setScreen(parent)
                return true
            }
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (keyCode == 256) { client?.setScreen(parent); return true }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun shouldPause() = false
}
