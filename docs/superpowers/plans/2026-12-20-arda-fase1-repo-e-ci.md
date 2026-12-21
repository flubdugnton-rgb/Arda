# Arda Phase 1 — Repo skeleton + CI building three APKs — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Arda repo builds, in GitHub Actions, three installable APKs — Arda Home (placeholder launcher), Arda Home Button (working accessibility helper bundled inside Home) and Arda Player (Nuvio Echo rebranded) — and publishes them as a Release on every `v*` tag.

**Architecture:** Two independent Gradle builds in one repo: `player/` is a hard-fork copy of Laking22/Nuvio-Echo (its own root, untouched toolchain); `home/` is a new Kotlin/Compose-for-TV build with modules `:app` (launcher) and `:homebutton` (helper), where `:app` bundles the helper APK as an asset. A single workflow builds both and verifies every APK with `aapt2 dump badging`.

**Tech Stack:** Gradle 8.13, AGP 8.13.2, Kotlin 2.3.0, Compose BOM 2026.05.01, androidx.tv tv-material 1.1.0-rc01, JDK 17, JUnit 4, GitHub Actions (ubuntu-latest, android-actions/setup-android).

**Spec:** `docs/superpowers/specs/2026-12-20-arda-design.md`

## Global Constraints

- License GPL-3.0 for the repo; `NOTICE` credits Veil (GPL-3.0, trbrnt), Nuvio Echo (GPL-3.0, Laking22), NuvioTV (GPL-3.0, NuvioMedia), Nuvio Beacon (GPL-3.0, antgash), BeaconHome (MIT, antgash, incl. Horizon Home Kit MIT), Inter font (OFL 1.1).
- Package ids: `app.arda.home`, `app.arda.homebutton`, `app.arda.player`. Player keeps `namespace = "com.nuvio.tv"` (no source moves); only `applicationId` changes.
- App labels: "Arda", "Arda Home Button", "Arda Player".
- minSdk 26 for home + homebutton (Android TV 8+); player keeps Echo's values.
- No secrets in git. CI writes `player/local.properties` from repo secrets; every secret is optional — a missing secret builds with an empty value, never fails the build.
- Release signing from secrets `ARDA_KEYSTORE_B64`, `ARDA_KEYSTORE_PASSWORD`, `ARDA_KEY_ALIAS`, `ARDA_KEY_PASSWORD`; when absent, CI signs with the debug key and names the release "unsigned-dev".
- Nothing from Apple is committed (fonts, icons, sounds).
- In-app updater of Player points at `flubdugnton-rgb/Arda`.

## Review Focus

1. **Home button with Arda Home uninstalled or disabled** → the helper must return `false` and let the TV handle Home (never trap the user). Test in Task 2.
2. **Double press of Home within 450 ms** → opens Recents; a press 451 ms+ later → opens Arda. Test in Task 2.
3. **Missing Supabase/TMDB secrets in CI** → build still succeeds, APK installs. Pinned by Task 4 running on a fork-like config (no secrets).
4. **Player installed next to official Nuvio / Nuvio Beacon** → distinct package id, no provider authority clash. Pinned by Task 3 verify step (authorities must not start with `com.nuvio.tv`).
5. **Homebutton APK missing from Home's assets** (helper build silently skipped) → Home build fails. Pinned by Task 1/2 verify (`unzip -l` must list `assets/homebutton.apk`).

---

### Task 1: Repo root + Arda Home placeholder launcher

**Files:**
- Create: `LICENSE` (GPL-3.0 text, copy from Veil), `NOTICE`, `README.md` (pt-BR first, en below), `.gitignore` (Android + `local.properties`, `*.jks`, `build/`, `.gradle/`)
- Create: `home/settings.gradle.kts` (`rootProject.name = "ArdaHome"`, include `:app`, `:homebutton`), `home/build.gradle.kts`, `home/gradle/libs.versions.toml` (versions from Tech Stack), `home/gradle/wrapper/*` + `gradlew` (Gradle 8.13, copy from Echo)
- Create: `home/app/build.gradle.kts`, `home/app/src/main/AndroidManifest.xml`, `home/app/src/main/java/app/arda/home/HomeActivity.kt`, `home/app/src/main/res/values/strings.xml`, `values-pt/strings.xml`, banner + icon drawables (simple Arda wordmark, vector)
- Create: `scripts/verify-apk.sh`

**Interfaces:**
- Produces: `HomeActivity` (exported, `MAIN` + `HOME` + `DEFAULT` + `LEANBACK_LAUNCHER`), component name `app.arda.home/.HomeActivity` used by the helper in Task 2.
- Produces: `scripts/verify-apk.sh <apk> <expectedPackage> <expectedLabel> [requiredZipEntry...]` → exit 0 / non-zero with message.

- [ ] **Step 1: Write `scripts/verify-apk.sh`** — uses `$ANDROID_HOME/build-tools/*/aapt2 dump badging`; fails unless `package: name='<expectedPackage>'` and `application-label:'<expectedLabel>'` appear, and each `requiredZipEntry` appears in `unzip -l`.
- [ ] **Step 2: Write the Home module** — `HomeActivity` shows a full-black Compose screen with "Arda" centered (Inter is phase 2; system font now). `uses-feature android.software.leanback required=false`, `touchscreen required=false`. `launchMode="singleTask"`, `stateNotNeeded="true"`, `excludeFromRecents="true"`.
- [ ] **Step 3: Verify (runs in CI, Task 4)** — `./gradlew :app:assembleRelease` then `scripts/verify-apk.sh home/app/build/outputs/apk/release/*.apk app.arda.home Arda assets/homebutton.apk` (passes after Task 2 lands).
- [ ] **Step 4: Commit** — `git commit -m "home: repo skeleton and placeholder launcher"`

### Task 2: Arda Home Button helper (port of beacon `homebutton/`)

**Files:**
- Create: `home/homebutton/build.gradle.kts` (application, `app.arda.homebutton`, versionCode 1, versionName "1")
- Create: `home/homebutton/src/main/AndroidManifest.xml` (as beacon's, package/target renamed; `<queries>` for `app.arda.home` and `com.google.android.apps.tv.dreamx`), `res/xml/service.xml` (identical flags to beacon), `res/values*/strings.xml` (`label`, `desc`; en + pt)
- Create: `home/homebutton/src/main/java/app/arda/homebutton/HomePressDetector.kt`, `HomeKeyService.kt`
- Create: `home/homebutton/src/test/java/app/arda/homebutton/HomePressDetectorTest.kt`
- Modify: `home/app/build.gradle.kts` — task `bundleHomeButton` depends on `:homebutton:assembleRelease`, copies the APK to `build/generated/arda-assets/homebutton.apk`; register that dir via `androidComponents.onVariants { it.sources.assets?.addStaticSourceDirectory(...) }` and make `merge*Assets` depend on it.

**Interfaces:**
- Produces: `class HomePressDetector(doublePressMs: Long = 450) { fun onHomeUp(downTime: Long, eventTime: Long): Action }`, `enum class Action { OPEN_HOME, OPEN_RECENTS }`.
- Produces: `object HomeTarget { const val PACKAGE = "app.arda.home"; const val HOME = "app.arda.home.HomeActivity"; const val AMBIENT = "app.arda.home.AmbientActivity" }` — later phases add `AmbientActivity`; until then `ambientOn()` returns false because the component is missing.
- Consumes: `app.arda.home/.HomeActivity` from Task 1.

- [ ] **Step 1: Write failing tests**

```kotlin
@Test fun firstPressOpensHome() = assertEquals(Action.OPEN_HOME, HomePressDetector().onHomeUp(1000, 1100))
@Test fun secondPressWithin450msOpensRecents() {
    val d = HomePressDetector(); d.onHomeUp(1000, 1100)
    assertEquals(Action.OPEN_RECENTS, d.onHomeUp(1549, 1600))
}
@Test fun secondPressAt450msOrLaterOpensHome() {
    val d = HomePressDetector(); d.onHomeUp(1000, 1100)
    assertEquals(Action.OPEN_HOME, d.onHomeUp(1550, 1650))
}
@Test fun thirdPressAfterDoubleStartsOver() {
    val d = HomePressDetector(); d.onHomeUp(1000, 1100); d.onHomeUp(1200, 1300)
    assertEquals(Action.OPEN_HOME, d.onHomeUp(1400, 1500))
}
```

- [ ] **Step 2: Run** `cd home && ./gradlew :homebutton:testDebugUnitTest` → FAIL (class missing).
- [ ] **Step 3: Implement `HomePressDetector`** (rule: `downTime - lastHomeUp < doublePressMs` → RECENTS and reset `lastHomeUp = 0`, else HOME and `lastHomeUp = eventTime`).
- [ ] **Step 4: Port `HomeKeyService` to Kotlin** — same behaviour as beacon's Java file: Home key only; `return false` when Arda Home is not installed/enabled (`beaconUsable` → `ardaUsable`); recents via `performGlobalAction(GLOBAL_ACTION_RECENTS)` fallback goHome; reopen Arda after `PACKAGE_REPLACED` of `app.arda.home`; stock-launcher redirect list (`com.google.android.tvlauncher/…MainActivity`, `com.google.android.apps.tv.launcherx/…HomeActivity`, `com.google.android.tungsten.setupwraith/…HomeActivity`); idle-screensaver logic kept, keyed to `HomeTarget.AMBIENT`. Never reads window content.
- [ ] **Step 5: Run tests** → PASS. Build `:app:assembleRelease`; `unzip -l` lists `assets/homebutton.apk`.
- [ ] **Step 6: Commit** — `git commit -m "homebutton: port beacon Home button helper"`

### Task 3: Arda Player = Nuvio Echo rebranded

**Files:**
- Create: `player/` = full copy of Laking22/Nuvio-Echo at its current `main` (without `.git`), recording the source commit SHA in `NOTICE`.
- Modify: `player/settings.gradle.kts` (`rootProject.name = "ArdaPlayer"`)
- Modify: `player/app/build.gradle.kts` — `full` flavor `applicationId = "app.arda.player"`; `GITHUB_OWNER = "flubdugnton-rgb"`, `GITHUB_REPO = "Arda"`; release signing reads `ARDA_*` env vars (fallback debug signing when absent, replacing the hard-coded `nuviotv.jks` passwords); `versionName = "0.1.0-arda"`, `versionCode = 1`.
- Modify: `player/app/src/main/res/values*/strings.xml` `app_name` → "Arda Player" (all locales).
- Modify: every `android:authorities` in `player/app/src/main/AndroidManifest.xml` → `${applicationId}.<suffix>` so nothing clashes with installed Nuvio.
- Modify: updater asset matching so it picks `ArdaPlayer-*.apk` from Arda releases.

**Interfaces:**
- Produces: APKs `player/app/build/outputs/apk/full/release/app-full-{armeabi-v7a,arm64-v8a,universal}-release.apk` (Echo's ABI splits kept).
- Produces: `player/local.properties` keys consumed from CI (Task 4): `NUVIO_SUPABASE_URL`, `NUVIO_SUPABASE_ANON_KEY`, `TMDB_API_KEY`, `TRAKT_CLIENT_ID`, `SIMKL_CLIENT_ID`, `MDBLIST_CLIENT_ID`, `PREMIUMIZE_CLIENT_ID`, `AVATAR_PUBLIC_BASE_URL`, plus Echo's DV7 defaults (`DOVI_*=true`, `DOVI_LIBDOVI_PREBUILT_ROOT=DV7/libdovi`).

- [ ] **Step 1: Copy Echo into `player/`** and commit untouched (`git commit -m "player: import Nuvio Echo <sha>"`) so the rebrand diff is reviewable on its own.
- [ ] **Step 2: Apply the rebrand edits listed above.**
- [ ] **Step 3: Verify (CI)** — `scripts/verify-apk.sh .../app-full-universal-release.apk app.arda.player "Arda Player"`; plus `aapt2 dump xmltree --file AndroidManifest.xml` shows no authority starting with `com.nuvio.tv`.
- [ ] **Step 4: Commit** — `git commit -m "player: rebrand Echo as Arda Player"`

### Task 4: GitHub Actions build + release

**Files:**
- Create: `.github/workflows/build.yml`
- Create: `scripts/write-player-props.sh` (writes `player/local.properties` from env; empty when unset)

**Interfaces:**
- Consumes: Tasks 1–3 Gradle commands and `scripts/verify-apk.sh`.
- Produces: Release assets `ArdaHome-<tag>.apk`, `ArdaPlayer-<tag>-arm64-v8a.apk`, `ArdaPlayer-<tag>-armeabi-v7a.apk`, `ArdaPlayer-<tag>-universal.apk` (helper ships inside ArdaHome).

- [ ] **Step 1: Write workflow** — triggers: `push` (branches `main`), `pull_request`, `push` tags `v*`, `workflow_dispatch`. Jobs `home` and `player` in parallel on ubuntu-latest: checkout (with LFS off), `actions/setup-java@v4` temurin 17, `android-actions/setup-android@v3`, NDK `29.0.14206865` for player, Gradle cache; decode keystore if `ARDA_KEYSTORE_B64` set; run tests (`home: ./gradlew :homebutton:testDebugUnitTest :app:assembleRelease`, `player: ./gradlew :app:assembleFullRelease`); run verify-apk; upload artifacts. Job `release` (only on `v*` tags) downloads artifacts, renames as above, creates the GitHub Release with `softprops/action-gh-release@v2`.
- [ ] **Step 2: Push to `main` on `flubdugnton-rgb/Arda`** (via git over HTTPS with the user's credentials; if none on this Mac, ask the user to authorize — through their Chrome on github.com — or to create a fine-grained token they enter themselves).
- [ ] **Step 3: Verify** — workflow run green for both jobs with **no secrets set**; artifacts downloadable.
- [ ] **Step 4: Tag `v0.1.0`** → Release with the four APKs appears.
- [ ] **Step 5: Commit** — `git commit -m "ci: build and release Arda APKs"`

### Task 5: Device smoke test (user, with Claude guiding)

- [ ] Install `ArdaHome` and `ArdaPlayer-universal` on the TV (Downloader or `adb install`).
- [ ] Arda Player opens, Nuvio add-ons install, a stream plays (sync/login works only once `NUVIO_SUPABASE_*` secrets are set — see open item).
- [ ] Arda shows as a Home option; helper can be installed from the APK asset (installer UI is phase 2; for now `adb install` the extracted helper) and switched on in Accessibility; Home key opens Arda; double press opens Recents.

## Open item for the user (not blocking the build)

Nuvio account login/sync needs Nuvio's Supabase URL + anon key as repo secrets (`NUVIO_SUPABASE_URL`, `NUVIO_SUPABASE_ANON_KEY`), and TMDB/Trakt keys likewise. Echo/Beacon don't publish them in source. Without them the Player builds and plays add-ons, but account login/sync stays off.
