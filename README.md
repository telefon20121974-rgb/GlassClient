# ScallyGram

**ScallyGram** is an independent Android Telegram client project.

The `scallygram` branch uses [exteraGram](https://github.com/exteraSquad/exteraGram) as its upstream Android source, pinned as a Git submodule at `upstream/exteraGram`. Clone with submodules enabled:

```bash
git clone --branch scallygram --recurse-submodules https://github.com/telefon20121974-rgb/GlassClient.git
```

## Project direction
- ScallyGram branding and an independently designed interface.
- Privacy features such as message history/anti-delete and Ghost Mode, subject to implementation and testing.
- Custom themes, fonts, interface settings, cache controls, emoji/sticker customization, and additional privacy options.

## Current status
The upstream source is now linked as a pinned submodule; it has **not** yet been copied into the repository's top level, rebranded, built, or packaged as an APK. The former Minecraft/Fabric files are retained for now to avoid destructive replacement before the Android project is migrated and verified.

## Upstream attribution and licensing
exteraGram is licensed under **GNU GPL-3.0-or-later** with additional terms in its `ADDITIONAL_TERMS.md`. ScallyGram must preserve the applicable source notices and display in its About/legal screen that it is based on exteraGram, with a link to https://github.com/exteraSquad/exteraGram. ScallyGram must be clearly identified as a modified, independent project and must not use the exteraGram name, logo, or app icon as its own branding.

See [SCALLYGRAM_MIGRATION.md](SCALLYGRAM_MIGRATION.md) for the next migration steps.
