package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.features.misc.proxy.Proxy
import net.ccbluex.liquidbounce.features.misc.proxy.ProxyManager
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

class ScallyProxyManagerScreen(private val parent: Screen) : Screen(Text.literal("Scally Team Proxy Manager")) {
    private var proxyText = ""
    private var status = "SOCKS5 and HTTP proxies supported"
    private var scroll = 0

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        context.fill(0, 0, width, height, 0xD9081020.toInt())
        val panelWidth = minOf(460, width - 24)
        val left = (width - panelWidth) / 2
        context.fill(left - 2, 22, left + panelWidth + 2, height - 22, 0xFF5BC8F2.toInt())
        context.fill(left, 24, left + panelWidth, height - 24, 0xF00D1828.toInt())
        context.fill(left + 1, 25, left + panelWidth - 1, 62, 0xFF173149.toInt())
        context.drawText(textRenderer, Text.literal("SCALLY TEAM  /  PROXY MANAGER"), left + 16, 39, 0xFFF0FAFF.toInt(), false)
        val active = ProxyManager.currentProxy?.let { "${it.host}:${it.port}" } ?: "DIRECT"
        context.drawText(textRenderer, Text.literal("ACTIVE  •  $active"), left + 16, 76, 0xFF8FD9F5.toInt(), false)
        context.drawText(textRenderer, Text.literal("SAVED PROXIES"), left + 16, 98, 0xFF8FD9F5.toInt(), false)

        val proxies = ProxyManager.proxies
        val rowTop = 114
        val rowHeight = 28
        val visible = ((height - 260) / rowHeight).coerceAtLeast(1)
        scroll = scroll.coerceIn(0, (proxies.size - visible).coerceAtLeast(0))
        for (index in scroll until minOf(proxies.size, scroll + visible)) {
            val proxy = proxies[index]
            val y = rowTop + (index - scroll) * rowHeight
            val selected = ProxyManager.proxy == proxy
            context.fill(left + 14, y, left + panelWidth - 14, y + 23, if (selected) 0xAA245A79.toInt() else 0xAA16283A.toInt())
            context.drawText(textRenderer, Text.literal("${proxy.type ?: Proxy.Type.SOCKS5}  ${proxy.host}:${proxy.port}"), left + 24, y + 7, 0xFFEAF8FF.toInt(), false)
            context.drawText(textRenderer, Text.literal(if (selected) "ON" else "USE"), left + panelWidth - 54, y + 7, 0xFF8FD9F5.toInt(), false)
        }
        if (proxies.isEmpty()) context.drawText(textRenderer, Text.literal("No saved proxies"), left + 20, rowTop + 8, 0xFF9BB6C7.toInt(), false)

        val inputY = height - 126
        context.drawText(textRenderer, Text.literal("PROXY  •  host:port or socks5://host:port"), left + 16, inputY - 16, 0xFF8FD9F5.toInt(), false)
        context.fill(left + 14, inputY, left + panelWidth - 14, inputY + 25, 0xFF1B3043.toInt())
        context.drawText(textRenderer, Text.literal(proxyText + if (System.currentTimeMillis() / 500 % 2 == 0L) "_" else ""),
            left + 22, inputY + 8, 0xFFEAF8FF.toInt(), false)
        context.fill(left + 14, inputY + 34, left + 150, inputY + 61, 0xFF245A79.toInt())
        context.drawText(textRenderer, Text.literal("ADD + TEST"), left + 26, inputY + 43, 0xFFFFFFFF.toInt(), false)
        context.fill(left + panelWidth - 106, inputY + 34, left + panelWidth - 14, inputY + 61, 0xFF263B4C.toInt())
        context.drawText(textRenderer, Text.literal("BACK"), left + panelWidth - 82, inputY + 43, 0xFFEAF8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal(status.take(62)), left + 16, height - 58, 0xFFB8D7E8.toInt(), false)
        super.render(context, mouseX, mouseY, delta)
    }

    private fun addProxy() {
        runCatching { Proxy.parse(proxyText.trim()) }.onSuccess {
            status = "Testing ${it.host}:${it.port}..."
            ProxyManager.validateProxy(it)
        }.onFailure { status = "Invalid proxy: ${it.message ?: "bad format"}" }
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button)
        val panelWidth = minOf(460, width - 24)
        val left = (width - panelWidth) / 2
        val rowTop = 114
        val rowHeight = 28
        val visible = ((height - 260) / rowHeight).coerceAtLeast(1)
        val index = scroll + ((mouseY.toInt() - rowTop) / rowHeight)
        if (mouseX.toInt() in (left + 14)..(left + panelWidth - 14) && mouseY.toInt() in rowTop until rowTop + visible * rowHeight) {
            ProxyManager.proxies.getOrNull(index)?.let { ProxyManager.proxy = it; ConfigSystem.store(ProxyManager); status = "Proxy selected: ${it.host}:${it.port}" }
            return true
        }
        val inputY = height - 126
        if (mouseY.toInt() in (inputY + 34)..(inputY + 61)) {
            if (mouseX.toInt() in (left + 14)..(left + 150)) addProxy()
            else if (mouseX.toInt() in (left + panelWidth - 106)..(left + panelWidth - 14)) client?.setScreen(parent)
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (!Character.isISOControl(chr) && proxyText.length < 160) { proxyText += chr; return true }
        return super.charTyped(chr, modifiers)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        when (keyCode) {
            256 -> { client?.setScreen(parent); return true }
            259 -> { if (proxyText.isNotEmpty()) proxyText = proxyText.dropLast(1); return true }
            257 -> { addProxy(); return true }
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val visible = ((height - 260) / 28).coerceAtLeast(1)
        scroll = (scroll + if (verticalAmount < 0) 1 else -1).coerceIn(0, (ProxyManager.proxies.size - visible).coerceAtLeast(0))
        return true
    }

    override fun shouldPause() = false
}
