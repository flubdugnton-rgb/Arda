# Arda phase 2b: trailers in the Top Shelf

**Goal:** after 3 s resting on a Continue Watching title, its trailer plays muted behind the logo, then the backdrop returns.

**Spec:** `docs/superpowers/specs/2026-12-20-arda-design.md`, Home hero.

**Approach (Claude's call):** Cinemeta (public, no key) maps the title's IMDb id to YouTube ids; YouTube's own embedded
player shows them in a WebView. Not ported from Echo: its YouTube stream extractor and IMDb source, which work by posing
as other clients. IMDb answers 403 to a client that says it is Arda. Cost: heavier than ExoPlayer, needs a
WebView on the TV, no trailer when a video forbids embedding or the title has no IMDb id.

## Tasks
1. `data/TitleRef.kt` (IMDb id + movie/series from the Watch Next extras), `CwItem.titleRef`, `Hero.trailer`. Tests.
2. `data/TrailerRepository.kt`: Cinemeta ids, at most 3; caches answers and 404s, never network errors. Parser tests.
3. `ui/home/TrailerPlayback.kt`: playing / error → next / ended. Tests.
4. `ui/home/TrailerPlayer.kt`: WebView; revealed only once playing; TopShelf shows it under the gradients.
5. Settings row "Trailers on the home screen"; off by default on low-RAM devices.
6. CI green, final review.

## Review focus
- Focus moves before 3 s, or while a lookup runs: no late trailer for the old title.
- Arda leaves the foreground: the player is destroyed.
- WebView missing, or its renderer dies: backdrop stays, launcher survives.
- The WebView never takes D-pad focus.
- No network, title without trailer, video that can't be embedded: backdrop stays.
