package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.features.account.AccountManager
import net.ccbluex.liquidbounce.utils.client.browseUrl
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

class ScallyAccountSwitcherScreen(private val parent: Screen) : Screen(Text.literal("Scally Team Accounts")) {
    private var username = ""
    private var status = "Select an account to switch instantly"
    private var scroll = 0

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        context.fill(0, 0, width, height, 0xD9081020.toInt())
        val panelWidth = minOf(440, width - 24)
        val left = (width - panelWidth) / 2
        context.fill(left - 2, 22, left + panelWidth + 2, height - 22, 0xFF5BC8F2.toInt())
        context.fill(left, 24, left + panelWidth, height - 24, 0xF00D1828.toInt())
        context.fill(left + 1, 25, left + panelWidth - 1, 62, 0xFF173149.toInt())
        context.drawText(textRenderer, Text.literal("SCALLY TEAM  /  ACCOUNT SWITCHER"), left + 16, 39, 0xFFF0FAFF.toInt(), false)
        context.drawText(textRenderer, Text.literal("CURRENT  •  " + (client?.session?.username ?: "Unknown")), left + 16, 76, 0xFF8FD9F5.toInt(), false)
        context.drawText(textRenderer, Text.literal("SAVED ACCOUNTS"), left + 16, 98, 0xFF8FD9F5.toInt(), false)

        val accounts = AccountManager.accounts
        val rowTop = 114
        val rowHeight = 28
        val visible = ((height - 270) / rowHeight).coerceAtLeast(1)
        scroll = scroll.coerceIn(0, (accounts.size - visible).coerceAtLeast(0))
        for (index in scroll until minOf(accounts.size, scroll + visible)) {
            val account = accounts[index]
            val name = account.profile?.username ?: "Unknown account"
            val y = rowTop + (index - scroll) * rowHeight
            context.fill(left + 14, y, left + panelWidth - 14, y + 23, if (mouseY in y..(y + 23)) 0xAA245A79.toInt() else 0xAA16283A.toInt())
            context.drawText(textRenderer, Text.literal(name), left + 24, y + 7, 0xFFEAF8FF.toInt(), false)
            context.drawText(textRenderer, Text.literal("LOGIN"), left + panelWidth - 62, y + 7, 0xFF8FD9F5.toInt(), false)
        }
        if (accounts.isEmpty()) context.drawText(textRenderer, Text.literal("No saved accounts"), left + 20, rowTop + 8, 0xFF9BB6C7.toInt(), false)

        val inputY = height - 132
        context.drawText(textRenderer, Text.literal("OFFLINE USERNAME"), left + 16, inputY - 16, 0xFF8FD9F5.toInt(), false)
        context.fill(left + 14, inputY, left + panelWidth - 14, inputY + 25, 0xFF1B3043.toInt())
        context.drawText(textRenderer, Text.literal(username + if (System.currentTimeMillis() / 500 % 2 == 0L) "_" else ""),
            left + 22, inputY + 8, 0xFFEAF8FF.toInt(), false)
        context.fill(left + 14, inputY + 34, left + 150, inputY + 61, 0xFF245A79.toInt())
        context.drawText(textRenderer, Text.literal("ADD + LOGIN"), left + 26, inputY + 43, 0xFFFFFFFF.toInt(), false)
        context.fill(left + 158, inputY + 34, left + 310, inputY + 61, 0xFF245A79.toInt())
        context.drawText(textRenderer, Text.literal("MICROSOFT"), left + 190, inputY + 43, 0xFFFFFFFF.toInt(), false)
        context.fill(left + panelWidth - 106, inputY + 34, left + panelWidth - 14, inputY + 61, 0xFF263B4C.toInt())
        context.drawText(textRenderer, Text.literal("BACK"), left + panelWidth - 82, inputY + 43, 0xFFEAF8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal(status.take(60)), left + 16, height - 58, 0xFFB8D7E8.toInt(), false)
        super.render(context, mouseX, mouseY, delta)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button)
        val panelWidth = minOf(440, width - 24)
        val left = (width - panelWidth) / 2
        val rowTop = 114
        val rowHeight = 28
        val visible = ((height - 270) / rowHeight).coerceAtLeast(1)
        val index = scroll + ((mouseY.toInt() - rowTop) / rowHeight)
        if (mouseX.toInt() in (left + 14)..(left + panelWidth - 14) && mouseY.toInt() in rowTop until rowTop + visible * rowHeight) {
            if (index in AccountManager.accounts.indices) {
                AccountManager.loginAccount(index)
                status = "Switching account: " + (AccountManager.accounts[index].profile?.username ?: "Unknown")
            }
            return true
        }
        val inputY = height - 132
        if (mouseY.toInt() in (inputY + 34)..(inputY + 61)) {
            if (mouseX.toInt() in (left + 14)..(left + 150)) {
                if (username.isBlank()) status = "Enter a username first" else {
                    AccountManager.newCrackedAccount(username.trim())
                    AccountManager.loginCrackedAccount(username.trim())
                    status = "Added and logged in: ${username.trim()}"
                }
                return true
            }
            if (mouseX.toInt() in (left + 158)..(left + 310)) {
                AccountManager.newMicrosoftAccount { url ->
                    browseUrl(url)
                    status = "Finish Microsoft sign-in in your browser"
                }
                status = "Starting Microsoft sign-in..."
                return true
            }
            if (mouseX.toInt() in (left + panelWidth - 106)..(left + panelWidth - 14)) {
                client?.setScreen(parent)
                return true
            }
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (!Character.isISOControl(chr) && username.length < 16) { username += chr; return true }
        return super.charTyped(chr, modifiers)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        when (keyCode) {
            256 -> { client?.setScreen(parent); return true }
            259 -> { if (username.isNotEmpty()) username = username.dropLast(1); return true }
            257 -> {
                if (username.isNotBlank()) {
                    AccountManager.newCrackedAccount(username.trim())
                    AccountManager.loginCrackedAccount(username.trim())
                    status = "Added and logged in: ${username.trim()}"
                }
                return true
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val visible = ((height - 270) / 28).coerceAtLeast(1)
        scroll = (scroll + if (verticalAmount < 0) 1 else -1).coerceIn(0, (AccountManager.accounts.size - visible).coerceAtLeast(0))
        return true
    }

    override fun shouldPause() = false
}
