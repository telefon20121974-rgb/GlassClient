# ScallyGram — Android migration

## Selected upstream
Use [exteraGram](https://github.com/exteraSquad/exteraGram), pinned as a Git submodule at `upstream/exteraGram`. The current pinned upstream commit is `b4d852f48f2734a0bee1a74a0939be621612262a` (release source 13.2.2).

Clone with:
```bash
git clone --branch scallygram --recurse-submodules https://github.com/telefon20121974-rgb/GlassClient.git
```

## License and attribution requirements
exteraGram is GPL-3.0-or-later with additional terms in its `ADDITIONAL_TERMS.md`. Preserve its copyright/source notices and license text. The modified app's About/legal screen must state that it is based on exteraGram and link to https://github.com/exteraSquad/exteraGram. Clearly mark ScallyGram as a modified independent version; do not use exteraGram's name, logo, or icon as ScallyGram branding. Review licenses of all bundled Telegram and third-party components separately.

## Migration tasks
1. Inspect the complete upstream project and all nested submodules.
2. Replace the former Minecraft/Fabric build with the Android Gradle project while retaining a recoverable history.
3. Set a unique ScallyGram application ID, namespace, app label, launcher assets, and project metadata.
4. Audit Firebase, analytics, crash reporting, API keys, maps services, plugin downloads, and other network behavior. Remove or disable services not intentionally adopted; use only newly generated credentials and the owner's own signing key.
5. Rebrand app-owned UI, settings, resources, and project metadata while preserving legally required upstream attribution.
6. Implement and test anti-delete/history and Ghost Mode; do not advertise behavior until verified.
7. Add Android CI, build a debug APK, and test installation and core messaging flows.

## Current state
The exteraGram source is linked as a pinned submodule, not yet merged into the repository root. No ScallyGram APK has been built. Former Minecraft/Fabric files remain until the Android migration is complete and verified.
