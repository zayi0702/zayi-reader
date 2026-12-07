# Zayi Reader release log

Running log from 2026-12-07. Each release: signed with the same
keystore, unit tests pass, secret scan clean, source pushed to
zayi0702/zayi-reader, GitHub Release asset digest verified.
Device proof needs the Realme wireless debugging on. It was off
on 2026-12-07, so device proof is pending until Zen turns it on.

## 1.2.1 — 2026-12-07

Ranked UX audit fixes.

- Continue card resumes in one tap. Details: info button or long
  press. Back from reader returns to Home.
- Continue row most recently read first (app sorts by progress
  time; no server change needed).
- Search entry at the top of Home.
- Browse: labelled sort row, result count, Clear all.
- Detail: rating space reserved, buttons no longer shift.
- Keep-line strip with chrome on: deferred to the reader release.
  It needs a layout change, not a flag flip.
- Tests pass. APK SHA-256
  ccdf17aafe595ca884d3fbfcea48a0b7df3d841c1ebf4dfef7335048ab96e8c7.
- Device proof: pending. ADB to the Realme refused.

## 1.3.0 — 2026-12-07

Reader comfort: text-sheet live preview, Novel/Compact/Comfort
presets, chapter go-to + jump-to-current + count, keep-line strip
visible with chrome on (own reserved band), bigger opening
indicator. Tests pass. Device proof pending (ADB refused).

## 1.4.0 — 2026-12-07

Statistics, gentle streak, pace by genre (session log, DB v2 with
proper migration), download search/sort, where-you-left-off,
catch-up + finish planner, author shelf, series map numbering.
Tests pass. Device proof pending.

## 1.5.0 — 2026-12-07

Remappable tap zones + e-ink large forward zone, page
backgrounds, two-page tablet columns (Readium ColumnCount),
reading ruler, auto page turn / auto-scroll, warm filter
schedule. Tests pass. Device proof pending.

## 1.6.0 — 2026-12-07

Bookmarks, quote capture (paragraph tap, colour, note, search,
share, jump, delete), dictionary/translate look-up. Local only;
Bookmarks-site send needs its own login, share sheet covers it.
Glossary API contract not found in workspace; sheet is ready for
it. Tests pass. Device proof pending.

## 1.7.0 — 2026-12-07

Read-aloud: device TTS over chapter paragraphs, chapter
auto-advance, speed/pitch, sleep timer. Tests pass. Device
proof pending (voice quality needs the phone).

## 1.8.0 — 2026-12-07

Where-was-I recap (end of last chapter), spoiler-safe name
glossary from read chapters, story arc map. Local extraction,
no server change. Tests pass. Device proof pending.

## 1.9.0 — 2026-12-07

Personal preset save/apply, search no-exact-match label, README
brought current. Tests pass. Device proof pending.

## Backlog disposition (2026-12-07, after 1.9.0)

Done: audit ranked 1-9 (Continue one-tap, text preview, chapter
jump/go-to, Browse sort/count/clear-all, Home search + Continue
order, detail rating space, keep-line with chrome, Library
search/sort + guidance, bigger opening indicator). Moon+ V2:
annotations/quotes, dictionary/translate, TTS, statistics,
tap zones, auto-scroll/turn, dual-page, backgrounds, ruler.
Design section 11: presets, quote capture, warm schedule,
series map, streaks, e-ink zones, arc map, finish planner,
author shelf, speed calibration (pace + genre pace). V2 core:
recap, name glossary, catch-up, daily digest (already live).

Deferred with reasons:
- Tap-a-word server glossary: no API contract found in the
  workspace from the content-index lane. Local name glossary
  and dictionary look-up cover the need today.
- Quote send direct to Bookmarks site: that site needs its own
  login. Share sheet sends quotes anywhere, Bookmarks included.
- Fingerprint lock: Moon+ study said only if Zen wants it.
- Focused/bionic text: needs Readium text rewriting; ruler
  covers the reading-aid need at lower risk.
- OPDS, PDF/other formats, page-curl, shake/tilt: skip by
  design in the Moon+ study.
- Server recap/glossary endpoints: local extraction works and
  avoids touching the shared server and DB during other lanes.

Blocker for full proof: Realme wireless debugging is off.
ADB connect refused on every check on 2026-12-07. Zen turns
it on, then install, updater, and screenshot audit can run.
