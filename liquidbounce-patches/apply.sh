#!/usr/bin/env bash
# Native ScallyClient compatibility patch set for LiquidBounce 0.35.2.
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

# Remove browser-only event classes from EventManager's eager event registry.
# These classes are supplied by the browser integration, which is intentionally excluded.
event_manager_files = list((root / "src/main/kotlin").rglob("EventManager.kt"))
if len(event_manager_files) != 1:
    raise SystemExit(f"Expected exactly one EventManager.kt, got {len(event_manager_files)}")
event_manager = event_manager_files[0]
event_text = event_manager.read_text(encoding="utf-8")
for event_name in ("BrowserReadyEvent", "BrowserUrlChangeEvent"):
    import_line = f"import net.ccbluex.liquidbounce.event.events.{event_name}\\n"
    if event_text.count(import_line) != 1:
        raise SystemExit(f"Expected exactly one import for {event_name}")
    event_text = event_text.replace(import_line, "", 1)
    registry_line = f"    {event_name}::class.java,\\n"
    if event_text.count(registry_line) != 1:
        raise SystemExit(f"Expected exactly one registry entry for {event_name}")
    event_text = event_text.replace(registry_line, "", 1)
event_manager.write_text(event_text, encoding="utf-8")

# Remove browser-only command registration and leave a package-only source file.
client_command = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClient.kt"
client_text = client_command.read_text(encoding="utf-8")
browser_registration = '            .subcommand(CommandClientBrowserSubcommand.browserCommand())\n'
if client_text.count(browser_registration) != 1:
    raise SystemExit("Expected exactly one browser command registration")
client_command.write_text(client_text.replace(browser_registration, "", 1), encoding="utf-8")

command = root / "src/main/kotlin/net/ccbluex/liquidbounce/features/command/commands/client/client/CommandClientBrowserSubcommand.kt"
command.write_text("package net.ccbluex.liquidbounce.features.command.commands.client.client\n", encoding="utf-8")

# Apply visible ScallyClient branding without changing the internal mod id.
# The id remains "liquidbounce" because mixins/configuration may depend on it.
import json
metadata_files = list((root / "src/main/resources").rglob("fabric.mod.json"))
if len(metadata_files) != 1:
    raise SystemExit(f"Expected exactly one fabric.mod.json under src/main/resources, got {len(metadata_files)}")
metadata_path = metadata_files[0]
metadata = json.loads(metadata_path.read_text(encoding="utf-8"))
metadata["name"] = "ScallyClient"
metadata["description"] = "ScallyClient — native Minecraft client with an integrated ClickGUI."
metadata["authors"] = ["ScallyClient Team"]
metadata_path.write_text(json.dumps(metadata, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

# Assert that the bundled CEF and browser theme are no longer part of the build.
check = build.read_text(encoding="utf-8")
if 'include(mcef)' in check:
    raise SystemExit("MCEF runtime is still included in the distributable")
print("Native UI patch applied; CEF runtime and browser theme bundling removed.")
PY
