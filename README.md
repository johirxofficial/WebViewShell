# WebViewShell

A clean Android **WebView app template**. Point it at any website and you get an
app that feels native: no URL bar, no browser menu, no hand-offs to Chrome — just
the site, edge to edge.

### Everything you can customise lives in one file

```
app-config.properties      <-- the only file you edit
```

URL, app name, package name, version, logo, every colour and every behaviour
toggle. Nothing else needs to change — no Kotlin, no XML.

```properties
start_url=https://your-site.com
app_name=My App
app_id=com.yourname.myapp
version_code=1
version_name=1.0.0
```

<p align="left">
  <img alt="minSdk" src="https://img.shields.io/badge/minSdk-26-green">
  <img alt="targetSdk" src="https://img.shields.io/badge/targetSdk-35-green">
  <img alt="license" src="https://img.shields.io/badge/license-MIT-blue">
  <img alt="no sdk" src="https://img.shields.io/badge/third--party%20SDKs-0-brightgreen">
</p>

---

## One-click release from GitHub (no Android Studio)

You can ship a new app or a new version entirely from the GitHub website.

1. **Edit `app-config.properties`** — on GitHub open the file, click the pencil
   icon, and change `app_name`, `start_url`, `app_id`, `version_code`,
   `version_name`, colours, toggles — whatever you need. Commit the changes.
2. **Logo (optional)** — replace `app/src/main/res/drawable/logo.xml` with your
   own file (or upload a `logo.png`) and update `app_logo=` if the name changes.
3. Open the **Actions** tab → choose **Release Android App** in the left sidebar
   → click **Run workflow** → keep the branch on `main` → click **Run workflow**.
4. Wait about 3–5 minutes. The workflow validates the config, builds a signed
   release APK **and** AAB, checks them, and publishes a GitHub Release.
5. Open the **Releases** section of the repository and download:

   | Asset | What it is |
   |---|---|
   | `AppName-1.0.0.apk` | Install directly on an Android phone (Android 8.0+) |
   | `AppName-1.0.0.aab` | Upload to Google Play Console as an App Bundle |
   | `SHA256SUMS.txt` | SHA-256 checksums for both files |

The release is titled **`App Name v1.0.0`**, tagged **`v1.0.0`**, and its notes
show the package id, start page, version, signing mode and source commit.

### Workflow options

Both options are off by default, so a normal run publishes immediately.

| Option | Use it when |
|---|---|
| `dry_run` | You want to build and verify without publishing a release. Files are still available as a workflow artifact. |
| `overwrite_existing` | The release/tag for this version already exists and you really want to replace it. Otherwise the workflow stops and asks you to bump the version. |

### Version rules

- `version_code` — positive whole number. **Increase it for every release**
  (Play Store rejects an update with the same or lower code).
- `version_name` — a semantic version such as `1.0.0`, `2.3.1` or
  `2.0.0-beta.1`. Do **not** add a leading `v`; the tag is created as `v2.0.0`.
  Pre-release names (anything with `-`) are published as GitHub pre-releases.
- Every published version gets its own tag and release. If `v2.0.0` already
  exists, update `version_name` (e.g. `2.0.1`) and `version_code` before running
  again.

Every run also verifies that the app name, package id, version code and version
name from `app-config.properties` really ended up inside the APK, and checks the
APK signature with `apksigner`.

## Release signing

The workflow supports two signing modes:

| Mode | When it is used | Good for |
|---|---|---|
| **Release keystore** | All four signing secrets exist in the repository | Google Play and production releases |
| **Fallback debug key** | No signing secrets are configured (for example a fresh fork) | Testing and sideloading an APK straight away |

When all four signing secrets exist, the workflow signs the APK and AAB with
that key. If they are missing, it still works without any setup: it generates a
fallback debug keystore once and caches it per repository, so repeat builds stay
installable over each other. Release notes clearly mark those fallback builds,
and Google Play will **not** accept an app signed with a debug key.

Signing secrets are already configured on this repository. To rotate the key,
or to set up a fresh fork with your own key, follow the steps below.

### Add or replace your release key

Create a keystore once and keep it safe. If you lose it, you cannot update an app
that was published with it.

```bash
keytool -genkeypair -v -keystore release.keystore -alias release \
  -keyalg RSA -keysize 4096 -validity 10000
# Encode it as one line (Linux):
base64 -w 0 release.keystore > release.keystore.b64
# macOS: base64 -i release.keystore -o release.keystore.b64
```

Add these four **repository secrets** in GitHub:
**Settings → Secrets and variables → Actions → New repository secret**.

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | The contents of `release.keystore.b64` |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | `release` (or your alias) |
| `KEY_PASSWORD` | Key password (same as keystore password for PKCS12) |

Or with the GitHub CLI:

```bash
gh secret set KEYSTORE_BASE64 < release.keystore.b64
gh secret set KEYSTORE_PASSWORD
gh secret set KEY_ALIAS
gh secret set KEY_PASSWORD
```

Never commit `release.keystore` or its passwords — `.gitignore` already blocks
`*.jks`, `*.keystore` and `keystore.properties`. When `KEYSTORE_BASE64` exists
the next release run signs both the APK and AAB with your key automatically.

## The config file

Every key is optional in Gradle (a sensible default is used), but the release
workflow expects the required identity keys to be present.

| Key | Default | What it does |
|---|---|---|
| `start_url` | `https://example.com` | Website the app opens (must start with `http://` or `https://`) |
| `app_name` | `WebViewShell` | Name under the launcher icon and in Android settings (UTF-8 supported) |
| `app_id` | `com.webviewshell` | Package / application id — **use your own**, e.g. `com.yourname.yourapp` |
| `version_code` | `1` | Positive integer, bump on every release |
| `version_name` | `1.0.0` | Shown in Android settings; becomes release tag `v1.0.0` |
| `app_logo` | `logo` | Drawable name used for icon, splash and error screen (extension optional) |
| `color_brand` | `#4338CA` | Primary colour (buttons, progress, accents) |
| `color_brand_dark` | `#312E81` | Darker brand shade |
| `color_brand_light` | `#6366F1` | Lighter brand shade |
| `color_on_brand` | `#FFFFFF` | Text/icon colour on top of brand colour |
| `color_background` | `#FFFFFF` | App background |
| `color_text_primary` | `#111827` | Error screen title |
| `color_text_secondary` | `#6B7280` | Error screen body |
| `color_status_bar` | *(= brand)* | Status bar colour |
| `color_icon_background` | *(= brand)* | Adaptive icon background |
| `color_splash_background` | *(= brand)* | Splash screen background |
| `enable_pull_to_refresh` | `true` | Pull down to reload |
| `keep_audio_playing_in_background` | `true` | Audio/video keeps playing when app is backgrounded |
| `open_non_web_links_in_other_apps` | `false` | `false` keeps `tel:`/`mailto:`/`market:` links blocked; `true` opens them in other apps |
| `show_loading_bar` | `true` | Thin progress bar under the status bar |
| `allow_cleartext_traffic` | `true` | Allow plain `http://` sites; set `false` for a stricter release |
| `enable_pinch_zoom` | `false` | Pinch to zoom |

- Colours accept `#RGB`, `#RRGGBB` or `#AARRGGBB`.
- Booleans accept `true` / `false`.
- Text values are UTF-8, so app names in any language work. The release workflow
  falls back to the last part of `app_id` for download file names when an app
  name has no Latin characters.
- Keep one setting per line as `key=value`; do not put comments after a value.

### Changing the logo

1. Put your logo in `app/src/main/res/drawable/` as `logo.png` (512×512 PNG with
   transparent background and ~17% padding works well) or replace `logo.xml`
   with a vector.
2. Set `app_logo=logo.png` (or `app_logo=logo.xml`). The extension is optional.
3. Make sure only **one** file exists for that logo name — delete `logo.xml` if
   you upload `logo.png`, otherwise the build stops with a clear message.

### About the package name

`app_id` is what users and Google Play see. The Kotlin source stays in the
internal package `com.webviewshell` so you never have to refactor code — that is
a supported Android setup (namespace ≠ application id). If you *do* want the
source package renamed too, use Android Studio's *Refactor → Rename* on the
package and update `namespace` in `app/build.gradle.kts`.

## Local build

- **Android Studio**: open the folder, sync, Run. After editing
  `app-config.properties`, click **Sync Project with Gradle Files** (or rebuild).
- **Debug APK**:

  ```bash
  ./gradlew assembleDebug
  # app/build/outputs/apk/debug/app-debug.apk
  ```

- **Release APK + AAB** (debug-key fallback when no signing env vars are set):

  ```bash
  ./gradlew assembleRelease bundleRelease
  # app/build/outputs/apk/release/app-release.apk
  # app/build/outputs/bundle/release/app-release.aab
  ```

- **Release build with your keystore**:

  ```bash
  ANDROID_KEYSTORE_FILE=/path/to/release.keystore \
  ANDROID_KEYSTORE_PASSWORD=... \
  ANDROID_KEY_ALIAS=release \
  ANDROID_KEY_PASSWORD=... \
  ./gradlew assembleRelease bundleRelease
  ```

The **Build Check** workflow runs a debug build on every push and pull request,
verifies the generated APK against `app-config.properties`, and uploads the
debug APK as a workflow artifact.

## What works out of the box

| Feature | Status |
|---|---|
| Any website (`http`, `https`, SPAs, web apps) | ✅ |
| HTML5 video & audio, autoplay | ✅ |
| Fullscreen video (immersive, screen stays awake) | ✅ |
| Background audio when leaving the app | ✅ |
| Popups / `target="_blank"` / `window.open()` | ✅ same screen |
| File uploads (`<input type="file">`, multiple) | ✅ |
| Downloads (PDF, zip, images …) via DownloadManager | ✅ |
| Camera & microphone for WebRTC | ✅ |
| Geolocation | ✅ |
| Pull-to-refresh, back-button history, offline screen | ✅ |
| Adaptive icon, splash screen, flat native styling | ✅ |
| URL bar / tabs / browser menu / external hand-offs | ❌ by design |

## Project structure

```
WebViewShell/
├── app-config.properties                       # <-- the one file you edit
├── .github/
│   ├── scripts/read-config.sh                  # validates + reads config in CI
│   └── workflows/
│       ├── build.yml                           # debug build on push / PR
│       └── release.yml                         # one-click signed release
├── app/src/main/
│   ├── java/com/webviewshell/MainActivity.kt   # the whole app, ~400 lines
│   ├── res/drawable/logo.xml                   # default vector logo (replace it)
│   ├── res/layout/activity_main.xml            # WebView + progress + error + fullscreen
│   └── AndroidManifest.xml
└── app/build.gradle.kts                        # validates config, builds + signs
```

## How "stays in the app" works

`shouldOverrideUrlLoading` never hands web URLs to another app, so navigation
always happens inside the WebView. Popups are re-routed into the same screen.
Downloads go through Android's `DownloadManager` (a system service, not a
browser). Non-web schemes are blocked with a toast unless you flip
`open_non_web_links_in_other_apps`.

## Known WebView limits (not fixable from the app)

- **Google / Facebook "Sign in with"** is blocked inside embedded WebViews by the
  providers themselves. Use email/OTP login or Custom Tabs for those flows.
- **DRM video** (Netflix, Prime, Spotify) needs Widevine L1 + a native player.
- **`blob:` downloads** and file-system APIs need a JavaScript bridge.
- **Push notifications** need a native service.
- Some **payment gateways** refuse WebView user agents.

If your product depends on one of these, a WebView shell is the wrong tool —
use native screens or a Trusted Web Activity.

## Security notes

- SSL errors are cancelled, never bypassed.
- No `@JavascriptInterface` bridge is exposed; file/content access is off.
- Cleartext HTTP is allowed by default for compatibility — set
  `allow_cleartext_traffic=false` before publishing.
- Signing secrets stay in GitHub Actions secrets and are never written to the
  repository or logs. The keystore is decoded only inside the runner's temporary
  directory for the duration of the build.

## Troubleshooting

| Error | Fix |
|---|---|
| `app_id ... is not a valid Android application id` | Lowercase letters, digits and underscores only, at least two segments: `com.yourname.yourapp`. |
| `version_name ... is not valid` | Use numbers and dots like `1.0.0`; no leading `v`, no spaces. |
| `version_code ... must be a whole number` | Use a positive integer such as `3`. |
| `start_url ... must start with http:// or https://` | Include the full scheme, e.g. `https://your-site.com`. |
| `app_logo = "..." was not found` | The drawable doesn't exist in `app/src/main/res/drawable/`. |
| `matches more than one file` | Keep only one logo file per name (e.g. `logo.png` **or** `logo.xml`). |
| `'-' is not a valid file-based resource name character` | Android resource file names may only use lowercase `a-z`, `0-9`, `_`. Rename `my-logo.png` → `my_logo.png`. |
| `Release v1.0.0 already exists` | Bump `version_name` and `version_code`, or run the workflow with `overwrite_existing=true`. |
| `Incomplete signing secrets` | Add all four signing secrets or remove all four. |
| Release build is signed with a debug key | Add the four signing secrets, then run the workflow again with a new version (or `overwrite_existing=true`). |
| Launcher icon looks cropped or tiny | Use a 512×512 PNG with ~17% transparent padding and artwork in the centre 66%. |
| New config values not applied locally | Android Studio: **Sync Project with Gradle Files**, then rebuild. |

The build checks the config for you, so most mistakes fail fast with a readable
message instead of a stack trace.

## License

[MIT](LICENSE) © 2026 johirxofficial

Not affiliated with Google. "Android" and "WebView" are trademarks of Google LLC.
