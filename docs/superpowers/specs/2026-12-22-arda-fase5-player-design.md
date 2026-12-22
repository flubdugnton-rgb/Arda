# Arda, phase 5: the Apple TV style player

**Why:** the player is the last big screen that still looks like the original app. Approved by the owner on 2026-12-22.

**Scope:** only the controls layer changes. The video engines (ExoPlayer, mpv) and every existing function stay.

## On screen
- Bottom left: the title's logo (its name when it has none) and the episode line. Under it a thin timeline with the
  elapsed time on the left and the remaining time (`-30:26`) on the right.
- Bottom right, level with the logo: three round glass buttons, **Subtitles**, **Audio and quality**, **More**.
- Under the timeline: glass pills **Info**, **Cast** (when there is one) and **Episodes** (series only). The open tab's
  panel sits under them, the video keeps playing behind.
- Info: cover, synopsis, quality, source, "Watch from the start", "Next episode". Cast: photos and names. Episodes: a
  row with thumbnails, progress and season pills.
- More: sources, speed, aspect ratio, switch player, external player, technical info, report a problem.
- Live TV has no timeline, only the "live" line.
- The glass is darkened and never blurs the video: reading the frame back froze an Amlogic TV.

## Remote
| Key | Controls hidden | Controls shown |
|---|---|---|
| OK | pause / play | on the timeline: pause / play |
| Left / Right | 10 s back / forward, faster while held | same, on the timeline |
| Up | shows the controls | timeline to the round buttons (to Skip first, when it's there) |
| Down | shows the controls with the tabs focused | timeline to the tabs; on a tab opens it, then goes into it |
| Back | leaves the player | closes the tab, then the controls |

Everything fades after 3 s without a key while playing; an open tab or menu holds it.

## Approaches considered
1. New controls layer over the same controller (chosen): small risk, all functions kept.
2. Restyling the old button dock: cheaper, but keeps the play button and the hidden second row Apple doesn't have.
3. A new player from scratch: would lose features and stability.
