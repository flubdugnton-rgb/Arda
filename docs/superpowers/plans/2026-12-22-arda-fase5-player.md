# Arda phase 5: player controls, implementation plan

**Goal:** replace the controls layer as in the spec, keeping the engines.
**Spec:** `docs/superpowers/specs/2026-12-22-arda-fase5-player-design.md`
**Constraint:** builds and tests only run in GitHub Actions; strings go to `values`, `values-pt-rBR`, `values-pt-rPT`.

1. **Rules** (`PlayerControlsRules.kt`, `PlayerControlsRulesTest.kt`): which tabs, which round buttons, which "More"
   rows, where focus lands, the remaining-time text. Add the test to the CI filter.
2. **State** (`PlayerUiState`, playback events): `playerTab`, show / dismiss events, held by the hide timer, cleared with
   the controls; choosing an episode in the tab opens the source list and Back returns to the tab.
3. **Controls** (`PlayerControls.kt`): title, timeline, round buttons, tabs row. The seek-only bar uses the same timeline.
4. **Tabs** (`PlayerTabPanels.kt`): Info, Cast, Episodes.
5. **More** (`PlayerMoreMenu.kt`): a `PlayerPopCard`.
6. **Wiring** (`PlayerScreen.kt`): focus, Back order, Skip and next-episode placement; delete the old dock.
7. **Check:** pictures of the real composables driven by key presses (`PlayerControlsPreviewTest`, Java 21), unit tests,
   APK, one fresh reviewer.

**Review focus:** live streams; a film with no cast; a series with no next episode; Back while a tab panel has focus; keys
held down while the controls appear; the pause screen appearing with the controls up.
