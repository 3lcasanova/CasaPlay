# CasaPlay · notes for Claude

Creator name to use in apps and projects: 𝐂𝓪sΔηⓞשα. SwiftUI media player and daily hub for tvOS, iOS and iPadOS.

## Working rules
- ALWAYS show the user a mock-up (an image of the screen) FIRST for any new or changed UI, and wait for their OK before building, pushing or sending an app/APK. Never build UI first.
- Cloud sessions have no Swift toolchain. CI (GitHub Actions, macOS) is the compiler: push, then `gh run list --branch version/v1.15-aether-trailers`. Rerun cancelled jobs with `gh run rerun <id> --failed`.
- Branch: `version/v1.15-aether-trailers` (cloud checkout is `v115`: `git push -q origin v115:version/v1.15-aether-trailers`).
- Never commit or print `Config/Secrets.xcconfig` (git-ignored: TMDB/TVDB/OMDb/OpenSubtitles keys, Xtream login, add-on link). On the Mac it lives at `~/Developer/CasaPlay/Config/Secrets.xcconfig`; never touch it.
- The cloud session cannot reach the user's Mac or Apple TV (Remote Control folders show "not available"). Give the user copy-paste commands; do not claim an install happened.

## Build, install, launch: Apple TV "CASA"
Mac project: `~/Developer/CasaPlay`. Apple TV device id `00008110-001949863C21801E`. Bundle id `com.casanova.CasaPlay.tvOS`. Signing team override (Personal Team): `DEVELOPMENT_TEAM=WRPJR8BTHV` (project.yml's own team `76EZT8Q7AK` is not signed in on the Mac; do not edit project.yml for this).

```bash
cd ~/Developer/CasaPlay
git pull origin version/v1.15-aether-trailers     # check: git log --oneline -1 matches the latest commit
~/.local/xcodegen/xcodegen/bin/xcodegen generate  # must be the complete install (ships SettingPresets)
xcodebuild -project CasaPlay.xcodeproj -scheme CasaPlay-tvOS \
  -destination 'platform=tvOS,id=00008110-001949863C21801E' \
  DEVELOPMENT_TEAM=WRPJR8BTHV -allowProvisioningUpdates build
APP=$(xcodebuild -project CasaPlay.xcodeproj -scheme CasaPlay-tvOS -destination 'platform=tvOS,id=00008110-001949863C21801E' DEVELOPMENT_TEAM=WRPJR8BTHV -showBuildSettings 2>/dev/null | awk -F' = ' '/ TARGET_BUILD_DIR /{d=$2} / FULL_PRODUCT_NAME /{p=$2} END{print d"/"p}')
xcrun devicectl device install app --device 00008110-001949863C21801E "$APP"
xcrun devicectl device process launch --device 00008110-001949863C21801E com.casanova.CasaPlay.tvOS
```

- Install the xcodegen release if missing: unzip `https://github.com/yonaskolb/XcodeGen/releases/latest/download/xcodegen.zip` into `~/.local/xcodegen` (binary at `~/.local/xcodegen/xcodegen/bin/xcodegen`).
- Application-identifier mismatch on install: delete CasaPlay from the Apple TV (Settings > Apps) or `xcrun devicectl device uninstall app --device 00008110-001949863C21801E com.casanova.CasaPlay.tvOS`, then install again.
- Apple TV must be awake and on the same Wi-Fi. Personal Team profiles expire after about 7 days; rebuild and reinstall.
- Verify the right target: the install output must show `bundleID: com.casanova.CasaPlay.tvOS` (`com.casanova.CasaPlay` is the iPhone/iPad app).
- The Mac may hold stashed local edits (`git stash list`, `mac-local-changes`); do not discard them.

## iPhone and iPad
`bash Scripts/install-iphone.sh` / `bash Scripts/install-ipad.sh` (device connected, unlocked, trusted, Developer Mode on). Bundle id `com.casanova.CasaPlay`. Name a device with `IPAD="name"`; add `DEVELOPMENT_TEAM=WRPJR8BTHV` if signing complains.

## Behaviour worth remembering
- IPTV (Xtream, mybunny.tv) login comes from Secrets.xcconfig and is re-added at every launch if missing (`ServerCenter.installPersonalServers`). Live streams need the VLC User-Agent (`XtreamProvider.playerHeaders`); Apple's player plays them, Aether is the fallback. Channel lists are cached 10 minutes and warmed at launch.
- tvOS UI: top pill bar (`KairoTopBar`), section content is a `.focusSection()`, palette in `Design/Kairo.swift` (black + gold `#f0a040`, matches the app icon).
- Subtitle style persists in UserDefaults (`SubtitleStyle.load/save`).

## Android TV / Google TV (AndroidTV/)
Kotlin + Jetpack Compose + Media3, package `com.casanova.casaplaytv`. Same black + gold look; sections match the iPhone app: Home (ON NOW hero, recent channels, Live & tonight, News briefing, trending, cinematic backdrop; no preview video), TV & IPTV, Movies, Series, News (grouped stories), Sports (ESPN, spoiler-free), Extensions (add-on links), Servers (IPTV login), Profile (name, subtitle choices). Movies/Series browse TMDB only; add-on streams are not played yet. Streams use the VLC user agent and follow https-to-http redirects, `.ts` fallback.
- Keys: `bash Scripts/android-secrets.sh` writes git-ignored `AndroidTV/secrets.properties` from `Config/Secrets.xcconfig`. Never commit it or an APK built with it (the login is inside).
- The cloud machine can build it: Android SDK in `/home/user/android-sdk` (cmdline-tools, platform 35, build-tools 35.0.0), `export ANDROID_HOME=/home/user/android-sdk; cd AndroidTV && ./gradlew --no-daemon :app:assembleDebug` -> `app/build/outputs/apk/debug/app-debug.apk`. CI: `.github/workflows/android.yml` (no keys in that APK).
- Install: enable Developer options + ADB debugging (network) on the Google TV, `adb connect <tv-ip>:5555`, `adb install -r app-debug.apk`; or sideload with the Downloader app.
