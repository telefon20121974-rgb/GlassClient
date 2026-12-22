/*
 * ScallyClient profile manager.
 * Profiles are ZIP snapshots of LiquidBounce's real ConfigSystem roots.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.ConfigSystem
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text
import java.io.File

class ScallyProfileScreen(private val parent: Screen? = null) : Screen(Text.literal("ScallyClient Profiles")) {
    private var profileName = "MyProfile"
    private var selectedProfile: String? = null
    private var status = "Profiles are stored locally in ScallyClient/backups"
    private var scroll = 0

    private fun profiles(): List<String> = ConfigSystem.backupFolder.listFiles()
        ?.filter { it.isFile && it.extension.equals("zip", true) }
        ?.map { it.nameWithoutExtension }
        ?.sortedBy { it.lowercase() }
        ?: emptyList()

    private fun safeName(): String = profileName
        .replace(Regex("[^A-Za-z0-9 _-]"), "")
        .trim()
        .take(32)

    private fun saveProfile() {
        val name = safeName()
        if (name.isBlank()) {
            status = "Enter a profile name first"
            return
        }
        runCatching {
            ConfigSystem.storeAll()
            File(ConfigSystem.backupFolder, "$name.zip").delete()
            ConfigSystem.backup(name)
            selectedProfile = name
            status = "Saved profile: $name"
        }.onFailure { status = "Save failed: ${it.message ?: "unknown error"}" }
    }

    private fun loadProfile() {
        val name = selectedProfile ?: run { status = "Select a profile first"; return }
        runCatching {
            ConfigSystem.restore(name)
            status = "Loaded profile: $name"
        }.onFailure { status = "Load failed: ${it.message ?: "unknown error"}" }
    }

    private fun deleteProfile() {
        val name = selectedProfile ?: run { status = "Select a profile first"; return }
        val deleted = File(ConfigSystem.backupFolder, "$name.zip").delete()
        if (deleted) {
            selectedProfile = null
            status = "Deleted profile: $name"
        } else status = "Could not delete profile"
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        context.fill(0, 0, width, height, 0xD9060614.toInt())
        val panelWidth = minOf(560, width - 24)
        val left = (width - panelWidth) / 2
        context.fill(left - 2, 22, left + panelWidth + 2, height - 22, 0xFF8B45F5.toInt())
        context.fill(left, 24, left + panelWidth, height - 24, 0xF0100C24.toInt())
        context.fill(left + 1, 25, left + panelWidth - 1, 66, 0xFF1A1230.toInt())
        context.drawText(textRenderer, Text.literal("SCALLYCLIENT  /  PROFILE MANAGER"), left + 18, 39, 0xFFF4E8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("PROFILE NAME"), left + 18, 82, 0xFFC58BFF.toInt(), false)
        context.fill(left + 18, 96, left + panelWidth - 18, 122, 0xFF2A1D3C.toInt())
        context.drawText(textRenderer, Text.literal(profileName + (if (System.currentTimeMillis() / 500 % 2 == 0L) "_" else "")),
            left + 27, 105, 0xFFF1E7FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("SAVED PROFILES"), left + 18, 139, 0xFFC58BFF.toInt(), false)

        val entries = profiles()
        val rowTop = 155
        val rowHeight = 28
        val visible = ((height - 270) / rowHeight).coerceAtLeast(1)
        scroll = scroll.coerceIn(0, (entries.size - visible).coerceAtLeast(0))
        for (index in scroll until minOf(entries.size, scroll + visible)) {
            val y = rowTop + (index - scroll) * rowHeight
            val name = entries[index]
            val active = selectedProfile == name
            context.fill(left + 18, y, left + panelWidth - 18, y + 23,
                if (active) 0xFF563078.toInt() else 0xAA241A35.toInt())
            context.drawText(textRenderer, Text.literal(name), left + 28, y + 7,
                if (active) 0xFFFFFFFF.toInt() else 0xFFDCC8F0.toInt(), false)
            context.drawText(textRenderer, Text.literal("ZIP"), left + panelWidth - 48, y + 7, 0xFF9A83B7.toInt(), false)
        }
        if (entries.isEmpty()) context.drawText(textRenderer, Text.literal("No saved profiles yet"), left + 28, rowTop + 8, 0xFF9A83B7.toInt(), false)

        val buttonY = height - 104
        val buttons = listOf("SAVE" to 0, "LOAD" to 1, "DELETE" to 2, "BACK" to 3)
        buttons.forEach { (label, index) ->
            val x = left + 18 + index * ((panelWidth - 36) / 4)
            val buttonWidth = (panelWidth - 44) / 4
            val enabled = when (index) {
                1, 2 -> selectedProfile != null
                else -> true
            }
            context.fill(x, buttonY, x + buttonWidth - 6, buttonY + 28,
                if (enabled) 0xFF49305F.toInt() else 0xFF292332.toInt())
            context.drawText(textRenderer, Text.literal(label), x + 12, buttonY + 9,
                if (enabled) 0xFFF1E7FF.toInt() else 0xFF796D83.toInt(), false)
        }
        context.drawText(textRenderer, Text.literal(status.take(72)), left + 18, height - 62, 0xFFBCA8D2.toInt(), false)
        context.drawText(textRenderer, Text.literal("ENTER TEXT  •  CLICK A PROFILE  •  ESC TO RETURN"),
            left + 18, height - 43, 0xFF8F7BA8.toInt(), false)
        super.render(context, mouseX, mouseY, delta)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button)
        val panelWidth = minOf(560, width - 24)
        val left = (width - panelWidth) / 2
        val x = mouseX.toInt()
        val y = mouseY.toInt()
        val rowTop = 155
        val rowHeight = 28
        val visible = ((height - 270) / rowHeight).coerceAtLeast(1)
        val entries = profiles()
        if (x in (left + 18)..(left + panelWidth - 18) && y >= rowTop && y < rowTop + visible * rowHeight) {
            val index = scroll + (y - rowTop) / rowHeight
            entries.getOrNull(index)?.let { selectedProfile = it; profileName = it }
            return true
        }
        val buttonY = height - 104
        if (y in buttonY..(buttonY + 28)) {
            val buttonWidth = (panelWidth - 44) / 4
            val index = ((x - (left + 18)) / (buttonWidth + 2)).coerceIn(0, 3)
            when (index) {
                0 -> saveProfile()
                1 -> loadProfile()
                2 -> deleteProfile()
                3 -> client?.setScreen(parent ?: ScallyClickGuiScreen())
            }
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (!Character.isISOControl(chr) && profileName.length < 32) {
            profileName += chr
            return true
        }
        return super.charTyped(chr, modifiers)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        when (keyCode) {
            256 -> { client?.setScreen(parent ?: ScallyClickGuiScreen()); return true }
            259 -> { if (profileName.isNotEmpty()) profileName = profileName.dropLast(1); return true }
            257 -> { saveProfile(); return true }
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val count = profiles().size
        val visible = ((height - 270) / 28).coerceAtLeast(1)
        scroll = (scroll + if (verticalAmount < 0) 1 else -1).coerceIn(0, (count - visible).coerceAtLeast(0))
        return true
    }

    override fun shouldPause() = false
}
