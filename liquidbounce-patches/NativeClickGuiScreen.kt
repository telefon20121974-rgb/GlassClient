/*
 * ScallyClient native UI customization.
 * Based on LiquidBounce 0.35.2; distributed under GPL-3.0-or-later.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.ValueType
import net.ccbluex.liquidbounce.config.types.RangedValue
import net.ccbluex.liquidbounce.config.types.nesting.ChoiceConfigurable
import net.ccbluex.liquidbounce.config.types.nesting.Configurable
import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.input.InputBind
import net.minecraft.client.util.InputUtil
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
    private var search = ""
    private var searchFocused = false
    private var performanceMode = false
    private var draggingValue: Value<*>? = null
    private var capturingBind = false
    private var cachedSearch = ""
    private var cachedCategory: Category? = null
    private var cachedFilteredModules: List<ClientModule> = emptyList()

    private val panelWidth = 820
    private val panelHeight = 500
    private val rowHeight = 31

    private fun filteredModules(): List<ClientModule> {
        if (cachedSearch != search || cachedCategory != category) {
            cachedSearch = search
            cachedCategory = category
            cachedFilteredModules = categoryModules.filter { it.name.contains(search, ignoreCase = true) }
        }
        return cachedFilteredModules
    }

    private fun fill(context: DrawContext, x1: Int, y1: Int, x2: Int, y2: Int, color: Int) {
        context.fill(x1, y1, x2, y2, color)
    }

    private fun panel(context: DrawContext, x: Int, y: Int, w: Int, h: Int, color: Int, edge: Int) {
        fill(context, x, y, x + w, y + h, edge)
        fill(context, x + 1, y + 1, x + w - 1, y + h - 1, color)
        if (!performanceMode) fill(context, x + 8, y + 1, x + w - 8, y + 2, 0x287DDCFF)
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
        val filteredModules = filteredModules()

        val now = System.nanoTime() / 1_000_000_000.0
        val pulse = ((kotlin.math.sin(now * 0.85) + 1.0) * 0.5).toFloat()
        fill(context, 0, 0, width, height, 0xE8070916.toInt())
        // Lightweight animated aurora layers: no framebuffer copies or per-frame allocations.
        val drift = ((now * 13.0) % (width + 360)).toInt() - 180
        fill(context, drift, 0, drift + 190, height, 0x102F8DFF)
        fill(context, width - drift / 2 - 150, 0, width - drift / 2 + 110, height, 0x102C5BCE)
        fill(context, 0, (height * (0.18 + pulse * 0.08)).toInt(), width, (height * (0.19 + pulse * 0.08)).toInt(), 0x183A9DDB)
        // Layered translucent surfaces create a glass-like depth using native DrawContext.
        panel(context, left - 3, top - 3, w + 6, h + 6, 0xE5101427.toInt(), 0xCC68C8FF.toInt())
        panel(context, left, top, w, h, 0xF00D1425.toInt(), 0xDD527FBF.toInt())
        fill(context, left + 1, top + 1, left + w - 1, top + 43, 0xF0182940.toInt())
        fill(context, left + 14, top + 42, left + w - 14, top + 43, 0x9969D8FF.toInt())
        val shineX = left + 18 + ((w - 36) * ((now * 0.18) % 1.0)).toInt()
        fill(context, shineX, top + 42, minOf(shineX + 52, left + w - 14), top + 43, 0xFFE7FBFF.toInt())

        context.drawText(textRenderer, Text.literal("SCALLY"), left + 20, top + 15, 0xFFF1F8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("NATIVE  /  1.21.8"), left + 132, top + 16, 0xFF8FD9F5.toInt(), false)
        val perfLabel = if (performanceMode) "FX LOW" else "FX HIGH"
        val perfX = left + w - 51
        fill(context, perfX - 4, top + 10, left + w - 12, top + 32, 0xAA18364A.toInt())
        context.drawText(textRenderer, Text.literal(perfLabel), perfX, top + 17,
            if (performanceMode) 0xFFB7F0FF.toInt() else 0xFFD8F4FF.toInt(), false)
        val hudEditorLabel = "HUD EDITOR"
        fill(context, left + 250, top + 10, left + 344, top + 33, 0xAA30213F.toInt())
        context.drawText(textRenderer, Text.literal(hudEditorLabel), left + 260, top + 17, 0xFFD6B8F0.toInt(), false)
        fill(context, left + 352, top + 10, left + 438, top + 33, 0xAA30213F.toInt())
        context.drawText(textRenderer, Text.literal("PROFILES"), left + 365, top + 17, 0xFFD6B8F0.toInt(), false)
        val gamePerfLabel = if (ScallyPerformanceMode.enabled) "PERF: ON" else "PERF: OFF"
        fill(context, left + 446, top + 10, left + 535, top + 33, if (ScallyPerformanceMode.enabled) 0xCC513080.toInt() else 0x88332642.toInt())
        context.drawText(textRenderer, Text.literal(gamePerfLabel), left + 458, top + 17,
            if (ScallyPerformanceMode.enabled) 0xFFB7F0FF.toInt() else 0xFFB8A7CA.toInt(), false)
        fill(context, left + 545, top + 10, left + 625, top + 33, 0xAA18364A.toInt())
        context.drawText(textRenderer, Text.literal("ACCOUNTS"), left + 553, top + 17, 0xFFD8F4FF.toInt(), false)
        fill(context, left + 632, top + 10, left + 710, top + 33, 0xAA18364A.toInt())
        context.drawText(textRenderer, Text.literal("PROXIES"), left + 640, top + 17, 0xFFD8F4FF.toInt(), false)
        fill(context, left + 714, top + 10, left + 760, top + 33, 0xAA18364A.toInt())
        context.drawText(textRenderer, Text.literal("VOICE"), left + 720, top + 17, 0xFFD8F4FF.toInt(), false)
        val countText = "${ModuleManager.size} MODULES"
        context.drawText(textRenderer, Text.literal(countText), left + 155, top + 17, 0xFFD0BCEB.toInt(), false)

        // Category rail
        panel(context, left + 10, top + 52, 120, h - 64, 0xD9141028.toInt(), 0x885B9AB8.toInt())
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
        context.drawText(textRenderer, Text.literal("MODULE LIBRARY"), listStart + 13, top + 76, 0xFF9A83B7.toInt(), false)
        fill(context, listStart + 10, top + 91, listEnd - 10, top + 119, if (searchFocused) 0xFF203C52.toInt() else 0xAA241A35.toInt())
        val searchLabel = if (search.isEmpty()) "SEARCH MODULES  /  TYPE TO FILTER" else "SEARCH  /  $search"
        context.drawText(textRenderer, Text.literal(searchLabel), listStart + 19, top + 101, 0xFFC58BFF.toInt(), false)
        val visibleRows = ((h - 177) / rowHeight).coerceAtLeast(1)
        moduleScroll = moduleScroll.coerceIn(0, (filteredModules.size - visibleRows).coerceAtLeast(0))
        val moduleEnd = minOf(filteredModules.size, moduleScroll + visibleRows)
        for (moduleIndex in moduleScroll until moduleEnd) {
            val module = filteredModules[moduleIndex]
            val index = moduleIndex - moduleScroll
            val y = top + 132 + index * rowHeight
            val hovered = mouseX in (listStart + 7)..(listEnd - 7) && mouseY in (y - 5)..(y + 29)
            val active = module == selectedModule
            if (active) fill(context, listStart + 7, y - 5, listEnd - 7, y + 29, 0xBB4B187E.toInt())
            else if (hovered) fill(context, listStart + 7, y - 5, listEnd - 7, y + 29, 0x554C2370)
            fill(context, listStart + 12, y + 30, listEnd - 12, y + 31, 0x333D2850)
            val stateColor = if (module.enabled) 0xFF77D7FF.toInt() else 0xFF59466B.toInt()
            fill(context, listStart + 15, y + 7, listStart + 19, y + 21, stateColor)
            context.drawText(textRenderer, Text.literal(module.name), listStart + 30, y + 2,
                if (module.enabled) 0xFFFFF5FF.toInt() else 0xFFE0D4F0.toInt(), false)
            val toggleLeft = listEnd - 48
            fill(context, toggleLeft, y + 4, toggleLeft + 34, y + 24, if (module.enabled) 0xFF347EA8.toInt() else 0xFF34243F.toInt())
            fill(context, if (module.enabled) toggleLeft + 18 else toggleLeft + 3, y + 7, if (module.enabled) toggleLeft + 30 else toggleLeft + 15, y + 21, 0xFFF8EEFF.toInt())
            if (active) fill(context, listEnd - 8, y + 9, listEnd - 5, y + 19, 0xFFFF9BFF.toInt())
        }
        val footer = "${filteredModules.size} MATCHING MODULES  ·  ${categoryModules.count { it.enabled }} ACTIVE"
        context.drawText(textRenderer, Text.literal(footer), listStart + 13, top + h - 25, 0xFF71899F.toInt(), false)

        // Settings panel
        panel(context, settingsStart, top + 52, left + w - 10 - settingsStart, h - 64, 0xD9100C20.toInt(), 0x886E3AA8.toInt())
        val selected = selectedModule
        context.drawText(textRenderer, Text.literal(selected?.name ?: "SELECT A MODULE"), settingsStart + 15, top + 62, 0xFFC58BFF.toInt(), false)
        if (selected == null) {
            context.drawText(textRenderer, Text.literal("MODULE INSPECTOR  /  READY"), settingsStart + 15, top + 100, 0xFFC58BFF.toInt(), false)
            fill(context, settingsStart + 15, top + 124, left + w - 24, top + 125, 0x664E3670)
            context.drawText(textRenderer, Text.literal("LEFT CLICK"), settingsStart + 15, top + 151, 0xFFFF9BFF.toInt(), false)
            context.drawText(textRenderer, Text.literal("Toggle a module on or off"), settingsStart + 115, top + 151, 0xFFE0D4F0.toInt(), false)
            context.drawText(textRenderer, Text.literal("RIGHT CLICK"), settingsStart + 15, top + 178, 0xFFC58BFF.toInt(), false)
            context.drawText(textRenderer, Text.literal("Inspect its settings"), settingsStart + 115, top + 178, 0xFFE0D4F0.toInt(), false)
            context.drawText(textRenderer, Text.literal("SEARCH"), settingsStart + 15, top + 205, 0xFFC58BFF.toInt(), false)
            context.drawText(textRenderer, Text.literal("Click the module search field and type"), settingsStart + 115, top + 205, 0xFFE0D4F0.toInt(), false)
        } else {
            context.drawText(textRenderer, Text.literal(if (selected.enabled) "ENABLED" else "DISABLED"),
                settingsStart + 15, top + 80, if (selected.enabled) 0xFF77D7FF.toInt() else 0xFF806B91.toInt(), false)
            val bindLabel = if (capturingBind) "PRESS A KEY..." else "BIND: ${selected.bind.keyName}"
            val bindWidth = textRenderer.getWidth(bindLabel)
            fill(context, left + w - bindWidth - 38, top + 74, left + w - 20, top + 98,
                if (capturingBind) 0xFF62328C.toInt() else 0xAA30213F.toInt())
            context.drawText(textRenderer, Text.literal(bindLabel), left + w - bindWidth - 29, top + 82,
                if (capturingBind) 0xFFFFFFFF.toInt() else 0xFFD6B8F0.toInt(), false)
            val rows = ((h - 145) / rowHeight).coerceAtLeast(1)
            settingScroll = settingScroll.coerceIn(0, (settings.size - rows).coerceAtLeast(0))
            val settingEnd = minOf(settings.size, settingScroll + rows)
            for (settingIndex in settingScroll until settingEnd) {
                val value = settings[settingIndex]
                val index = settingIndex - settingScroll
                val y = top + 112 + index * rowHeight
                val hovered = mouseX >= settingsStart + 8 && mouseX < left + w - 18 && mouseY in (y - 5)..(y + 19)
                if (hovered) fill(context, settingsStart + 8, y - 5, left + w - 18, y + 20, 0x554C2370)
                val current = runCatching {
                    when (value) {
                        is ChoiceConfigurable<*> -> value.activeChoice.choiceName
                        else -> value.get().toString()
                    }
                }.getOrDefault("—")
                context.drawText(textRenderer, Text.literal(value.name.take(24)), settingsStart + 15, y,
                    0xFFEADFF5.toInt(), false)
                context.drawText(textRenderer, Text.literal(value.valueType.name.replace('_', ' ')),
                    settingsStart + 15, y + 12, 0xFF8F7BA8.toInt(), false)
                val shown = current.take(24)
                val color = when {
                    value.valueType == ValueType.BOOLEAN && current == "true" -> 0xFF9FE6C2.toInt()
                    value.valueType == ValueType.CHOICE || value.valueType == ValueType.CHOOSE -> 0xFFFFB2E8.toInt()
                    else -> 0xFFD6A0FF.toInt()
                }
                if (value.get() is Color4b) {
                    val swatch = (value.get() as Color4b).toARGB()
                    fill(context, left + w - 54, y + 3, left + w - 28, y + 17, swatch)
                    context.drawText(textRenderer, Text.literal("#%02X%02X%02X".format((swatch shr 16) and 255, (swatch shr 8) and 255, swatch and 255)), left + w - 150, y + 4, 0xFFD6A0FF.toInt(), false)
                } else if (value is RangedValue<*> && current.toDoubleOrNull() != null) {
                    val bounds = value.range
                    val min = (bounds.start as? Number)?.toDouble()
                    val max = (bounds.endInclusive as? Number)?.toDouble()
                    if (min != null && max != null && max > min) {
                        val sliderLeft = left + w - 190
                        val sliderRight = left + w - 28
                        val fraction = ((current.toDouble() - min) / (max - min)).toFloat().coerceIn(0f, 1f)
                        fill(context, sliderLeft, y + 8, sliderRight, y + 13, 0xFF28485C.toInt())
                        fill(context, sliderLeft, y + 8, sliderLeft + ((sliderRight - sliderLeft) * fraction).toInt(), y + 13, 0xFFB66CFF.toInt())
                        fill(context, sliderLeft + ((sliderRight - sliderLeft) * fraction).toInt() - 3, y + 5,
                            sliderLeft + ((sliderRight - sliderLeft) * fraction).toInt() + 3, y + 16, 0xFFFFE9FF.toInt())
                    } else {
                        context.drawText(textRenderer, Text.literal(shown), left + w - textRenderer.getWidth(shown) - 27, y + 4, color, false)
                    }
                } else {
                    context.drawText(textRenderer, Text.literal(shown), left + w - textRenderer.getWidth(shown) - 27, y + 4, color, false)
                }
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

        if (y in (top + 10)..(top + 33)) {
            when {
                x in (left + 545)..(left + 625) -> { client?.setScreen(ScallyAccountSwitcherScreen(this)); return true }
                x in (left + 632)..(left + 710) -> { client?.setScreen(ScallyProxyManagerScreen(this)); return true }
                x in (left + 714)..(left + 760) -> { client?.setScreen(ScallyVoiceChatScreen(this)); return true }
                x in (left + 250)..(left + 344) -> { client?.setScreen(ScallyHudEditorScreen()); return true }
                x in (left + 352)..(left + 438) -> { client?.setScreen(ScallyProfileScreen(this)); return true }
                x in (left + 446)..(left + 535) -> { ScallyPerformanceMode.toggle(); return true }
            }
        }

        val perfX = left + w - 51
        if (x >= perfX - 4 && x <= left + w - 12 && y in (top + 10)..(top + 32)) {
            performanceMode = !performanceMode
            return true
        }

        if (x in (left + 14)..(left + 130) && y >= top + 57 && y < top + h - 10) {
            val index = (y - (top + 57)) / 36
            Category.entries.getOrNull(index)?.let {
                category = it
                selectedModule = null
                settings = emptyList()
                moduleScroll = 0
                categoryModules = modulesFor(it)
                search = ""
                searchFocused = false
            }
            return true
        }

        val listStart = left + (140 * scale).toInt()
        val listEnd = left + (390 * scale).toInt()
        val settingsStart = left + (400 * scale).toInt()
        if (x in (listStart + 10)..(listEnd - 10) && y in (top + 91)..(top + 119)) {
            searchFocused = true
            return true
        }
        if (x in listStart..listEnd && y >= top + 124 && y < top + h - 34) {
            searchFocused = false
            val row = (y - (top + 132)) / rowHeight
            val filteredModules = filteredModules()
            val module = filteredModules.getOrNull(moduleScroll + row)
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

        val selected = selectedModule
        if (selected != null && x >= left + w - 210 && x < left + w - 12 && y in (top + 72)..(top + 100)) {
            if (button == 1) {
                selected.bindValue.set(InputBind.UNBOUND)
                capturingBind = false
            } else {
                capturingBind = true
            }
            return true
        }

        if (x >= settingsStart && x < left + w - 10 && y >= top + 100 && y < top + h - 34) {
            val row = (y - (top + 112)) / rowHeight
            settings.getOrNull(row + settingScroll)?.let { value ->
                if (value is RangedValue<*> && value.get() is Number && button == 0) {
                    draggingValue = value
                    updateSlider(value, mouseX, settingsStart, left + w - 10)
                } else {
                    changeValue(value, button == 1)
                }
            }
            return true
        }
        searchFocused = false
        return super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, deltaX: Double, deltaY: Double): Boolean {
        val value = draggingValue
        if (value != null && button == 0) {
            val left = (width - minOf(panelWidth, width - 24)) / 2
            val w = minOf(panelWidth, width - 24)
            val settingsStart = left + ((400 * (w / panelWidth.toFloat())).toInt())
            updateSlider(value, mouseX, settingsStart, left + w - 10)
            return true
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button == 0) draggingValue = null
        return super.mouseReleased(mouseX, mouseY, button)
    }

    @Suppress("UNCHECKED_CAST")
    private fun updateSlider(value: Value<*>, mouseX: Double, panelLeft: Int, panelRight: Int) {
        val ranged = value as? RangedValue<*> ?: return
        val current = value.get() as? Number ?: return
        val min = (ranged.range.start as? Number)?.toDouble() ?: return
        val max = (ranged.range.endInclusive as? Number)?.toDouble() ?: return
        if (max <= min) return
        val sliderLeft = panelRight - 190
        val sliderRight = panelRight - 28
        val fraction = ((mouseX - sliderLeft) / (sliderRight - sliderLeft)).coerceIn(0.0, 1.0)
        val next = min + (max - min) * fraction
        val typed = value as Value<Any>
        when (current) {
            is Int -> typed.set(next.toInt().coerceIn(min.toInt(), max.toInt()))
            is Float -> typed.set(next.toFloat().coerceIn(min.toFloat(), max.toFloat()))
            is Double -> typed.set(next.coerceIn(min, max))
            is Long -> typed.set(next.toLong().coerceIn(min.toLong(), max.toLong()))
        }
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean {
        if (searchFocused && !Character.isISOControl(chr)) {
            search += chr
            moduleScroll = 0
            return true
        }
        return super.charTyped(chr, modifiers)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (capturingBind) {
            if (keyCode == 256) {
                capturingBind = false
                return true
            }
            selectedModule?.let { module ->
                val key = if (keyCode == 259) InputUtil.UNKNOWN_KEY else InputUtil.Type.KEYSYM.createFromCode(keyCode)
                module.bindValue.set(module.bind.copy(boundKey = key))
            }
            capturingBind = false
            return true
        }
        if (searchFocused) {
            when (keyCode) {
                256 -> { searchFocused = false; return true }
                259 -> { if (search.isNotEmpty()) search = search.dropLast(1); moduleScroll = 0; return true }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val left = (width - minOf(panelWidth, width - 24)) / 2
        val delta = if (verticalAmount > 0) -1 else if (verticalAmount < 0) 1 else 0
        if (mouseX < left + 395) {
            val filteredSize = categoryModules.count { it.name.contains(search, ignoreCase = true) }
            val visibleRows = ((minOf(panelHeight, height - 24) - 177) / rowHeight).coerceAtLeast(1)
            moduleScroll = (moduleScroll + delta).coerceIn(0, (filteredSize - visibleRows).coerceAtLeast(0))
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
                if (value is ChoiceConfigurable<*>) {
                    result += value
                    visit(value.activeChoice)
                } else if (value is Configurable) {
                    visit(value)
                } else if (!value.notAnOption) {
                    result += value
                }
            }
        }
        visit(module)
        return result
    }

    @Suppress("UNCHECKED_CAST")
    private fun changeValue(value: Value<*>, decrease: Boolean) {
        val typed = value as Value<Any>
        val current = value.get()
        val direction = if (decrease) -1 else 1
        val bounds = (value as? RangedValue<*>)?.range
        if (value is ChoiceConfigurable<*>) {
            val choices = value.choices
            if (choices.isNotEmpty()) {
                val index = choices.indexOf(value.activeChoice).coerceAtLeast(0)
                value.setByString(choices[(index + direction).mod(choices.size)].choiceName)
            }
            return
        }
        when (current) {
            is Boolean -> typed.set(!current)
            is Int -> {
                val min = (bounds?.start as? Number)?.toInt() ?: Int.MIN_VALUE
                val max = (bounds?.endInclusive as? Number)?.toInt() ?: Int.MAX_VALUE
                typed.set((current + direction).coerceIn(min, max))
            }
            is Float -> {
                val min = (bounds?.start as? Number)?.toFloat() ?: -Float.MAX_VALUE
                val max = (bounds?.endInclusive as? Number)?.toFloat() ?: Float.MAX_VALUE
                typed.set((current + direction * 0.05f).coerceIn(min, max))
            }
            is Double -> {
                val min = (bounds?.start as? Number)?.toDouble() ?: -Double.MAX_VALUE
                val max = (bounds?.endInclusive as? Number)?.toDouble() ?: Double.MAX_VALUE
                typed.set((current + direction * 0.05).coerceIn(min, max))
            }
            is Enum<*> -> {
                val entries = current.javaClass.enumConstants ?: return
                if (entries.isNotEmpty()) typed.set(entries[(current.ordinal + direction).mod(entries.size)] as Any)
            }
            is Color4b -> {
                val palette = listOf(Color4b(182, 108, 255), Color4b(255, 105, 180), Color4b(80, 190, 255), Color4b(95, 220, 160), Color4b(255, 190, 80), Color4b.WHITE, Color4b(45, 45, 55))
                val index = palette.indexOfFirst { it.r == current.r && it.g == current.g && it.b == current.b }.let { if (it < 0) 0 else it }
                typed.set(palette[(index + direction).mod(palette.size)])
            }
            else -> Unit
        }
    }
}
