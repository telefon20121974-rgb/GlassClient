/*
 * LiquidBounce Native UI customization.
 * Based on LiquidBounce 0.35.2; distributed under GPL-3.0-or-later.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.nesting.Configurable
import net.ccbluex.liquidbounce.event.events.MouseButtonEvent
import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

/**
 * Lightweight in-game ClickGUI. It reads the live ModuleManager, so the complete
 * original module registry remains available without a browser runtime.
 */
class NativeClickGuiScreen : Screen(Text.literal("LiquidBounce")) {
    private var category = Category.COMBAT
    private var selectedModule: ClientModule? = null
    private var categoryModules: List<ClientModule> = modulesFor(category)
    private var moduleScroll = 0
    private var settingScroll = 0
    private var settings: List<Value<*>> = emptyList()

    private val panelWidth = 720
    private val panelHeight = 440
    private val rowHeight = 25

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        val left = (width - panelWidth) / 2
        val top = (height - panelHeight) / 2
        context.fill(0, 0, width, height, 0x99030910.toInt())
        context.fill(left, top, left + panelWidth, top + panelHeight, 0xF0141B29.toInt())
        context.fill(left, top, left + panelWidth, top + 42, 0xFF1B2638.toInt())
        context.drawText(textRenderer, Text.literal("LIQUIDBOUNCE  /  NATIVE"), left + 18, top + 15, 0xFFEAF4FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("${ModuleManager.size} modules  •  ESC to close"), left + panelWidth - 245, top + 15, 0xFF9FB1C8.toInt(), false)

        // Category rail
        context.fill(left + 10, top + 50, left + 130, top + panelHeight - 12, 0xFF101722.toInt())
        Category.entries.forEachIndexed { index, item ->
            val y = top + 58 + index * 34
            val active = item == category
            if (active) context.fill(left + 15, y - 5, left + 125, y + 23, 0xFF315B83.toInt())
            context.drawText(textRenderer, Text.literal(item.choiceName), left + 25, y + 3, if (active) 0xFFFFFFFF.toInt() else 0xFFB7C4D5.toInt(), false)
        }

        // Module list
        context.fill(left + 140, top + 50, left + 390, top + panelHeight - 12, 0xFF101722.toInt())
        context.drawText(textRenderer, Text.literal(category.choiceName.uppercase()), left + 153, top + 59, 0xFF83C9FF.toInt(), false)
        val modules = categoryModules
        val visibleRows = (panelHeight - 100) / rowHeight
        val maxScroll = (modules.size - visibleRows).coerceAtLeast(0)
        moduleScroll = moduleScroll.coerceIn(0, maxScroll)
        modules.drop(moduleScroll).take(visibleRows).forEachIndexed { index, module ->
            val y = top + 82 + index * rowHeight
            val active = module == selectedModule
            if (active) context.fill(left + 147, y - 4, left + 383, y + 20, 0xFF263B54.toInt())
            val stateColor = if (module.enabled) 0xFF62D6A4.toInt() else 0xFF8794A5.toInt()
            context.fill(left + 155, y + 4, left + 163, y + 12, stateColor)
            context.drawText(textRenderer, Text.literal(module.name), left + 171, y + 3, if (module.enabled) 0xFFF0FFF8.toInt() else 0xFFD0D8E3.toInt(), false)
            if (module == selectedModule) context.drawText(textRenderer, Text.literal("›"), left + 370, y + 3, 0xFF83C9FF.toInt(), false)
        }
        context.drawText(textRenderer, Text.literal("${modules.size} in category"), left + 153, top + panelHeight - 29, 0xFF71839A.toInt(), false)

        // Settings panel
        context.fill(left + 400, top + 50, left + panelWidth - 10, top + panelHeight - 12, 0xFF101722.toInt())
        val selected = selectedModule
        context.drawText(textRenderer, Text.literal(selected?.name ?: "Select a module"), left + 414, top + 59, 0xFF83C9FF.toInt(), false)
        if (selected == null) {
            context.drawText(textRenderer, Text.literal("Right-click a module to inspect its settings."), left + 414, top + 92, 0xFF9EADBF.toInt(), false)
        } else {
            val rows = (panelHeight - 100) / rowHeight
            val maxSettingScroll = (settings.size - rows).coerceAtLeast(0)
            settingScroll = settingScroll.coerceIn(0, maxSettingScroll)
            settings.drop(settingScroll).take(rows).forEachIndexed { index, value ->
                val y = top + 84 + index * rowHeight
                val current = runCatching { value.get().toString() }.getOrDefault("—")
                context.drawText(textRenderer, Text.literal(value.name), left + 414, y, 0xFFD5E1EE.toInt(), false)
                context.drawText(textRenderer, Text.literal(current.take(26)), left + 585, y, 0xFF8FCBFF.toInt(), false)
            }
            context.drawText(textRenderer, Text.literal("Click: change  •  Right-click: decrease"), left + 414, top + panelHeight - 29, 0xFF71839A.toInt(), false)
        }
        super.render(context, mouseX, mouseY, delta)
    }

    override fun mouseClicked(click: MouseButtonEvent, doubled: Boolean): Boolean {
        val left = (width - panelWidth) / 2
        val top = (height - panelHeight) / 2
        val x = click.x().toInt()
        val y = click.y().toInt()
        val button = click.button()

        if (x in (left + 15)..(left + 130) && y in (top + 53)..(top + 53 + Category.entries.size * 34)) {
            val index = (y - (top + 53)) / 34
            Category.entries.getOrNull(index)?.let {
                category = it
                selectedModule = null
                settings = emptyList()
                moduleScroll = 0
                categoryModules = modulesFor(it)
            }
            return true
        }

        if (x in (left + 140)..(left + 390) && y >= top + 78 && y < top + panelHeight - 35) {
            val row = (y - (top + 82)) / rowHeight
            val module = categoryModules.drop(moduleScroll).getOrNull(row)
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

        if (x in (left + 400)..(left + panelWidth - 10) && y >= top + 80 && y < top + panelHeight - 35) {
            val row = (y - (top + 84)) / rowHeight
            settings.getOrNull(row + settingScroll)?.let { changeValue(it, button == 1) }
            return true
        }
        return super.mouseClicked(click, doubled)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val left = (width - panelWidth) / 2
        if (mouseX < left + 390) {
            moduleScroll = (moduleScroll - verticalAmount.toInt().coerceIn(-1, 1)).coerceAtLeast(0)
        } else {
            settingScroll = (settingScroll - verticalAmount.toInt().coerceIn(-1, 1)).coerceAtLeast(0)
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
