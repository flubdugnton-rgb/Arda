# Arda phase 4: one app

**Goal:** Nuvio's own home page is the TV's home screen (approved by the user on 2026-12-21).
**Spec:** `docs/superpowers/specs/2026-12-20-arda-design.md`, "Approaches considered".

- [x] `launcher/ArdaHome.kt`: HOME entry of its own, opens the last profile (PIN still asked), Back never leaves it,
      Home button returns to the top of Home from any screen.
- [x] Works with no network at power-on: shows after 5 s without the account, reloads when a network arrives.
- [x] `ui/newlook/home/AppsRow.kt`: apps row; order = Continue Watching, collections, apps, the rest (`AppsRowTest`).
- [x] Continue Watching whole on the first screen (`NewLookLayout.RowsTopEdge`), clock.
- [x] `core/launcher/HomeButtonHelper.kt` + `launcher/HomeSetupActivity.kt`; the helper targets the app (version 2).
- [x] CI builds the helper, bundles it, and drops the old Arda Home app (kept on branch `fase3-nuvio`).

**Known limit:** with "edge-to-edge hero" turned off, Continue Watching still only peeks onto the first screen.

**To check on the TV:** start-up time and memory on weaker TVs, power-on without Wi-Fi, Home during playback.
