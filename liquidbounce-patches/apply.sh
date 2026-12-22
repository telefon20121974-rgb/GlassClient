#!/usr/bin/env bash
# Native ScallyClient compatibility patch set for LiquidBounce 0.35.0.
# Includes the searchable native glass ClickGUI customization.
# Build includes compact glass UI, account/proxy tools, and bundled Simple Voice Chat 1.21.4.
set -euo pipefail
ROOT="${1:?pass LiquidBounce checkout directory}"
python3 - "$ROOT" <<'PY'
from pathlib import Path
import sys
import re

root = Path(sys.argv[1])

def replace_once(path, old, new):
    file = root / path
    text = file.read_text(encoding="utf-8")
    count = text.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one occurrence in {path}, got {count}")
    file.write_text(text.replace(old, new, 1), encoding="utf-8")

# Install the native drag-and-drop HUD editor.
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyPerformanceMode.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyPerformanceMode.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyProfileScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyProfileScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyHudEditorScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyHudEditorScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyAccountSwitcherScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyAccountSwitcherScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyProxyManagerScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyProxyManagerScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ScallyVoiceChatScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ScallyVoiceChatScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

# Replace the browser-backed ClickGUI entry point with the native Minecraft screen.
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ModuleClickGui.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ModuleClickGui.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/NativeClickGuiScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/NativeClickGuiScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

# Replace the browser-rendered HUD with a safe native-mode shell. The legacy HUD
# opened a Browser on ScreenEvent and dereferenced browserSettings before the
# BrowserReadyEvent, which cannot occur when the browser runtime is excluded.
module_hud = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ModuleHud.kt"
module_hud.write_text("""package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.nesting.Configurable
import net.ccbluex.liquidbounce.config.types.nesting.ToggleableConfigurable
import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.misc.HideAppearance.isDestructed
import net.ccbluex.liquidbounce.features.module.Category
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.integration.theme.component.components.minimap.MinimapComponent

/**
 * Browserless HUD shell for ScallyClient's native UI build.
 * The legacy LiquidBounce HUD is rendered by the removed browser backend.
 */
object ModuleHud : ClientModule("HUD", Category.RENDER, state = false, hide = true) {

    override val running
        get() = enabled && !isDestructed

    override val baseKey: String
        get() = "liquidbounce.module.hud"

    init {
        tree(Blur)
    }

    object Blur : ToggleableConfigurable(ModuleHud, "Blur", enabled = true) {
        val alphaBlendRange by floatRange("AlphaBlendRange", 0.0F..0.75F, 0.0F..1.0F)
    }

    val isBlurEffectActive
        get() = Blur.enabled && !(mc.options.hudHidden && mc.currentScreen == null)

    val themes = tree(Configurable("Themes"))

    val components = tree(Configurable("AdditionalComponents")).apply {
        tree(MinimapComponent)
    }

    fun updateThemes() {
        themes.inner.clear()
        themes.initConfigurable()
        themes.walkKeyPath()
    }

    private val nativeHudRender = handler<OverlayRenderEvent> { event ->
        if (!enabled || mc.player == null || mc.world == null || mc.options.hudHidden) return@handler

        val context = event.context
        val width = mc.window.scaledWidth
        val now = System.currentTimeMillis()
        if (now - lastActiveRefresh >= 120L) {
            cachedActiveModules = ModuleManager.filter { it.enabled && !it.hidden && it !== ModuleHud }
                .sortedBy { it.name }.take(14)
            lastActiveRefresh = now
        }
        cachedActiveModules.forEachIndexed { index, module ->
            val label = module.name
            val labelWidth = mc.textRenderer.getWidth(label)
            val rowWidth = labelWidth + 18
            val x = width - rowWidth - arrayListOffsetX
            val y = arrayListOffsetY + index * arrayListSpacing
            context.matrices.pushMatrix()
            context.matrices.translate(x.toFloat(), y.toFloat())
            context.matrices.scale(arrayListScale, arrayListScale)
            context.fill(0, -2, rowWidth, 11, 0xA9101E30.toInt())
            context.fill(rowWidth - 2, -2, rowWidth, 11, 0xFF65D7FF.toInt())
            context.drawText(mc.textRenderer, label, 8, 0, 0xFFEAF8FF.toInt(), false)
            context.matrices.popMatrix()
        }

        context.fill(7, 7, 142, 25, 0xA9101E30.toInt())
        context.fill(7, 7, 9, 25, 0xFF65D7FF.toInt())
        context.drawText(mc.textRenderer, "SCALLY TEAM", 15, 9, 0xFFEAF8FF.toInt(), false)
        context.drawText(mc.textRenderer, "${mc.currentFps} FPS", 15, 18, 0xFF8FD9F5.toInt(), false)

        val position = player.blockPos
        val coords = "XYZ " + position.x + " / " + position.y + " / " + position.z
        context.matrices.pushMatrix()
        context.matrices.translate((mc.textRenderer.getWidth(coords) / 2f + coordinatesOffsetX), (mc.window.scaledHeight - coordinatesOffsetY).toFloat())
        context.matrices.scale(coordinatesScale, coordinatesScale)
        context.drawCenteredTextWithShadow(mc.textRenderer, coords, 0, 0, 0xFFB8D7E8.toInt())
        context.matrices.popMatrix()
    }

    override fun onEnabled() = Unit

    override fun onDisabled() = Unit

    /** No browser tab exists in native mode. */
    fun reopen() = Unit

    fun disableBlur() {
        Blur.enabled = false
    }
}
""", encoding="utf-8")

# Add Pulse-style target card and confirmed hit marker to the native HUD.
module_hud_text = module_hud.read_text(encoding="utf-8")
module_hud_text = module_hud_text.replace(
    "import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent\n",
    "import net.ccbluex.liquidbounce.event.events.OverlayRenderEvent\n"
    + "import net.ccbluex.liquidbounce.event.events.EntityHealthUpdateEvent\n"
    + "import net.minecraft.entity.LivingEntity\n"
    + "import net.minecraft.util.hit.EntityHitResult\n"
    + "import net.minecraft.text.Text\n",
    1
)
module_hud_text = module_hud_text.replace(
    "    private val nativeHudRender = handler<OverlayRenderEvent> { event ->\n",
    "    private val targetHud by boolean(\"TargetHud\", true)\n"
    + "    private val hitMarker by boolean(\"HitMarker\", true)\n"
    + "    private val hitMarkerDuration by int(\"HitMarkerDuration\", 450, 100..1500)\n"
    + "    val targetHudOffsetX by int(\"TargetHudOffsetX\", 0, -300..300)\n"
    + "    val targetHudOffsetY by int(\"TargetHudOffsetY\", 0, -200..300)\n"
    + "    val arrayListOffsetX by int(\"ArrayListOffsetX\", 8, 0..200)\n"
    + "    val arrayListOffsetY by int(\"ArrayListOffsetY\", 8, 0..200)\n"
    + "    val arrayListSpacing by int(\"ArrayListSpacing\", 11, 8..20)\n"
    + "    val coordinatesOffsetX by int(\"CoordinatesOffsetX\", 7, 0..200)\n"
    + "    val coordinatesOffsetY by int(\"CoordinatesOffsetY\", 18, 0..200)\n"
    + "    val arrayListScale by float(\"ArrayListScale\", 1.0F, 0.5F..2.0F)\n"
    + "    val targetHudScale by float(\"TargetHudScale\", 1.0F, 0.5F..2.0F)\n"
    + "    val coordinatesScale by float(\"CoordinatesScale\", 1.0F, 0.5F..2.0F)\n"
    + "    private var cachedActiveModules = emptyList<net.ccbluex.liquidbounce.features.module.ClientModule>()\n"
    + "    private var lastActiveRefresh = 0L\n"
    + "    private var hitMarkerUntil = 0L\n"
    + "    private val healthUpdateHandler = handler<EntityHealthUpdateEvent> { event ->\n"
    + "        if (event.new < event.old && hitMarker && (mc.crosshairTarget as? EntityHitResult)?.entity === event.entity) hitMarkerUntil = System.currentTimeMillis() + hitMarkerDuration\n"
    + "    }\n\n"
    + "    private val nativeHudRender = handler<OverlayRenderEvent> { event ->\n",
    1
)
val_anchor = "        val context = event.context\n        val width = mc.window.scaledWidth\n"
val_insert = '''        val context = event.context
        val width = mc.window.scaledWidth
        val height = mc.window.scaledHeight
        if (targetHud) {
            val target = (mc.crosshairTarget as? EntityHitResult)?.entity as? LivingEntity
            if (target != null && target !== player && target.isAlive) {
                val cardWidth = 154
                val cardX = ((width - cardWidth) / 2 + targetHudOffsetX).coerceIn(0, (width - cardWidth).coerceAtLeast(0))
                val cardY = (34 + targetHudOffsetY).coerceIn(0, (height - 58).coerceAtLeast(0))
                context.matrices.pushMatrix()
                context.matrices.translate(cardX.toFloat(), cardY.toFloat())
                context.matrices.scale(targetHudScale, targetHudScale)
                context.fill(0, 0, cardWidth, 58, 0xD9101E30.toInt())
                context.fill(0, 0, cardWidth, 1, 0xFF65D7FF.toInt())
                context.drawText(mc.textRenderer, target.displayName, 9, 7, 0xFFF7EEFF.toInt(), false)
                val health = target.health.coerceAtLeast(0f)
                val maxHealth = target.maxHealth.coerceAtLeast(1f)
                context.drawText(mc.textRenderer, Text.literal("%.1f / %.1f HP".format(health, maxHealth)), 9, 22, 0xFFDCC8F0.toInt(), false)
                context.drawText(mc.textRenderer, Text.literal("ARMOR ${target.armor}"), 9, 34, 0xFFBFC9D8.toInt(), false)
                context.fill(9, 47, cardWidth - 9, 52, 0xFF23445A.toInt())
                context.fill(9, 47, 9 + ((cardWidth - 18) * (health / maxHealth).coerceIn(0f, 1f)).toInt(), 52, 0xFFB66CFF.toInt())
                context.matrices.popMatrix()
            }
        }
        if (hitMarker && System.currentTimeMillis() < hitMarkerUntil) {
            val cx = width / 2
            val cy = height / 2
            val color = 0xFFB7F0FF.toInt()
            context.fill(cx - 7, cy - 7, cx - 2, cy - 6, color)
            context.fill(cx - 7, cy - 7, cx - 6, cy - 2, color)
            context.fill(cx + 2, cy - 7, cx + 7, cy - 6, color)
            context.fill(cx + 6, cy - 7, cx + 7, cy - 2, color)
            context.fill(cx - 7, cy + 6, cx - 2, cy + 7, color)
            context.fill(cx - 7, cy + 2, cx - 6, cy + 7, color)
            context.fill(cx + 2, cy + 6, cx + 7, cy + 7, color)
            context.fill(cx + 6, cy + 2, cx + 7, cy + 7, color)
        }
'''
if val_anchor not in module_hud_text: raise SystemExit("Native HUD render anchor missing")
module_hud_text = module_hud_text.replace(val_anchor, val_insert, 1)
module_hud.write_text(module_hud_text, encoding="utf-8")

# Remove the obsolete CEF implementation from the compile source set as well as
# from the final archive. BrowserBackendManager is now backed by the native-mode stub.
cef_source_dir = root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/backend/backends/cef"
if not cef_source_dir.is_dir():
    raise SystemExit("Expected upstream CEF backend source directory")
cef_sources = list(cef_source_dir.glob("*.kt"))
if not cef_sources:
    raise SystemExit("Expected CEF backend Kotlin sources")
for cef_source in cef_sources:
    cef_source.write_text(
        "package net.ccbluex.liquidbounce.integration.backend.backends.cef\n",
        encoding="utf-8"
    )

# Keep the Browser API types referenced by legacy screens, but replace the CEF-backed
# manager with a no-op backend. This prevents class initialization from resolving
# the removed CefBrowserBackend while keeping unrelated client classes linkable.
browser_manager = root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/backend/BrowserBackendManager.kt"
browser_manager_text = browser_manager.read_text(encoding="utf-8")
for old in [
    "import net.ccbluex.liquidbounce.integration.backend.backends.cef.CefBrowserBackend\n",
]:
    if browser_manager_text.count(old) != 1:
        raise SystemExit("Expected CefBrowserBackend import exactly once")
    browser_manager_text = browser_manager_text.replace(old, "", 1)
browser_manager_text = browser_manager_text.replace(
    "import net.ccbluex.liquidbounce.integration.backend.browser.GlobalBrowserSettings\n",
    "import net.ccbluex.liquidbounce.integration.backend.browser.GlobalBrowserSettings\n"
    + "import net.ccbluex.liquidbounce.integration.backend.browser.Browser\n"
    + "import net.ccbluex.liquidbounce.integration.backend.browser.BrowserSettings\n"
    + "import net.ccbluex.liquidbounce.integration.backend.browser.BrowserViewport\n"
    + "import net.ccbluex.liquidbounce.integration.backend.input.InputAcceptor\n",
    1
)
old_backend = "    val browserBackend: BrowserBackend = CefBrowserBackend()"
new_backend = """    val browserBackend: BrowserBackend = object : BrowserBackend {
        override val isInitialized = false
        override var isAccelerationSupported = false
        override val browsers: List<Browser> = emptyList()

        override fun makeDependenciesAvailable(taskManager: TaskManager, whenAvailable: () -> Unit) = Unit
        override fun start() = Unit
        override fun stop() = Unit
        override fun update() = Unit

        override fun createBrowser(
            url: String,
            position: BrowserViewport,
            settings: BrowserSettings,
            priority: Short,
            inputAcceptor: InputAcceptor?
        ): Browser = error("Browser integration is disabled in ScallyClient native mode")
    }"""
if browser_manager_text.count(old_backend) != 1:
    raise SystemExit("Expected Cef browser backend initializer exactly once")
browser_manager_text = browser_manager_text.replace(old_backend, new_backend, 1)
old_skip = """    val isSkippingBrowser = System.getenv("LB_SKIP_BROWSER") == "true"
        || System.getProperty("net.ccbluex.liquidbounce.skip.browser") == "true"
"""
if browser_manager_text.count(old_skip) != 1:
    raise SystemExit("Expected browser skip flag exactly once")
browser_manager_text = browser_manager_text.replace(old_skip, "    val isSkippingBrowser = true\n", 1)
browser_manager.write_text(browser_manager_text, encoding="utf-8")

# The native client does not use browser-backed virtual screens. Remove the
# remaining MinecraftClient mixin hooks that initialize IntegrationListener.
mixin_client_path = "src/main/java/net/ccbluex/liquidbounce/injection/mixins/minecraft/client/MixinMinecraftClient.java"
replace_once(
    mixin_client_path,
    """import net.ccbluex.liquidbounce.integration.IntegrationListener;
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendManager;
import net.ccbluex.liquidbounce.integration.backend.browser.GlobalBrowserSettings;
""",
    ""
)
replace_once(
    mixin_client_path,
    """        // For debugging purposes, will be removed until we have a stable release
        if (Util.getOperatingSystem() == Util.OperatingSystem.WINDOWS) {
            if (BrowserBackendManager.INSTANCE.getBrowserBackend().isInitialized() &&
                    BrowserBackendManager.INSTANCE.getBrowserBackend().isAccelerationSupported()) {
                var accelerated = GlobalBrowserSettings.INSTANCE.getAccelerated();

                if (accelerated != null && accelerated.get()) {
                    titleBuilder.append(" | (UI Renderer Acceleration is ON");
                    // Hotkey only works when not in-game
                    if (this.world == null && this.player == null) {
                        titleBuilder.append(" - Toggle with F12");
                    }
                    titleBuilder.append(")");
                }
            }
        }

""",
    ""
)
replace_once(
    mixin_client_path,
    """    /**
     * Alternative input handler of [handleInputEvents] while being inside a client-side screen.
     * @param ci
     */
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/MinecraftClient;currentScreen:Lnet/minecraft/client/gui/screen/Screen;", ordinal = 4, shift = At.Shift.BEFORE), locals = LocalCapture.CAPTURE_FAILSOFT)
    private void passthroughInputHandler(CallbackInfo ci, @Local Profiler profiler) {
        if (this.overlay == null && this.player != null && this.world != null && IntegrationListener.isClientScreen(this.currentScreen)) {
            profiler.swap("Keybindings");

            if (ModuleAutoBreak.INSTANCE.getEnabled()) {
                this.handleBlockBreaking(this.options.attackKey.isPressed());
            }
        }
    }

""",
    ""
)
replace_once(
    mixin_client_path,
    """    @WrapWithCondition(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/MinecraftClient;attackCooldown:I", ordinal = 0))
    private boolean injectFixAttackCooldownOnVirtualBrowserScreen(MinecraftClient instance, int value) {
        // Do not reset attack cooldown when we are in the vr/browser screen, as this poses an
        // unintended modification to the attack cooldown, which is not intended.
        return !IntegrationListener.isClientScreen(this.currentScreen);
    }

""",
    ""
)

# Move the HTTP progress interceptor out of the removed MCEF package.
# The progress wrapper only needs OkHttp/Okio and is used by APIs, downloads,
# marketplace, account services, and the DJL download mixin.
(root / "src/main/kotlin/net/ccbluex/liquidbounce/api/core/OkHttpProgressInterceptor.kt").write_text("""/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidBounce is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidBounce. If not, see <https://www.gnu.org/licenses/>.
 */
package net.ccbluex.liquidbounce.api.core

import okhttp3.Interceptor
import okhttp3.MediaType
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer

/** Reports how much of a response body has been read. */
class OkHttpProgressInterceptor(private val progressListener: ProgressListener) : Interceptor {

    fun interface ProgressListener {
        fun update(bytesRead: Long, contentLength: Long, done: Boolean)
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        return response.newBuilder().body(ProgressResponseBody(response.body, progressListener)).build()
    }

    private class ProgressResponseBody(
        private val body: ResponseBody,
        private val progressListener: ProgressListener
    ) : ResponseBody() {

        private val source by lazy {
            object : ForwardingSource(body.source()) {
                private var totalBytesRead = 0L

                override fun read(sink: Buffer, byteCount: Long): Long {
                    val bytesRead = super.read(sink, byteCount)
                    if (bytesRead != -1L) {
                        totalBytesRead += bytesRead
                    }
                    progressListener.update(totalBytesRead, body.contentLength(), bytesRead == -1L)
                    return bytesRead
                }
            }.buffer()
        }

        override fun contentType(): MediaType? = body.contentType()

        override fun contentLength() = body.contentLength()

        override fun source(): BufferedSource = source
    }
}
""", encoding="utf-8")

old_import = "net.ccbluex.liquidbounce.mcef.listeners.OkHttpProgressInterceptor"
new_import = "net.ccbluex.liquidbounce.api.core.OkHttpProgressInterceptor"
for source_file in root.rglob("*"):
    if source_file.suffix not in {".kt", ".java"}:
        continue
    source_text = source_file.read_text(encoding="utf-8")
    if old_import in source_text:
        source_file.write_text(source_text.replace(old_import, new_import), encoding="utf-8")

# This adapter only implements the MCEF download progress interface and is
# unused after browser dependency startup is removed.
(root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/task/MCEFProgressForwarder.kt").write_text(
    "package net.ccbluex.liquidbounce.integration.task\n",
    encoding="utf-8"
)

# TaskProgressScreen must finish once startup tasks complete; checking the
# removed browser backend here would initialize CefBrowserBackend and crash.
replace_once(
    "src/main/kotlin/net/ccbluex/liquidbounce/integration/task/TaskProgressScreen.kt",
    """        if (taskManager.isCompleted && (BrowserBackendManager.browserBackend.isInitialized ||
                BrowserBackendManager.isSkippingBrowser)) {
            mc.setScreen(TitleScreen())
        }""",
    """        if (taskManager.isCompleted) {
            mc.setScreen(TitleScreen())
        }"""
)
task_screen = root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/task/TaskProgressScreen.kt"
task_text = task_screen.read_text(encoding="utf-8")
task_text = task_text.replace(
    "import net.ccbluex.liquidbounce.integration.backend.BrowserBackendManager\n",
    "",
    1
)
task_screen.write_text(task_text, encoding="utf-8")

# Browser-only client commands are not available in the native build.
client_command_path = "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClient.kt"
replace_once(
    client_command_path,
    '            .subcommand(CommandClientIntegrationSubcommand.integrationCommand())\n',
    ""
)
replace_once(
    client_command_path,
    '            .subcommand(CommandClientThemeSubcommand.themeCommand())\n',
    ""
)

# Break the FeatureSilentScreen <-> ModuleChestStealer Kotlin object initialization cycle.
# The mixins can touch FeatureSilentScreen before ModuleChestStealer is initialized.
# Let ModuleChestStealer finish first, then attach FeatureSilentScreen to its config tree.
replace_once(
    "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/player/cheststealer/ModuleChestStealer.kt",
    "        tree(FeatureSilentScreen)\n",
    ""
)
replace_once(
    "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/player/cheststealer/features/FeatureSilentScreen.kt",
    "    init {\n        tree(drawInventoryTag)\n    }",
    "    init {\n        tree(drawInventoryTag)\n        ModuleChestStealer.tree(this)\n    }"
)

# Do not package the CEF/MCEF runtime or its HTTP helper.
build = root / "build.gradle.kts"
text = build.read_text(encoding="utf-8")
for line in [
    '    includeModDependency("com.github.CCBlueX:mcef:${project.property("mcef_version")}")\n',
]:
    if line not in text:
        raise SystemExit(f"Required browser/theme build line not found: {line.strip()}")
    text = text.replace(line, "", 1)

build.write_text(text, encoding="utf-8")

# HttpClient is shared by non-browser features (e.g. player-head downloads).
# Keep its OkHttp client setup independent from the removed MCEF FileUtils helper.
http_client = root / "src/main/kotlin/net/ccbluex/liquidbounce/api/core/HttpClient.kt"
http_text = http_client.read_text(encoding="utf-8")
for old in [
    "import net.ccbluex.liquidbounce.mcef.utils.FileUtils as McefFileUtils\n",
    "        .build().also(McefFileUtils::setOkHttpClient)\n",
]:
    if http_text.count(old) != 1:
        raise SystemExit(f"Expected exactly one MCEF HttpClient reference: {old.strip()}")
    http_text = http_text.replace(old, "        .build()\n", 1) if "also(" in old else http_text.replace(old, "", 1)
http_client.write_text(http_text, encoding="utf-8")

# Prevent browser/theme startup and background browser initialization.
liquidbounce = root / "src/main/kotlin/net/ccbluex/liquidbounce/LiquidBounce.kt"
text = liquidbounce.read_text(encoding="utf-8")
blocks = [
    "        BrowserBackendManager.init()\n",
    "        ClientInteropServer.start()\n",
    "        ThemeManager.init()\n",
    "        ConfigSystem.load(MarketplaceManager)\n",
    "        ConfigSystem.load(ThemeManager)\n",
    "        ThemeManager.load()\n",
    "        IntegrationListener\n",
    "            BrowserBackendManager.makeDependenciesAvailable(this)\n",
    "        BrowserBackendManager.stop()\n",
]
for block in blocks:
    if block not in text:
        raise SystemExit(f"Expected startup/shutdown browser line not found: {block.strip()}")
    text = text.replace(block, "", 1)
liquidbounce.write_text(text, encoding="utf-8")

# Config callbacks can register additional roots while a config is being read.
# Iterate a stable snapshot so startup cannot abort with ConcurrentModificationException.
replace_once(
    "src/main/kotlin/net/ccbluex/liquidbounce/config/ConfigSystem.kt",
    "        for (configurable in configurables) { // Make a new .json file to save our root configurable\n",
    "        for (configurable in configurables.toList()) { // Make a new .json file to save our root configurable\n"
)

# Native build has no browser-backed theme runtime. Keep native HUD components,
# but prevent theme callbacks from touching ThemeManager while configs deserialize.
component_manager = root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/theme/component/ComponentManager.kt"
component_text = component_manager.read_text(encoding="utf-8")
component_text = component_text.replace(
    "import net.ccbluex.liquidbounce.integration.theme.ThemeManager\n",
    "",
    1,
)
old_components = """    val components: List<Component>
        get() = nativeComponents + ThemeManager.theme.components
"""
new_components = """    val components: List<Component>
        get() = nativeComponents
"""
if component_text.count(old_components) != 1:
    raise SystemExit("Expected exactly one theme-backed ComponentManager.components getter")
component_text = component_text.replace(old_components, new_components, 1)
old_get = """    fun getComponents(id: String?): List<Component> {
        if (id == null) {
            return components
        }

        val theme = ThemeManager.themes.find { it.metadata.id == id } ?: return emptyList()
        return theme.components
    }

    fun updateComponents() {
        // Might be necessary later on.
        // EventManager.callEvent(ComponentsUpdate(null, components))
        EventManager.callEvent(ComponentsUpdate(ThemeManager.theme.metadata.id, ThemeManager.theme.components))
    }
"""
new_get = """    fun getComponents(id: String?): List<Component> =
        if (id == null) nativeComponents else emptyList()

    // Theme synchronization is unavailable in the browserless native build.
    // In particular, do not mutate ConfigSystem roots during config deserialization.
    fun updateComponents() = Unit
"""
if component_text.count(old_get) != 1:
    raise SystemExit("Expected exactly one theme-backed ComponentManager lookup/update block")
component_text = component_text.replace(old_get, new_get, 1)
component_manager.write_text(component_text, encoding="utf-8")

# Script loading is omitted in the browserless/mobile build: the script engine
# is not guaranteed to be available on Android ARM and must not emit a startup error.
script_load = """        // Load user scripts
        runCatching(ScriptManager::loadAll).onFailure { error ->
            logger.error("ScriptManager was unable to load scripts.", error)
        }
"""
if text.count(script_load) == 1:
    text = text.replace(script_load, "", 1)
    liquidbounce.write_text(text, encoding="utf-8")

# DeepLearning's PyTorch JNI has no Android ARM build in the selected DJL version.
# Skip the optional engine on Android/ARM instead of attempting an impossible download.
deep_learning = root / "src/main/kotlin/net/ccbluex/liquidbounce/deeplearn/DeepLearningEngine.kt"
deep_text = deep_learning.read_text(encoding="utf-8")
deep_anchor = """    init {
        System.setProperty("DJL_CACHE_DIR", djlCacheFolder.absolutePath)
"""
deep_replacement = """    private val isAndroidArm = System.getenv("ANDROID_ROOT") != null ||
        System.getProperty("os.arch", "").lowercase(Locale.ENGLISH).let {
            it.contains("aarch64") || it.contains("arm64") || it.startsWith("arm")
        }

    init {
        if (isAndroidArm) {
            logger.info("[DeepLearning] Disabled: PyTorch native engine is unavailable on Android ARM.")
        } else {
            System.setProperty("DJL_CACHE_DIR", djlCacheFolder.absolutePath)
"""
if deep_text.count(deep_anchor) != 1:
    raise SystemExit("Expected DeepLearningEngine init anchor exactly once")
deep_text = deep_text.replace(deep_anchor, deep_replacement, 1)
deep_text = deep_text.replace(
    """        ModelHolster
    }

    @JvmStatic
""",
    """            ModelHolster
        }
    }

    @JvmStatic
""",
    1
)
deep_text = deep_text.replace(
    """    suspend fun init(task: Task) {
        this.task = task

        logger.info("[DeepLearning] Initializing engine...")
""",
    """    suspend fun init(task: Task) {
        this.task = task
        if (isAndroidArm) {
            this.task = null
            return
        }

        logger.info("[DeepLearning] Initializing engine...")
""",
    1
)
if "if (isAndroidArm)" not in deep_text or deep_text.count("this.task = null") < 1:
    raise SystemExit("DeepLearning Android guard was not applied")
deep_learning.write_text(deep_text, encoding="utf-8")

# Discord IPC requires a desktop Discord named pipe and is unavailable in PojavLauncher.
rich_presence = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/client/ModuleRichPresence.kt"
presence_text = rich_presence.read_text(encoding="utf-8")
presence_anchor = """    private fun connectIpc() {
        val ipcConfiguration = ipcConfiguration.getNow() ?: return
"""
presence_replacement = """    private fun connectIpc() {
        if (System.getenv("ANDROID_ROOT") != null ||
            System.getProperty("os.name", "").contains("Android", ignoreCase = true)) {
            doNotTryToConnect = true
            return
        }

        val ipcConfiguration = ipcConfiguration.getNow() ?: return
"""
if presence_text.count(presence_anchor) != 1:
    raise SystemExit("Expected RichPresence connectIpc anchor exactly once")
rich_presence.write_text(presence_text.replace(presence_anchor, presence_replacement, 1), encoding="utf-8")

# GitHub Actions source archives identify the branch as HEAD; there is no LiquidBounce
# release API build for this fork, so do not issue a guaranteed-404 update request.
client_update = root / "src/main/kotlin/net/ccbluex/liquidbounce/api/services/client/ClientUpdate.kt"
update_text = client_update.read_text(encoding="utf-8")
update_anchor = """    val update by AsyncLazy {
        runCatching {
"""
update_replacement = """    val update by AsyncLazy {
        if (LiquidBounce.clientBranch.equals("HEAD", ignoreCase = true)) {
            logger.info("Skipping upstream update check for this custom build.")
            return@AsyncLazy null
        }

        runCatching {
"""
if update_text.count(update_anchor) != 1:
    raise SystemExit("Expected ClientUpdate AsyncLazy anchor exactly once")
client_update.write_text(update_text.replace(update_anchor, update_replacement, 1), encoding="utf-8")

# The native client has no browser-backed theme runtime. The original Screen mixin
# still attempted to load and draw that theme on every screen, causing a crash
# because ThemeManager is intentionally not initialized without MCEF.
mixin_screen = root / "src/main/java/net/ccbluex/liquidbounce/injection/mixins/minecraft/gui/MixinScreen.java"
mixin_text = mixin_screen.read_text(encoding="utf-8")
for old in [
    "import net.ccbluex.liquidbounce.integration.theme.ThemeManager;\n",
    """    @Inject(method = "init(Lnet/minecraft/client/MinecraftClient;II)V", at = @At("TAIL"))
    private void objInit(CallbackInfo ci) {
        if (!LiquidBounce.INSTANCE.isInitialized()) {
            return;
        }

        ThemeManager.INSTANCE.loadBackground();
    }

""",
    """    @Inject(method = "init()V", at = @At("TAIL"))
    protected void init(CallbackInfo ci) {
        if (!LiquidBounce.INSTANCE.isInitialized()) {
            return;
        }

        ThemeManager.INSTANCE.loadBackground();
    }

""",
    """    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void renderBackgroundTexture(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (this.client != null && this.client.world == null && !HideAppearance.INSTANCE.isHidingNow()) {
            if (!LiquidBounce.INSTANCE.isInitialized()) {
                return;
            }

            if (ThemeManager.INSTANCE.drawBackground(context, width, height, mouseX, mouseY, delta)) {
                ci.cancel();
            }
        }
    }

"""
]:
    if mixin_text.count(old) != 1:
        raise SystemExit("Expected exactly one browser-theme hook in MixinScreen: " + old[:90].replace("\\n", " "))
    mixin_text = mixin_text.replace(old, "", 1)
mixin_screen.write_text(mixin_text, encoding="utf-8")

# DownloadingTerrainScreen inherits Screen.init() instead of declaring its own
# init method. Inject into Screen.init and guard the button to that one screen.
screen_import = "import net.minecraft.client.gui.screen.Screen;\n"
if mixin_text.count(screen_import) != 1:
    raise SystemExit("Expected Screen import exactly once in MixinScreen")
mixin_text = mixin_text.replace(
    screen_import,
    screen_import
    + "import net.minecraft.client.gui.screen.DownloadingTerrainScreen;\n"
    + "import net.minecraft.client.gui.widget.ButtonWidget;\n"
    + "import net.minecraft.screen.ScreenTexts;\n",
    1
)
hook_anchor = '    @Inject(method = "renderInGameBackground", at = @At("HEAD"), cancellable = true)\n'
if mixin_text.count(hook_anchor) != 1:
    raise SystemExit("Expected renderInGameBackground hook exactly once in MixinScreen")
button_hook = """    @Inject(method = "init()V", at = @At("TAIL"))
    private void scallyDownloadingTerrainProceedButton(CallbackInfo ci) {
        if ((Object) this instanceof DownloadingTerrainScreen
                && !HideAppearance.INSTANCE.isHidingNow()
                && this.client != null) {
            addDrawableChild(ButtonWidget.builder(ScreenTexts.PROCEED,
                    button -> this.client.setScreen(null))
                    .dimensions(this.width / 2 - 100, this.height / 4 + 132, 200, 20)
                    .build());
        }
    }

"""
mixin_text = mixin_text.replace(hook_anchor, button_hook + hook_anchor, 1)
mixin_screen.write_text(mixin_text, encoding="utf-8")

# The dedicated DownloadingTerrainScreen mixin targeted an inherited method,
# which Mixin cannot inject into on the subclass. Its behavior now lives in
# the guarded Screen.init hook above, so unregister the invalid mixin.
mixins_config = root / "src/main/resources/liquidbounce.mixins.json"
mixins_text = mixins_config.read_text(encoding="utf-8")
invalid_entry = '    "minecraft.gui.custom.MixinDownloadingTerrainScreen",\n'
if mixins_text.count(invalid_entry) != 1:
    raise SystemExit("Expected DownloadingTerrainScreen mixin entry exactly once")
mixins_config.write_text(mixins_text.replace(invalid_entry, "", 1), encoding="utf-8")
# Keep the removed mixin source inert as well, so no stale invalid injector is packaged.
(root / "src/main/java/net/ccbluex/liquidbounce/injection/mixins/minecraft/gui/custom/MixinDownloadingTerrainScreen.java").write_text(
    "package net.ccbluex.liquidbounce.injection.mixins.minecraft.gui.custom;\n",
    encoding="utf-8"
)

# Assert the browserless runtime has no remaining startup dependency on the removed backend.
task_progress_text = (root / "src/main/kotlin/net/ccbluex/liquidbounce/integration/task/TaskProgressScreen.kt").read_text(encoding="utf-8")
if "BrowserBackendManager" in task_progress_text:
    raise SystemExit("TaskProgressScreen still references the removed browser backend")
module_hud_text = module_hud.read_text(encoding="utf-8")
if "BrowserBackendManager" in module_hud_text or "BrowserReadyEvent" in module_hud_text:
    raise SystemExit("ModuleHud still references the removed browser runtime")
client_command_text = (root / client_command_path).read_text(encoding="utf-8")
for disabled_command in ["CommandClientIntegrationSubcommand", "CommandClientThemeSubcommand"]:
    if disabled_command in client_command_text:
        raise SystemExit(f"Browser-only command still registered: {disabled_command}")


# The invalid subclass mixin was removed; its guarded button hook now lives in MixinScreen.

# The theme reloader is also browser-theme-only; do not register it in native mode.
liquidbounce_path = root / "src/main/kotlin/net/ccbluex/liquidbounce/LiquidBounce.kt"
liquidbounce_source = liquidbounce_path.read_text(encoding="utf-8")
# LiquidBounce 0.35.0 initializes themes directly in prepareGuiStage; the
# older reloader hooks are not present in this upstream revision.
liquidbounce_source = liquidbounce_source.replace("import net.ccbluex.liquidbounce.integration.theme.ThemeManager\n", "")
if "ThemeManager." in liquidbounce_source:
    raise SystemExit("LiquidBounce startup still references the disabled ThemeManager")
liquidbounce_path.write_text(liquidbounce_source, encoding="utf-8")

# Remove browser-only command registration and leave a package-only source file.
client_command = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClient.kt"
client_text = client_command.read_text(encoding="utf-8")
browser_registration = '            .subcommand(CommandClientBrowserSubcommand.browserCommand())\n'
if client_text.count(browser_registration) != 1:
    raise SystemExit("Expected exactly one browser command registration")
client_command.write_text(client_text.replace(browser_registration, "", 1), encoding="utf-8")
if "CommandClientBrowserSubcommand" in client_command.read_text(encoding="utf-8"):
    raise SystemExit("Browser command still registered after patch")

command = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClientBrowserSubcommand.kt"
command.write_text("package net.ccbluex.liquidbounce.features.command.commands.client.client\n", encoding="utf-8")

# Apply visible ScallyClient branding without changing the internal mod id.
# fabric.mod.json is a Gradle template containing unexpanded $placeholders,
# so it is not valid JSON until processResources expands them. Patch text safely.
metadata_files = list((root / "src/main/resources").rglob("fabric.mod.json"))
if len(metadata_files) != 1:
    raise SystemExit(f"Expected exactly one fabric.mod.json under src/main/resources, got {len(metadata_files)}")
metadata_path = metadata_files[0]
metadata_text = metadata_path.read_text(encoding="utf-8")
for old, new in [
    ('"name": "LiquidBounce"', '"name": "ScallyClient"'),
    ('"description": "A free mixin-based injection hacked-client for Minecraft using the Fabric modding toolchain."', '"description": "ScallyClient — native Minecraft client with an integrated ClickGUI."'),
    ('"authors": [\n    "CCBlueX"\n  ]', '"authors": ["Scally Team"]'),
    ('"contributors": $contributors', '"contributors": ["Scally Team"]'),
]:
    if metadata_text.count(old) != 1:
        raise SystemExit(f"Expected exactly one metadata template field: {old[:50]}")
    metadata_text = metadata_text.replace(old, new, 1)
metadata_text = metadata_text.replace(
    '"suggests": {',
    '"suggests": {\n    "voicechat": "*",'
)
metadata_path.write_text(metadata_text, encoding="utf-8")

# Assert that the bundled CEF and browser theme are no longer part of the build.
check = build.read_text(encoding="utf-8")
if 'include(mcef)' in check:
    raise SystemExit("MCEF runtime is still included in the distributable")
print("Native UI patch applied; CEF runtime and browser theme bundling removed.")
PY
