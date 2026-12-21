# Arda Phase 2a — tvOS Home screen core — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the phase-1 placeholder with a working tvOS-style home: full-bleed Top Shelf hero (backdrop + official title logo), Continue Watching from Arda Player / Nuvio, a glass apps dock with all TV apps, tvOS focus motion, and a setup screen that grants TV-listings access and installs + enables the Home Button helper.

**Architecture:** `home/app` gets a small layered package: `data/` (pure parsers + Android repositories), `ui/theme` (design tokens, Inter), `ui/components` (focus card, glass), `ui/home` (screen + view model), `setup/` (permission + helper install). Pure logic lives in plain Kotlin classes with JVM unit tests; Android glue stays thin. Trailer playback in the hero is phase 2b (it needs Echo's YouTube extractor ported).

**Tech Stack:** As phase 1 + Coil 3.3.0 (images), androidx.lifecycle viewmodel-compose, Inter (OFL) TTF in `res/font`.

**Spec:** `docs/superpowers/specs/2026-12-20-arda-design.md` (section "Arda Home (launcher)"), reference frames taken from the user's tvOS 27 videos (see Visual reference).

## Global Constraints

- Package `app.arda.home`, minSdk 26, targetSdk 35; no Apple assets; Inter for all text.
- 60 fps focus moves on onn 4K / Chromecast GTV: no blur on scrolling content (glass = translucent fill + 1dp light stroke; real blur only on the static hero backdrop, API 31+).
- Everything reachable with D-pad only; Back on Home root does nothing; Home key while on Home scrolls to the top.
- Arda Player (`app.arda.player`) is the preferred Nuvio app, then `com.nuvio.tv.beacon`, then `com.nuvio.tv`.
- Strings in en + pt.

## Visual reference (from the tvOS 27 videos, 2026-12-21)

- Home: full-bleed artwork of the focused item fills the screen; a single **glass shelf** of app tiles sits near the bottom (tiles 16:9.6, radius 12dp at 1080p, white/brand art), focused tile scales up with soft shadow; clock + profile avatar at top right.
- Menus: floating glass pill tab bar at top center; selected tab = solid white pill with black text.
- Lists/settings: rounded rows; focused row = white pill, black text; unfocused = translucent.
- Motion: focus scale 1.0→1.08 (tiles) / 1.10 (cards), spring (damping 0.75, stiffness ~380), shadow grows with focus; hero cross-fade 600 ms; hero art slow drift.

## Review Focus

1. **No TV-listings permission granted** (Google TV denies by default) → Continue Watching row hidden, setup card shown in its place, app never crashes. Test in Task 4 (reducer with cwAvailable=false).
2. **Watch Next item from another app with no logo/backdrop** → hero falls back to poster art and the title text in Inter Bold. Test in Task 2 (b) and Task 4 (heroFor).
3. **Home key pressed while Arda is front** → focus returns to the first row, hero to the first item. Test in Task 4.
4. **Helper already installed and newer/equal** → not reinstalled; older → reinstalled; Arda Home uninstalled → helper lets Home through (phase 1). Test in Task 5.
5. **App uninstalled while on Home** → dock refreshes on `PACKAGE_REMOVED`, focus moves to a neighbour, no crash. Test in Task 3 (ordering keeps valid pins only) and Task 4 (index clamp).

---

### Task 1: Design tokens + Inter + focus card

**Files:**
- Create: `home/app/src/main/res/font/inter_regular.ttf`, `inter_medium.ttf`, `inter_semibold.ttf`, `inter_bold.ttf` (from google/fonts `ofl/inter`, with `OFL.txt` copied to `licenses/Inter-OFL.txt`)
- Create: `home/app/src/main/java/app/arda/home/ui/theme/ArdaTheme.kt` (`ArdaColors`, `ArdaType`, `ArdaShapes`, `ArdaMotion`)
- Create: `home/app/src/main/java/app/arda/home/ui/components/FocusCard.kt`, `Glass.kt`
- Test: `home/app/src/test/java/app/arda/home/ui/theme/ArdaMotionTest.kt`

**Interfaces:**
- Produces: `object ArdaMotion { const val TILE_FOCUS_SCALE = 1.08f; const val CARD_FOCUS_SCALE = 1.10f; const val HERO_CROSSFADE_MS = 600; fun focusScale(kind: FocusKind, focused: Boolean): Float }`, `enum class FocusKind { TILE, CARD }`.
- Produces: `@Composable fun FocusCard(kind: FocusKind, onClick: () -> Unit, onFocus: () -> Unit = {}, modifier: Modifier = Modifier, content: @Composable BoxScope.(focused: Boolean) -> Unit)` — spring scale, shadow 0→24dp, top-left specular gradient that shifts with last D-pad direction.
- Produces: `@Composable fun GlassSurface(modifier: Modifier, shape: Shape, content: @Composable () -> Unit)`.

- [ ] Write `ArdaMotionTest`: `focusScale(TILE,true)==1.08f`, `focusScale(CARD,true)==1.10f`, `focusScale(any,false)==1f`. Run `./gradlew :app:testDebugUnitTest` → FAIL.
- [ ] Implement tokens + components; colours: background `#000000`, primary text `#FFFFFF`, secondary `#EBEBF5` @60%, glass fill white @14%, glass stroke white @22%.
- [ ] Tests PASS; commit `home: tvOS design tokens, Inter and focus card`.

### Task 2: Continue Watching data (Watch Next)

**Files:**
- Create: `home/app/src/main/java/app/arda/home/data/CwItem.kt`, `WatchNextParser.kt`, `WatchNextRepository.kt`, `NuvioApps.kt`
- Test: `home/app/src/test/java/app/arda/home/data/WatchNextParserTest.kt`
- Modify: `home/app/src/main/AndroidManifest.xml` — `READ_EPG_DATA`, `READ_TV_LISTINGS`, `INTERNET`, `QUERY_ALL_PACKAGES`, `REQUEST_INSTALL_PACKAGES`

**Interfaces:**
- Produces: `data class CwItem(val pkg: String, val title: String, val subtitle: String?, val backdrop: String?, val poster: String?, val logo: String?, val progress: Float?, val engagedAt: Long, val intentUri: String?)`.
- Produces: `object WatchNextParser { fun parse(row: Map<String, String?>): CwItem?; fun order(items: List<CwItem>, preferred: List<String>): List<CwItem> }` — reads columns `package_name`, `title`, `episode_display_number`/`season_display_number`/`episode_title` (subtitle "T1:E3 · Title"), `poster_art_uri`, `thumbnail_uri`, `logo_uri`, `intent_uri`, `last_engagement_time_utc_millis`, `last_playback_position_millis`, `duration_millis`; **from `intent_uri` extras** (Arda Player/Nuvio put them there) takes `backdrop`, `logo`, `name` (`S.backdrop=`, `S.logo=`, `S.name=` in `intent:` URIs, URL-decoded). `order` = preferred packages first (in that order), each group newest `engagedAt` first.
- Produces: `class WatchNextRepository(context) { suspend fun load(): Result<List<CwItem>> }` → `Result.failure(SecurityException)` when the permission is missing.
- Produces: `object NuvioApps { val PREFERRED = listOf("app.arda.player", "com.nuvio.tv.beacon", "com.nuvio.tv") }`.

- [ ] Write tests: (a) Arda Player row with `intent:#Intent;...;S.backdrop=https%3A%2F%2Fimg%2Fb.jpg;S.logo=https%3A%2F%2Fimg%2Fl.png;S.name=Dune;end` → backdrop/logo/title decoded; (b) row without logo/backdrop/intent → `logo==null`, `backdrop==null`, `poster` from `poster_art_uri`, title from `title`; (c) progress = 600000/1200000 = 0.5f, duration 0 → null; (d) row with blank title and no `S.name` → null; (e) `order` puts `app.arda.player` items before `com.google.android.youtube.tv` even when older, newest-first within a package. Run → FAIL.
- [ ] Implement; tests PASS; commit `home: Continue Watching from Watch Next`.

### Task 3: Apps + dock order

**Files:**
- Create: `home/app/src/main/java/app/arda/home/data/TvApp.kt`, `AppsRepository.kt`, `DockOrder.kt`
- Test: `home/app/src/test/java/app/arda/home/data/DockOrderTest.kt`

**Interfaces:**
- Produces: `data class TvApp(val pkg: String, val label: String)`; `class AppsRepository(context) { fun load(): List<TvApp>; fun banner(pkg: String): Drawable?; fun launch(pkg: String): Boolean }` (LEANBACK_LAUNCHER, falling back to LAUNCHER; excludes `app.arda.home`, `app.arda.homebutton`).
- Produces: `object DockOrder { fun arrange(installed: List<TvApp>, pins: List<String>, seed: List<String>): List<TvApp> }` — pinned (in pin order, only installed) → seed apps (installed, not pinned) → the rest alphabetically. Seed = `app.arda.player, com.nuvio.tv.beacon, com.nuvio.tv, com.google.android.youtube.tv, com.netflix.ninja, com.disney.disneyplus, com.amazon.amazonvideo.livingroom, com.hbo.hbonow, com.spotify.tv.android`.
- Pins persisted in `SharedPreferences("dock")` key `pins` (comma list); phase 2a has no reorder UI.

- [ ] Tests: pins keep their order; an uninstalled pin is dropped; seed before the rest; rest sorted case-insensitively; no duplicates. FAIL → implement → PASS; commit `home: apps dock ordering`.

### Task 4: Home screen

**Files:**
- Create: `home/app/src/main/java/app/arda/home/ui/home/HomeState.kt` (pure reducer), `HomeViewModel.kt`, `HomeScreen.kt`, `TopShelf.kt`, `CwRow.kt`, `AppsDock.kt`, `TopBar.kt`
- Modify: `home/app/src/main/java/app/arda/home/HomeActivity.kt` (hosts `HomeScreen`, forwards `onNewIntent` Home → `HomeEvent.HomePressed`, refreshes on `onResume` and package broadcasts)
- Test: `home/app/src/test/java/app/arda/home/ui/home/HomeStateTest.kt`

**Interfaces:**
- Produces: `data class HomeState(val cw: List<CwItem>, val apps: List<TvApp>, val cwAvailable: Boolean, val focused: Focus, val scrollToTop: Int)`, `sealed interface Focus { data class Cw(val index: Int); data class App(val index: Int) }`, `fun reduce(state: HomeState, event: HomeEvent): HomeState`, events `Loaded(cw, apps, cwAvailable)`, `Focused(Focus)`, `HomePressed`.
- Hero rule: `fun heroFor(state): Hero` — focused CW item → its backdrop (else poster) + logo (else title text); focused app → app banner, label as text; empty → black.

- [ ] Tests: `HomePressed` sets focus to the first CW item (or first app when no CW) and increments `scrollToTop`; `Loaded` with fewer items clamps a focused index; `heroFor` falls back backdrop→poster and logo→title.
- [ ] Implement UI: layout at 1080p — hero fills screen with bottom gradient (black 0→85%), logo box max 640×220dp at left 80dp / bottom of hero area, subtitle line + progress bar under it; CW row of 16:9 `FocusCard(CARD)` 320×180dp with progress bar; `GlassSurface` dock (radius 28dp) of `FocusCard(TILE)` 200×120dp banners; top bar right: clock (Inter Medium 28sp) + profile circle placeholder; when `!cwAvailable` a glass card "Ativar Continue Assistindo" opens Setup.
- [ ] Tests PASS, CI build green; commit `home: tvOS home screen`.

### Task 5: Setup (permission + Home button helper)

**Files:**
- Create: `home/app/src/main/java/app/arda/home/setup/SetupActivity.kt`, `HelperInstaller.kt`, `HelperPolicy.kt`
- Modify: `home/app/src/main/AndroidManifest.xml` (SetupActivity; installer result receiver)
- Test: `home/app/src/test/java/app/arda/home/setup/HelperPolicyTest.kt`

**Interfaces:**
- Produces: `object HelperPolicy { fun shouldInstall(bundledVersion: Long, installedVersion: Long?): Boolean }` (install when not installed or older).
- Produces: `class HelperInstaller(context) { fun bundledVersion(): Long; fun installedVersion(): Long?; fun install(): Unit /* PackageInstaller session from assets/homebutton.apk */; fun openAccessibilitySettings() ; fun isEnabled(): Boolean }`.
- Setup screen (tvOS list style): 1) "Acesso ao Continue Assistindo" → `requestPermissions(READ_EPG_DATA, READ_TV_LISTINGS)`; if denied twice, show the adb command `adb shell pm grant app.arda.home com.android.providers.tv.permission.READ_EPG_DATA`; 2) "Botão Home" → install helper (Android's installer prompt) then open Accessibility; shows ✓ when enabled; 3) "Tela inicial padrão" → `Settings.ACTION_HOME_SETTINGS` (falls back to app details). Opened from a gear in the top bar and from the CW card.
- Phase-1 README warning about the helper is replaced by the setup flow.

- [ ] Tests: not installed → true; installed older → true; same/newer → false. FAIL → implement → PASS; commit `home: setup for TV listings access and Home button`.

### Task 6: Verify on CI + device

- [ ] Push; CI green (home unit tests incl. new ones, verify-apk).
- [ ] Ask the user to install the CI `arda-home` artifact and send a photo of Home with Arda Player having one item in Continue Watching.
