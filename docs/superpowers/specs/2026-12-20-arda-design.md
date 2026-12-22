# Arda — design

Date: 2026-12-20 · Repo: github.com/flubdugnton-rgb/Arda (empty today)

## Intent

Arda replaces the stock Android TV / Google TV home screen with one product that looks and
moves like Apple tvOS 26/27, and is built around Nuvio. The launcher and the Nuvio app must
feel like a single experience, not two apps. Everything the reference projects already do
must keep working: Arda is a new tvOS-style face on top of existing, proven code.

## Goals

- Launcher (Arda Home) with tvOS look, motion and focus behaviour, deeply tied to Nuvio.
- Media app (Arda Player) = Nuvio fork with every Nuvio Echo + Nuvio Beacon feature, fully
  restyled to tvOS, with a player that copies the Apple TV app's player as closely as possible.
- Keep all features of the references (list below).
- APKs built automatically in the Arda repo (GitHub Actions) and published as Releases.

## Non-goals

- iOS/tvOS/Windows builds. Android TV 8+ only (Google TV, Shield, onn, projectors).
- Shipping Apple assets: no SF Pro font, no Apple icons/sounds/wallpapers (license).
- A Play Store release.

## Anti-goals (failure even if it "works")

- Looks like Material/Google TV with rounded corners: it must read as tvOS at a glance.
- Janky focus or animations on mid-range boxes (onn 4K, Chromecast GTV). 60 fps on focus moves.
- Losing a feature the user relies on in beacon / Echo / Veil.
- Launcher and Player diverging visually.

## Constraints

- **License:** Veil, Nuvio Echo and NuvioTVbeacon are GPL-3.0 → Arda is GPL-3.0, source public,
  with credits/NOTICE for every project used. BeaconHome is MIT (keep its notice).
- **Font:** Inter (OFL) as the SF Pro stand-in, with tvOS sizes/weights/tracking.
- **Home button:** Android 13+ blocks Accessibility for sideloaded apps; the launcher must
  install its own small helper APK (beacon's approach) so the switch stays on.
- **No local Android toolchain** on the user's Mac → all builds run in GitHub Actions.
- **API keys:** TMDB works out of the box (build secret); user can set own TMDB + Gemini keys
  in Settings (as Echo does). Keys never committed.

## Approaches considered

> **Changed on 2026-12-21, after the user tried phase 3 on the TV: now B, one app.** A separate launcher felt empty
> next to Nuvio's own home, so that home *is* the launcher (`player/`, `launcher/ArdaHome.kt`). Page order set by the
> user: hero with Continue Watching right under it, collections, installed apps, then every other row. `home/` keeps
> only the Home button helper, which Android requires to be a separate app; it is bundled in and installed from the
> app. Where the sections below describe Arda Home as its own app, read them as features of this one.
> The two-app version stays on branch `fase3-nuvio`.

- **A — Two apps in one repo (first choice).** Arda Home (launcher) + Arda Player
  (Nuvio fork) talking through a content provider and Android TV Watch Next, like beacon.
  Most reuse; Player can keep rebasing on upstream Nuvio/Echo.
- B — One merged APK. Seamless, but a huge merge and hard to follow upstream Nuvio.
- C — Restyle beacon's Java launcher in place. Fastest start, but its plain-Java/View code
  can't reach tvOS-quality motion without a rewrite anyway.

## The pieces

Monorepo:

```
Arda/
  home/          Arda Home — launcher (Kotlin, Jetpack Compose for TV), package app.arda.home
  homebutton/    Arda Home Button — accessibility helper, bundled inside home as an asset
  player/        Arda Player — fork of Laking22/Nuvio-Echo, package app.arda.player
  design/        shared tvOS design tokens (colors, type scale, radii, motion curves) as a
                 Gradle module used by both apps
  .github/workflows/  build + release
  NOTICE, LICENSE (GPL-3.0), README (pt-BR + en)
```

### Arda Home (launcher)

Rewritten in Kotlin/Compose for TV; logic ported from BeaconHome (MIT) and Veil (GPL).

- **Top Shelf hero** (tvOS): full-bleed backdrop of the focused item; the title's official
  logo (TMDB `logos`, language-preferred, fallback to text in Inter Bold) instead of generic
  text; metadata line; after ~3 s resting, the trailer plays muted behind it (Echo's trailer
  code), cross-fading back on move.
- **Rows:** Continue Watching (from Nuvio via Watch Next + Arda Player provider), Streaming
  services (each with its own Nuvio-powered page and genres, from beacon), Live TV (channels +
  guide, from beacon LiveTV/nuvio-livetv), Collections, apps dock.
- **tvOS focus:** focused card scales ~1.1, lifts with soft shadow, specular highlight that
  follows D-pad direction (parallax tilt), spring animations; unfocused content dims slightly.
- **Top bar:** clock, Nuvio profile switcher (beacon), search, Control Center–style panel
  (profiles, settings, sleep, inputs).
- **Long-press menus** (tvOS context menu style): CW → details / mark watched / remove;
  app → open / move / remove.
- Keeps beacon/Veil features: profiles, appearance options, weather, ad-blocking DNS,
  screensaver, self-updater from Arda Releases, setup wizard, Home-button helper installer.

### Arda Home Button

Port of beacon `homebutton/`: single AccessibilityService that sends Home to Arda Home;
double-press Home opens recents; installed and updated by Arda Home itself.

### Arda Player (Nuvio fork)

Base: Laking22/Nuvio-Echo (trailers, intro loader, TMDB + Gemini keys, quality/audio parser,
glass UI). Then port NuvioTVbeacon's launcher patches: profiles content provider, launcher-
driven profile switch, instant Continue Watching publish, PKCE Trakt, cast headshots on pause.
Adds from the user's Reddit references: stream badges in source selection, collections
(AIOStreams-style setup), clearlogos everywhere.

Restyle to tvOS (home, details, search, library, settings, profile picker) using `design/`.

**Player UI = Apple TV app player:** minimal overlay; thin scrubber with elapsed/remaining at
bottom, title + logo above it; swipe/press down reveals Info / Languages (audio+subtitles) /
Episodes tabs as glass panels from the top; skip ±10 s; thumbnail preview while scrubbing
when the stream allows; everything fades after 3 s idle.

## Delivery order (each phase ends with installable APKs)

1. Repo skeleton, GPL/NOTICE, CI that builds all three APKs (Player = Echo rebranded only).
2. Arda Home core: hero with logo + trailer, CW row, apps dock, tvOS focus/motion, set as home
   + Home Button helper.
3. Nuvio integration: profiles provider + instant CW in Player; profile switcher in Home.
4. Apple TV-style player.
5. Player restyle: home, details, search, library, settings.
6. Streaming pages, Live TV + guide, collections, badges, remaining beacon/Veil features.

7. Veil extras: phone companion app (installer + remote setup) and the open-source TV app Store.

## Decisions made after review (marked "Claude's call" — user may override)

- **Scope = everything** the user listed: all of Veil (Shelf, Store, phone companion,
  ad-blocking, weather, screensaver, updater), all of BeaconHome (profiles, streaming pages,
  Live TV, appearance, dock, menus, updater, setup wizard; `windows/` install scripts are
  ported as Arda's PC installer), all of Echo + Nuvio Beacon. Phone companion + Store come last
  (phase 7) because they need a third client. (Claude's call on order.)
- **Player is a hard fork of Nuvio Echo** (copied into `player/`, history credited in NOTICE),
  not a patch queue: a full tvOS restyle can't be re-applied to every upstream release. Upstream
  fixes are cherry-picked by hand when useful. Beacon's launcher patches are ported onto it.
  (Claude's call.)
- **Backend:** keep exactly what Echo ships — Nuvio's Supabase for accounts/profiles/sync,
  TMDB, Trakt (PKCE, from beacon), Simkl, MDBList, Premiumize — with keys as GitHub secrets
  injected at build time, never committed. Gemini/TMDB user keys in Settings. (Claude's call.)
- **Existing data:** new package `app.arda.player` installs side by side; users log into their
  Nuvio account and add-ons/library/progress come back via Nuvio sync. No local migration.
  (Claude's call.)
- **Launcher ↔ Nuvio contract:** Arda Home talks to Arda Player first, and also works with
  Nuvio Beacon if installed (same provider shape, different authority), so the user can switch
  over gradually. Plain official Nuvio gets Watch Next only. (Claude's call.)
- **Replacing beacon/Veil:** Arda's setup wizard detects beacon/Veil Home-button helpers and
  asks the user to turn them off, so only one Home service is active. (Claude's call.)
- **Live TV data:** phase 6 uses beacon's existing public data source/worker; running our own
  copy of the pipeline is a later option. (Claude's call.)
- **References:** the builder watches the YouTube videos (keyframes) and reads the Reddit posts
  before phases 2, 4 and 6 to take motion values, badges, collections and clearlogo behaviour.

## Left to the builder

Exact spacing/timing values (match the reference videos), module layout inside each app,
which Veil vs beacon implementation to port when both exist (prefer the more stable one),
signing key handling in CI (generate a release keystore stored as a repo secret).
