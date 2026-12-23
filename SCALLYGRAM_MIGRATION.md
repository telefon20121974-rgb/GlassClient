# ScallyGram — Android migration

## Goal
Turn this repository into **ScallyGram**, an Android Telegram client based on the AyuGram4A/exteraGram codebase, subject to a source and license audit.

## Current state
- Working branch: `scallygram`.
- The current repository contents are a Minecraft Fabric mod, not an Android application.
- No Telegram client source has been imported yet.
- Existing Minecraft files are intentionally retained until the Android source archive is available and the replacement can be made safely.

## Planned migration
1. Import the selected AyuGram4A source snapshot and inspect its exact license files and additional terms.
2. Preserve required upstream copyright and license notices; verify GPL compatibility before combining code.
3. Replace the Minecraft build with the Android/Gradle project and configure a unique ScallyGram application ID, namespace, app label, and resources.
4. Audit Firebase, analytics, crash reporting, AyuSync, API keys, and other network services. Remove or disable services that are not intentionally adopted; never reuse upstream secrets, signing keys, or API credentials.
5. Rebrand app-owned UI, settings, resources, and project metadata as ScallyGram while retaining legally required upstream attribution.
6. Implement and test privacy features (anti-delete/history and Ghost Mode) against the imported source; do not claim a feature works until verified.
7. Add CI build and produce a debug APK; configure release signing only with the owner's own keystore.

## Required input
A ZIP archive of the chosen AyuGram4A source version is needed for a complete source migration. The GitHub file editor can update individual text files but cannot safely transplant the full Android source tree from a large upstream repository.

## Safety rule
Do not delete the existing project tree or publish an APK until the Android source, license obligations, build configuration, and privacy/network behavior have been checked.
