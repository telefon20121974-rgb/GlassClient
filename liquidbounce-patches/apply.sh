#!/usr/bin/env bash
set -euo pipefail
ROOT="${1:?pass LiquidBounce checkout directory}"
python3 - "$ROOT" <<'PY'
from pathlib import Path
import sys

root = Path(sys.argv[1])

def replace_once(path, old, new):
    file = root / path
    text = file.read_text(encoding="utf-8")
    count = text.count(old)
    if count != 1:
        raise SystemExit(f"Expected exactly one occurrence in {path}, got {count}")
    file.write_text(text.replace(old, new, 1), encoding="utf-8")

# Replace the browser-backed ClickGUI entry point with the native Minecraft screen.
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/ModuleClickGui.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/ModuleClickGui.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)
(root / "src/main/kotlin/net/ccbluex/liquidbounce/features/module/modules/render/NativeClickGuiScreen.kt").write_text(
    (root.parent / "customization/liquidbounce-patches/NativeClickGuiScreen.kt").read_text(encoding="utf-8"),
    encoding="utf-8"
)

# Do not package the CEF/MCEF runtime or its HTTP helper.
build = root / "build.gradle.kts"
text = build.read_text(encoding="utf-8")
for line in [
    '    include(mcef)\n',
]:
    if line not in text:
        raise SystemExit(f"Required browser/theme build line not found: {line.strip()}")
    text = text.replace(line, "", 1)

build.write_text(text, encoding="utf-8")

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

# Remove the user-facing browser command; it has no purpose in the native build.
command = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClientBrowserSubcommand.kt"
command.write_text("""package net.ccbluex.liquidbounce.features.command.commands.client.client

import net.ccbluex.liquidbounce.features.command.brigadier.CmdLiteralScope

/** Browser command intentionally disabled in the native-only build. */
object CommandClientBrowserSubcommand {
    fun CmdLiteralScope.browser() = Unit
}
""", encoding="utf-8")

# Assert that the bundled CEF and browser theme are no longer part of the build.
check = build.read_text(encoding="utf-8")
if 'include(mcef)' in check:
    raise SystemExit("MCEF runtime is still included in the distributable")
print("Native UI patch applied; CEF runtime and browser theme bundling removed.")
PY
