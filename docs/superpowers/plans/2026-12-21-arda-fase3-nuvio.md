# Arda phase 3: Nuvio integration

**Goal:** switch Nuvio profiles from Arda Home, with Continue Watching following at once.

**Spec:** `docs/superpowers/specs/2026-12-20-arda-design.md`, delivery step 3 and "Launcher <-> Nuvio contract".

**Contract** (same shape as Nuvio Beacon's, whose Nuvio side isn't in its public source, so Arda Player's is written here):
- `content://<player package>.launcher/profiles`: `_id, name, color, avatar_uri, is_active, has_pin`.
- `call("switch_profile", id)` -> `result`: `ok | pin_required | not_found | failed`.
- Activity extras `com.nuvio.tv.extra.USE_ACTIVE_PROFILE` (skip "who's watching") and `.SHOW_PROFILES` (open it).

**Decisions (Claude's call)**
- Only `app.arda.home` may call, checked by `callingPackage`. Not a signature permission: test builds of the two apps are
  signed with different throwaway keys.
- A PIN never leaves the Player: a locked profile opens the Player's own picker. When it isn't known yet whether a
  signed-in profile has a PIN, it counts as locked.
- The Player closes its screens before a switch, so nothing of the old profile is saved into the new one.
- Not in this phase: Continue Watching from another TV without opening the Player; the row's long-press menu (phase 6).

## Tasks
1. Player: `LauncherAccess` (pure rules, tests), `LauncherProvider`, `PlayerActivities`, MainActivity extras.
2. Home: `Profile`/`ProfilesRepository` (tests), avatar button and panel, launches with USE_ACTIVE_PROFILE.
3. Home: observe the TV's Watch Next table, since the Player publishes after Home is already in front.
4. Home: one 1920x1080 design space for every size (a TV is 960x540 dp, so sizes came out doubled); tvOS type sizes.
5. CI: Player tests beside the APK build. Green, final review.

## Review focus
- No path around a PIN: provider, extras, cold start (active profile not read yet), signed-in but lock states unknown.
- Player missing, too old, or slow to answer: Home still opens and shows the last known profiles.
- Old profile's titles or progress landing in the new one.
- Back closes the panel and does nothing on Home itself; Home closes the panel.
- A package change and a Watch Next change at once: apps still load.
