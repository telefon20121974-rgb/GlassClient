/*
 * ScallyClient native UI customization.
 * Based on LiquidBounce 0.35.2; distributed under GPL-3.0-or-later.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.nesting.Configurable
import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

/**
 * ScallyClient's native ClickGUI. Uses Minecraft rendering only; no browser runtime.
 */
class ScallyClickGuiScreen : Screen(Text.literal("ScallyClient")) {
    private var category = Category.COMBAT
    private var selectedModule: ClientModule? = null
    private var categoryModules: List<ClientModule> = modulesFor(category)
    private var moduleScroll = 0
    private var settingScroll = 0
    private var settings: List<Value<*>> = emptyList()

    private val panelWidth = 1000
    private val panelHeight = 600
    private val rowHeight = 36

    private fun fill(context: DrawContext, x1: Int, y1: Int, x2: Int, y2: Int, color: Int) {
        context.fill(x1, y1, x2, y2, color)
    }

    private fun panel(context: DrawContext, x: Int, y: Int, w: Int, h: Int, color: Int, edge: Int) {
        fill(context, x, y, x + w, y + h, edge)
        fill(context, x + 1, y + 1, x + w - 1, y + h - 1, color)
        fill(context, x + 8, y + 1, x + w - 8, y + 2, 0x287DDCFF)
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        val w = minOf(panelWidth, width - 24)
        val h = minOf(panelHeight, height - 24)
        val left = (width - w) / 2
        val top = (height - h) / 2
        val scale = w / panelWidth.toFloat()
        val railEnd = left + (130 * scale).toInt()
        val listStart = left + (140 * scale).toInt()
        val listEnd = left + (390 * scale).toInt()
        val settingsStart = left + (400 * scale).toInt()

        fill(context, 0, 0, width, height, 0xD9060614.toInt())
        // Layered translucent surfaces create a glass-like depth using native DrawContext.
        panel(context, left - 3, top - 3, w + 6, h + 6, 0xE5100C24.toInt(), 0xCC8B45F5.toInt())
        panel(context, left, top, w, h, 0xEE100D20.toInt(), 0xDD6C35C9.toInt())
        fill(context, left + 1, top + 1, left + w - 1, top + 43, 0xF31A1230.toInt())
        fill(context, left + 14, top + 42, left + w - 14, top + 43, 0x995F22B8.toInt())

        context.drawText(textRenderer, Text.literal("SCALLYCLIENT"), left + 20, top + 15, 0xFFF1F8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("NATIVE  /  1.21.8"), left + 132, top + 16, 0xFFC58BFF.toInt(), false)
        val countText = "${ModuleManager.size} MODULES  •  RIGHT SHIFT"
        context.drawText(textRenderer, Text.literal(countText), left + w - textRenderer.getWidth(countText) - 18, top + 16, 0xFFD0BCEB.toInt(), false)

        // Category rail
        panel(context, left + 10, top + 52, 120, h - 64, 0xD9141028.toInt(), 0x886E3AA8.toInt())
        Category.entries.forEachIndexed { index, item ->
            val y = top + 62 + index * 36
            if (y + 27 < top + h - 8) {
                val active = item == category
                val hovered = mouseX in (left + 14)..(left + 126) && mouseY in (y - 5)..(y + 25)
                if (active) {
                    fill(context, left + 15, y - 5, left + 125, y + 25, 0xDD5620A8.toInt())
                    fill(context, left + 15, y - 5, left + 18, y + 25, 0xFFFF8BFF.toInt())
                } else if (hovered) fill(context, left + 15, y - 5, left + 125, y + 25, 0x554C2370)
                context.drawText(textRenderer, Text.literal(item.choiceName), left + 26, y + 4,
                    if (active) 0xFFFFFFFF.toInt() else 0xFFB8C9D9.toInt(), false)
            }
        }

        // Module list
        panel(context, listStart, top + 52, listEnd - listStart, h - 64, 0xD9100C20.toInt(), 0x886E3AA8.toInt())
        context.drawText(textRenderer, Text.literal(category.choiceName.uppercase()), listStart + 13, top + 62, 0xFFC58BFF.toInt(), false)
        context.drawText(textRenderer, Text.literal("MODULES"), listStart + 13, top + 76, 0xFF9A83B7.toInt(), false)
        val visibleRows = ((h - 145) / rowHeight).coerceAtLeast(1)
        moduleScroll = moduleScroll.coerceIn(0, (categoryModules.size - visibleRows).coerceAtLeast(0))
        val moduleEnd = minOf(categoryModules.size, moduleScroll + visibleRows)
        for (moduleIndex in moduleScroll until moduleEnd) {
            val module = categoryModules[moduleIndex]
            val index = moduleIndex - moduleScroll
            val y = top + 108 + index * rowHeight
            val hovered = mouseX in (listStart + 7)..(listEnd - 7) && mouseY in (y - 5)..(y + 29)
            val active = module == selectedModule
            if (active) fill(context, listStart + 7, y - 5, listEnd - 7, y + 29, 0xBB4B187E.toInt())
            else if (hovered) fill(context, listStart + 7, y - 5, listEnd - 7, y + 29, 0x554C2370)
            fill(context, listStart + 12, y + 30, listEnd - 12, y + 31, 0x333D2850)
            val stateColor = if (module.enabled) 0xFFB66CFF.toInt() else 0xFF59466B.toInt()
            fill(context, listStart + 15, y + 7, listStart + 19, y + 21, stateColor)
            context.drawText(textRenderer, Text.literal(module.name), listStart + 30, y + 2,
                if (module.enabled) 0xFFFFF5FF.toInt() else 0xFFE0D4F0.toInt(), false)
            val toggleLeft = listEnd - 48
            fill(context, toggleLeft, y + 4, toggleLeft + 34, y + 24, if (module.enabled) 0xFF8B35D6.toInt() else 0xFF34243F.toInt())
            fill(context, if (module.enabled) toggleLeft + 18 else toggleLeft + 3, y + 7, if (module.enabled) toggleLeft + 30 else toggleLeft + 15, y + 21, 0xFFF8EEFF.toInt())
            if (active) fill(context, listEnd - 8, y + 9, listEnd - 5, y + 19, 0xFFFF9BFF.toInt())
        }
        val footer = "${categoryModules.size} IN CATEGORY"
        context.drawText(textRenderer, Text.literal(footer), listStart + 13, top + h - 25, 0xFF71899F.toInt(), false)

        // Settings panel
        panel(context, settingsStart, top + 52, left + w - 10 - settingsStart, h - 64, 0xD9100C20.toInt(), 0x886E3AA8.toInt())
        val selected = selectedModule
        context.drawText(textRenderer, Text.literal(selected?.name ?: "SELECT A MODULE"), settingsStart + 15, top + 62, 0xFFC58BFF.toInt(), false)
        if (selected == null) {
            context.drawText(textRenderer, Text.literal("Right-click a module to open its settings."), settingsStart + 15, top + 100, 0xFF9EB2C5.toInt(), false)
            context.drawText(textRenderer, Text.literal("Left-click a module to toggle it."), settingsStart + 15, top + 118, 0xFF9A83B7.toInt(), false)
        } else {
            context.drawText(textRenderer, Text.literal(if (selected.enabled) "ENABLED" else "DISABLED"),
                settingsStart + 15, top + 80, if (selected.enabled) 0xFFB66CFF.toInt() else 0xFF806B91.toInt(), false)
            val rows = ((h - 145) / rowHeight).coerceAtLeast(1)
            settingScroll = settingScroll.coerceIn(0, (settings.size - rows).coerceAtLeast(0))
            val settingEnd = minOf(settings.size, settingScroll + rows)
            for (settingIndex in settingScroll until settingEnd) {
                val value = settings[settingIndex]
                val index = settingIndex - settingScroll
                val y = top + 112 + index * rowHeight
                val hovered = mouseX >= settingsStart + 8 && mouseX < left + w - 18 && mouseY in (y - 5)..(y + 19)
                if (hovered) fill(context, settingsStart + 8, y - 5, left + w - 18, y + 20, 0x554C2370)
                val current = runCatching { value.get().toString() }.getOrDefault("—")
                context.drawText(textRenderer, Text.literal(value.name.take(22)), settingsStart + 15, y,
                    0xFFEADFF5.toInt(), false)
                val shown = current.take(18)
                context.drawText(textRenderer, Text.literal(shown), left + w - textRenderer.getWidth(shown) - 27, y,
                    0xFFD6A0FF.toInt(), false)
            }
            context.drawText(textRenderer, Text.literal("LEFT CLICK: CHANGE  •  RIGHT CLICK: DECREASE"),
                settingsStart + 15, top + h - 25, 0xFF9A83B7.toInt(), false)
        }
        super.render(context, mouseX, mouseY, delta)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val w = minOf(panelWidth, width - 24)
        val h = minOf(panelHeight, height - 24)
        val left = (width - w) / 2
        val top = (height - h) / 2
        val x = mouseX.toInt()
        val y = mouseY.toInt()
        val scale = w / panelWidth.toFloat()

        if (x in (left + 14)..(left + 130) && y >= top + 57 && y < top + h - 10) {
            val index = (y - (top + 57)) / 36
            Category.entries.getOrNull(index)?.let {
                category = it
                selectedModule = null
                settings = emptyList()
                moduleScroll = 0
                categoryModules = modulesFor(it)
            }
            return true
        }

        val listStart = left + (140 * scale).toInt()
        val listEnd = left + (390 * scale).toInt()
        val settingsStart = left + (400 * scale).toInt()
        if (x in listStart..listEnd && y >= top + 100 && y < top + h - 34) {
            val row = (y - (top + 108)) / rowHeight
            val module = categoryModules.getOrNull(moduleScroll + row)
            if (module != null) {
                if (button == 1) {
                    selectedModule = module
                    settings = collectSettings(module)
                    settingScroll = 0
                } else if (button == 0 && !module.disableActivation) {
                    module.enabled = !module.enabled
                }
            }
            return true
        }

        if (x >= settingsStart && x < left + w - 10 && y >= top + 100 && y < top + h - 34) {
            val row = (y - (top + 112)) / rowHeight
            settings.getOrNull(row + settingScroll)?.let { changeValue(it, button == 1) }
            return true
        }
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val left = (width - minOf(panelWidth, width - 24)) / 2
        val delta = if (verticalAmount > 0) -1 else if (verticalAmount < 0) 1 else 0
        if (mouseX < left + 395) {
            moduleScroll = (moduleScroll + delta).coerceIn(0, (categoryModules.size - 1).coerceAtLeast(0))
        } else {
            settingScroll = (settingScroll + delta).coerceIn(0, (settings.size - 1).coerceAtLeast(0))
        }
        return true
    }

    override fun shouldPause() = false

    private fun modulesFor(category: Category) = ModuleManager.filter { it.category == category }.sortedBy { it.name }

    private fun collectSettings(module: ClientModule): List<Value<*>> {
        val result = mutableListOf<Value<*>>()
        fun visit(configurable: Configurable) {
            configurable.inner.forEach { value ->
                if (value is Configurable) visit(value)
                else if (!value.notAnOption) result += value
            }
        }
        visit(module)
        return result
    }

    @Suppress("UNCHECKED_CAST")
    private fun changeValue(value: Value<*>, decrease: Boolean) {
        val typed = value as Value<Any>
        val current = value.get()
        val step = if (decrease) -1 else 1
        when (current) {
            is Boolean -> typed.set(!current)
            is Int -> typed.set(current + step)
            is Float -> typed.set(current + (if (decrease) -0.05f else 0.05f))
            is Double -> typed.set(current + (if (decrease) -0.05 else 0.05))
            else -> Unit
        }
    }
}
