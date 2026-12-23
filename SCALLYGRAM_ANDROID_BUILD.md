# ScallyGram Android build

The Android source is pinned in `upstream/exteraGram`. Build workflow: `.github/workflows/build.yml`.

## Required repository Actions secrets

Add these in GitHub → Settings → Secrets and variables → Actions → New repository secret:

- `TELEGRAM_APP_ID` — your own API ID from https://my.telegram.org
- `TELEGRAM_APP_HASH` — the matching API hash
- `MAPS_V2_API` — your own Google Maps Android API key

Do not copy credentials from exteraGram or another client. The workflow creates a temporary CI signing key for a debug artifact; it is not a permanent release key.

## Run

Open the Actions tab, choose **Build ScallyGram Android**, then **Run workflow** on branch `scallygram`. A successful run publishes the debug APK as the `ScallyGram-Android-debug` artifact for 14 days.

The workflow builds the Lite ARM64 debug variant. It does not yet complete the app-wide visual rebrand or constitute a release build. The upstream exteraGram attribution and applicable license notices must remain in the app.
