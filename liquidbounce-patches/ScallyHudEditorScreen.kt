/*
 * ScallyClient HUD Editor.
 * Native Minecraft screen; no browser runtime.
 */
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.config.types.Value
import net.minecraft.client.gui.DrawContext
import net.minecraft.client.gui.screen.Screen
import net.minecraft.text.Text

class ScallyHudEditorScreen : Screen(Text.literal("ScallyClient HUD Editor")) {
    private enum class Widget { ARRAY_LIST, TARGET_HUD, COORDINATES }
    private var dragging: Widget? = null
    private var lastX = 0.0
    private var lastY = 0.0

    private fun setting(name: String): Value<Int>? =
        ModuleHud.inner.firstOrNull { it.name == name } as? Value<Int>

    private fun number(name: String): Int = setting(name)?.get() ?: 0
    private fun floatSetting(name: String): Value<Float>? =
        ModuleHud.inner.firstOrNull { it.name == name } as? Value<Float>

    private fun scale(name: String): Float = floatSetting(name)?.get()?.coerceIn(0.5F, 2.0F) ?: 1.0F

    private fun adjustScale(name: String, delta: Float) {
        val value = floatSetting(name) ?: return
        value.set((value.get() + delta).coerceIn(0.5F, 2.0F))
    }

    private fun change(name: String, delta: Int, invert: Boolean = false) {
        val value = setting(name) ?: return
        val current = value.get()
        val next = if (invert) current - delta else current + delta
        value.set(next.coerceIn(-300, 400))
    }

    override fun render(context: DrawContext, mouseX: Int, mouseY: Int, delta: Float) {
        context.fill(0, 0, width, height, 0x99050912.toInt())
        context.fill(12, 12, width - 12, 48, 0xE51A122B.toInt())
        context.drawText(textRenderer, Text.literal("SCALLYCLIENT  /  HUD EDITOR"), 24, 25, 0xFFF4E8FF.toInt(), false)
        context.drawText(textRenderer, Text.literal("DRAG TO MOVE  •  SCROLL TO SCALE  •  ESC TO CLOSE"), 24, 58, 0xFFBCA8D2.toInt(), false)

        val listX = width - 150 - number("ArrayListOffsetX")
        val listY = 92 + number("ArrayListOffsetY")
        val spacing = number("ArrayListSpacing").coerceIn(8, 20)
        val active = net.ccbluex.liquidbounce.features.module.ModuleManager
            .filter { it.enabled && !it.hidden && it !== ModuleHud }.sortedBy { it.name }.take(5)
        val listWidth = (active.maxOfOrNull { textRenderer.getWidth(it.name) } ?: 78) + 22
        val listHeight = (active.size.coerceAtLeast(3) * spacing + 14)
        val listScale = scale("ArrayListScale")
        context.matrices.pushMatrix()
        context.matrices.translate(listX.toFloat(), listY.toFloat())
        context.matrices.scale(listScale, listScale)
        drawWidget(context, 0, 0, listWidth, listHeight, dragging == Widget.ARRAY_LIST, "MODULES  ${"%.0f".format(listScale * 100)}%")
        active.forEachIndexed { index, module ->
            context.drawText(textRenderer, Text.literal(module.name), listWidth - textRenderer.getWidth(module.name) - 9,
                7 + index * spacing, 0xFFEBDFFF.toInt(), false)
        }
        context.matrices.popMatrix()

        val targetX = (width - 154) / 2 + number("TargetHudOffsetX")
        val targetY = 34 + number("TargetHudOffsetY")
        val targetScale = scale("TargetHudScale")
        context.matrices.pushMatrix()
        context.matrices.translate(targetX.toFloat(), targetY.toFloat())
        context.matrices.scale(targetScale, targetScale)
        drawWidget(context, 0, 0, 154, 58, dragging == Widget.TARGET_HUD, "TARGET HUD  ${"%.0f".format(targetScale * 100)}%")
        context.drawText(textRenderer, Text.literal("Example Player"), 9, 8, 0xFFF7EEFF.toInt(), false)
        context.drawText(textRenderer, Text.literal("18.0 / 20.0 HP   ARMOR 8"), 9, 24, 0xFFDCC8F0.toInt(), false)
        context.fill(9, 47, 145, 52, 0xFF392B45.toInt())
        context.fill(9, 47, 131, 52, 0xFFB66CFF.toInt())
        context.matrices.popMatrix()

        val coords = "XYZ  128 / 64 / -32"
        val coordsWidth = textRenderer.getWidth(coords)
        val coordsX = coordsWidth / 2 + number("CoordinatesOffsetX")
        val coordsY = height - number("CoordinatesOffsetY")
        val coordsScale = scale("CoordinatesScale")
        context.matrices.pushMatrix()
        context.matrices.translate(coordsX.toFloat(), coordsY.toFloat())
        context.matrices.scale(coordsScale, coordsScale)
        drawWidget(context, -7, -5, coordsWidth + 7, 13, dragging == Widget.COORDINATES, "COORDINATES  ${"%.0f".format(coordsScale * 100)}%")
        context.drawText(textRenderer, Text.literal(coords), 0, 0, 0xFFD8C7EE.toInt(), false)
        context.matrices.popMatrix()

        context.fill(12, height - 38, width - 12, height - 12, 0xD51A122B.toInt())
        context.drawText(textRenderer, Text.literal("ARRAY LIST: X " + number("ArrayListOffsetX") + "  Y " + number("ArrayListOffsetY")),
            24, height - 28, 0xFFDCC8F0.toInt(), false)
        context.drawText(textRenderer, Text.literal("TARGET: X " + number("TargetHudOffsetX") + "  Y " + number("TargetHudOffsetY")),
            width / 2 - 100, height - 28, 0xFFDCC8F0.toInt(), false)
        super.render(context, mouseX, mouseY, delta)
    }

    private fun drawWidget(context: DrawContext, x1: Int, y1: Int, x2: Int, y2: Int, selected: Boolean, label: String) {
        context.fill(x1, y1, x2, y2, if (selected) 0x664F2A75 else 0x443D2850)
        val edge = if (selected) 0xFFFF9BFF.toInt() else 0xFF9C6CCB.toInt()
        context.fill(x1, y1, x2, y1 + 1, edge)
        context.fill(x1, y2 - 1, x2, y2, edge)
        context.fill(x1, y1, x1 + 1, y2, edge)
        context.fill(x2 - 1, y1, x2, y2, edge)
        context.drawText(textRenderer, Text.literal(label), x1 + 4, y1 - 10, 0xFFBFA6D8.toInt(), false)
    }

    override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button)
        val x = mouseX.toInt()
        val y = mouseY.toInt()
        val targetX = (width - 154) / 2 + number("TargetHudOffsetX")
        val targetY = 34 + number("TargetHudOffsetY")
        val listX = width - 150 - number("ArrayListOffsetX")
        val listY = 92 + number("ArrayListOffsetY")
        val coords = "XYZ  128 / 64 / -32"
        val coordsX = textRenderer.getWidth(coords) / 2 + number("CoordinatesOffsetX")
        val coordsY = height - number("CoordinatesOffsetY")
        dragging = when {
            x in targetX..(targetX + (154 * scale("TargetHudScale")).toInt()) && y in targetY..(targetY + (58 * scale("TargetHudScale")).toInt()) -> Widget.TARGET_HUD
            x in (listX - 10)..(listX + (190 * scale("ArrayListScale")).toInt()) && y in (listY - 12)..(listY + (100 * scale("ArrayListScale")).toInt()) -> Widget.ARRAY_LIST
            x in (coordsX - (12 * scale("CoordinatesScale")).toInt())..(coordsX + ((textRenderer.getWidth(coords) + 12) * scale("CoordinatesScale")).toInt()) && y in (coordsY - (10 * scale("CoordinatesScale")).toInt())..(coordsY + (20 * scale("CoordinatesScale")).toInt()) -> Widget.COORDINATES
            else -> null
        }
        lastX = mouseX
        lastY = mouseY
        return dragging != null || super.mouseClicked(mouseX, mouseY, button)
    }

    override fun mouseDragged(mouseX: Double, mouseY: Double, button: Int, deltaX: Double, deltaY: Double): Boolean {
        val selected = dragging ?: return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY)
        val dx = (mouseX - lastX).toInt()
        val dy = (mouseY - lastY).toInt()
        when (selected) {
            Widget.ARRAY_LIST -> { change("ArrayListOffsetX", -dx); change("ArrayListOffsetY", dy) }
            Widget.TARGET_HUD -> { change("TargetHudOffsetX", dx); change("TargetHudOffsetY", dy) }
            Widget.COORDINATES -> { change("CoordinatesOffsetX", dx); change("CoordinatesOffsetY", -dy) }
        }
        lastX = mouseX
        lastY = mouseY
        return true
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        if (verticalAmount == 0.0) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
        val x = mouseX.toInt()
        val y = mouseY.toInt()
        val listX = width - 150 - number("ArrayListOffsetX")
        val listY = 92 + number("ArrayListOffsetY")
        val targetX = (width - 154) / 2 + number("TargetHudOffsetX")
        val targetY = 34 + number("TargetHudOffsetY")
        val coords = "XYZ  128 / 64 / -32"
        val coordsX = textRenderer.getWidth(coords) / 2 + number("CoordinatesOffsetX")
        val coordsY = height - number("CoordinatesOffsetY")
        val step = if (verticalAmount > 0) 0.05F else -0.05F
        when {
            x in targetX..(targetX + (154 * scale("TargetHudScale")).toInt()) && y in targetY..(targetY + (58 * scale("TargetHudScale")).toInt()) -> adjustScale("TargetHudScale", step)
            x in (listX - 10)..(listX + (190 * scale("ArrayListScale")).toInt()) && y in (listY - 12)..(listY + (100 * scale("ArrayListScale")).toInt()) -> adjustScale("ArrayListScale", step)
            x in (coordsX - 12)..(coordsX + textRenderer.getWidth(coords) + 12) && y in (coordsY - 10)..(coordsY + 20) -> adjustScale("CoordinatesScale", step)
            else -> return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
        }
        return true
    }

    override fun mouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button == 0 && dragging != null) {
            dragging = null
            runCatching { ConfigSystem.storeAll() }
            return true
        }
        return super.mouseReleased(mouseX, mouseY, button)
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if (keyCode == 256) {
            runCatching { ConfigSystem.storeAll() }
            client?.setScreen(ScallyClickGuiScreen())
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun shouldPause() = false
}
