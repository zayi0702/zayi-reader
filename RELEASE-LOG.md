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

## 1.10.0 — 2026-12-07

Server glossary tap-a-word and updater digest check.

- Quotes and notes look-up checks the book glossary first
  (GET /api/books/{id}/glossary?up_to_chapter=N, contract
  2026-12-07). Fetched once per book at the current chapter,
  kept in memory, refetched after reading past that chapter.
  Longest phrase first up to four words, case-insensitive,
  possessive stripped; another spelling shows the locked entry
  with "also written" spellings. Empty glossary or any failure
  shows no card and no error. Dictionary and translate stay.
  Long press a paragraph picks a known name or phrase from it.
- Updater reads GitHub's asset digest (sha256:<hex>) first and
  falls back to the SHA-256 line in the release notes. ship.py
  now appends that line to the notes and refuses to ship an APK
  whose hash matches the previous version. build-pc.py fails
  loud when the Gradle EXIT line is missing or non-zero.
- Tests: 20 pass, 0 failures (3 new: glossary matching,
  glossary JSON shape, digest preference). Build on the PC:
  BUILD SUCCESSFUL; the build-pc.py client hit its 120 s read
  timeout and the EXIT line was not captured, but the PC log
  shows success and the APK is new. APK 19,237,583 bytes,
  SHA-256
  7581f043819dbf4335213de7b6c8096f70f2d43cc9b2401493dd3c9e910c1672
  (1.9.0 was d5f23171...). Secret scan and GitHub digest are
  checked by ship.py at ship time.
- Device proof: pending. Realme unreachable on 2026-12-07.

## 1.11.0 — 2026-12-07

Quote capture direct to Bookmarks.

- Selected paragraph in Quotes and notes gains Save to
  Bookmarks, next to Save quote and Share. Saved quote rows
  gain Send to Bookmarks. Both post to
  /api/bookmarks/quote on the books server (library-server
  0.13.0, route proven end to end before this release) with
  the existing device bearer token. Body: book_id, book_title,
  author (cached card, else book detail, else empty), chapter
  label, locator, quote, note (the note field, or the saved
  note), tags ["quote"]. No new settings, no technical words.
- Plain states: Saving... with a spinner and the button off,
  "Saved to Bookmarks", "Already in Bookmarks" on a repeat,
  "Sign in again to save quotes." on 401/403, and "Could not
  save. Check your connection and try again." for the rest.
  Server text never shows.
- Locator is chapter index + paragraph index. Selection is by
  paragraph index now, not by text, so a repeated paragraph
  still picks the right one. A locally saved quote keeps that
  place, so a later send from its row uses the same place.
  Older saved quotes use the paragraph place when the chapter
  on screen matches, else a place tied to that quote, so a
  repeat send stays one copy.
- Offline: failure message only. No send queue this release;
  save the quote in the app and send it later from its row.
  Deferred on purpose, noted here.
- Tests: 21 pass, 0 failures (1 new: quote wire shape, every
  field present, repeat reply). Build on the PC: EXIT=0,
  BUILD SUCCESSFUL in 42 s, versionCode 15, versionName 1.11.0
  in the APK record. APK 19,237,583 bytes (same byte count as
  1.10.0 by chance; the hash differs), SHA-256
  5e37554949fec603a3e93579e9312fe74f6dd6d29e05e45e0b33a3ecad7850eb
  (1.10.0 was 7581f043...). Secret scan and GitHub digest are
  checked by ship.py at ship time.
- Device proof: pending. Realme connection refused on
  2026-12-07 (one try from d330). The send button, the repeat
  message, and the offline message still need a phone check.

## 1.11.1 — 2026-12-07

Sign-in shows ID and password only (Zen screenshot, 12:41 WIB).

- The usual server address is set inside the app
  (data/ServerAddress.kt). SecretStore returns it when no address
  is saved. A saved different address is kept and used as is, so
  signed-in users are not touched.
- Login: server field and token route moved under a small
  Advanced link, hidden by default. Closing Advanced while in
  token mode returns to ID and password. Password keyboard Done
  submits when Advanced is closed.
- Settings Account: server and token fields under the same
  Advanced link. The saved address no longer shows by default.
- A failed sign-in keeps the address that was tried, so a custom
  address is not lost on a wrong password.
- Empty address under Advanced means the usual address.
- Test added: default address, custom address kept, scheme
  filled in. Tests: 22 pass, 0 failures. Build on the PC:
  EXIT=0, BUILD SUCCESSFUL in 30 s, versionCode 16,
  versionName 1.11.1. APK 19,237,579 bytes, SHA-256
  b9845fb82362a6f660953f1b453e99f8fdb4d555b51d09afd97af793cfcf2959.
  Secret scan and GitHub digest are checked by ship.py at ship
  time.
- Device proof: pending. Realme connection refused on
  2026-12-07 (one try from d330). The ID-and-password-only
  sign-in screen still needs a phone screenshot.

## 1.12.0 — 2026-12-07

Audit fix-now items 1-9. Plain words, safe taps.

- Errors plain everywhere: ApiClient plainApiError /
  plainErrorMessage. No body, code, or host on screen.
  401/403 reads "Your sign-in has ended. Sign in again." with a
  Sign in again button on Home, Browse, Detail, and Reader.
  The token clears only on that tap. 404 names a missing book
  only in book context; elsewhere it is the plain load message.
  Network trouble reads "Could not load. Check your connection
  and try again." on every screen.
- Advanced server field empty while the usual address is in
  use (advancedServerField). Only a saved different address
  shows. The usual address is no longer a placeholder either.
- Sign out asks first, with the audit wording. clearLogin keeps
  the saved server address.
- Recap names from chapters before the current one only
  (from until current). No current-chapter spoiler.
- Silent failures speak: Browse Load more failure shows above
  the button; daily-note permission refusal shows beside the
  switch with the audit wording, and DailyDigestWorker does not
  advance lastDigestCheckMs when the note cannot post;
  dictionary/translate with an empty word or no browser shows
  a plain message under the look-up row.
- Deletes ask first: Detail download (same words as Library),
  quote, and bookmark. Bookmark button toggles on
  bookmarksAtPlace, filled when saved here, no copies.
- Reader loading and error states have an on-screen Back
  button.
- Update dialog: plainReleaseNotes strips markdown and the
  hash line before display, in Settings and on launch.
  Unchecked wording and download-failure wording are the audit
  sentences. No GitHub, APK, or SHA words in user text;
  UpdateChecker errors are plain.
- Settings feedback beside the tapped control: account, theme,
  auto theme, reading/font, alerts, and update notices each sit
  by their control. Separate busy states for account check,
  font import, update check, and update download. The update
  button reads "Downloading update" while downloading.
- README: read-aloud layout line and update-check rule brought
  current; 1.12.0 bullet added. Quote offline failure text now
  adds the workaround: save the quote here first, then send it
  later.
- Tests: 26 pass, 0 failures (4 new: plain error mapping,
  advanced field, notes stripping, bookmark-at-place).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 49 s,
  versionCode 17, versionName 1.12.0. APK 19,253,967 bytes,
  SHA-256
  fdfeafac5a7a9b0ff08d18ae72ffb4d2765d4f3aa55f4e7e8ff7cb7db8894f25.
  Secret scan and GitHub digest are checked by ship.py at ship
  time.
- Device proof: pending. Realme connection refused at
  192.168.110.34:41225 on 2026-12-07 (one try from d330).
  The plain errors, sign-out ask, bookmark toggle, and reader
  Back button still need a phone check.

## 1.12.1 — 2026-12-07

B6 defects and cover rating badge.

- E-ink first run: a fresh install with no saved theme starts
  in the e-ink theme (white home, e-ink reader, large forward
  tap zone) when the maker or model is a known e-ink line
  (Bigme/HiBreak measured on the B6, BOOX, reMarkable, Kobo,
  and kin). A saved theme is never touched. A manual theme
  choice after first run wins, as before.
- B6 updater: the install dialog parsed the file, then the
  install ended "App not installed" twice; ADB installed the
  same file. The handoff now carries the read grant in ClipData
  as well as the flag, names the installer package in the
  grant, and downloads to the external app cache (internal
  cache fallback, both in file_paths). A handoff that fails to
  open says so in plain words. A failure inside the installer
  still cannot be seen by the app.
- Cover badge: cards now parse the server `choice` object
  (rating, rating_votes, read_count; measured on cards and
  detail). Covers 96dp and wider show a solid bottom bar,
  "★4.6 · 62M reads", or votes when reads are missing. No
  facts means no bar. Library rows (48dp covers) show the
  facts as words instead. Detail volumes show them too.
  Cached books keep the facts (DB v3, migration adds three
  columns, rows stay).
- Tests: 29 pass, 0 failures (3 new: e-ink makers, badge
  words, card choice parse).
- Build on the PC: EXIT=0, versionCode 18, versionName
  1.12.1. APK 19,270,391 bytes, SHA-256
  11c84afc5b155385bc77b8015e1af6dff87b16d2296ba6102cd490d47c6ca143.
  Secret scan and GitHub digest are checked by ship.py at
  ship time.
- Device proof runs after ship, on the B6: in-app update from
  1.12.0, badge screens, and a fresh debug-variant first run
  for the e-ink start (the signed-in B6 data is not cleared).
  Realme refused once at 192.168.110.34:41225.

## 1.13.0 — 2026-12-07

Menu and aesthetic audit fixes (menu-audit-20261207.md,
aesthetic-audit-20261207.md). Menu items and severity-3 plus
key severity-2 aesthetic items in one release.

- Recap closes the chapter drawer on open and on a story-part
  jump; the jump also saves progress like a chapter tap.
- Detail page stack in the root: volume Back returns to the
  first book page. Reader Back and author search keep the stack
  rules. Sign-in-again clears it.
- Reader top bar: back, title, chapters, Reading settings, and
  a labelled More menu (Listen with playing mark, Bookmark,
  Quotes and notes). Title has room at 360dp. All targets 48dp.
- Listen mini bar while playing or paused: Listening/Paused,
  pause/resume, and Stop without opening the sheet.
- Tab state in the root: Home rows/scroll/row places, Library
  search/sort/scroll, Settings scroll/Advanced. Home no longer
  refetches on every return.
- Browse filters stay visible during search and narrow search
  results client-side (genre, status, chapter range, sort;
  unit-tested). Chapter limits auto-apply after a typing pause;
  the Apply button is gone. Genre/Status headings added.
- Home search tap focuses the Browse field (keyboard opens).
- Text settings renamed Reading settings, grouped Text / Page /
  Comfort / Controls, sheet padding 16dp.
- Settings: Serif switch removed; one Book font (Serif / Sans /
  My font). App colours vs Book colours explained in place.
- Plain labels from the audit table across reader, Browse,
  Detail, Settings, and Login. Disabled buttons became plain
  text: downloaded state and no saved style. Drawer Go with no
  number says "Type a chapter number first."
- Empty Home/Library states have a Browse books button.
  Update notice has a close button and a download percent.
- Choice rows are one segmented control with a real selected
  state (Settings, reader sheet, finish plan, sleep timer).
- E-ink saved-dark prompt, once: "Use e-ink colours?" Answer
  stored in settings; fresh e-ink installs never see it.
  First frame on e-ink devices is white.
- All five Material shapes radius 12 (0 in e-ink), plain buttons
  use the house shape, all 15 type styles set with serif
  headline/title and sans body/label.
- Copper discipline: neutral New badge (copper only for
  "N new"), secondary button text neutral with outline border,
  slider thumb text colour with transparent ticks, switch thumb
  copper on a neutral track, author/finished/follow demoted.
  Outline token #6e6a60 for control boundaries; reader bars get
  divider lines.
- Contrast fixes: sepia muted #6f5f45, sepia accent #8a4b1f,
  cream muted #6b5c44, sand muted #625a4c. Quote/ruler borders
  full accent. Warm filter #c47a3a.
- New badge hidden under 80dp, single line, cover radius scales
  (6dp small, 12dp large), rating text back to 12sp, placeholder
  cover is a plain book cover (serif title, author, rule).
- Quote colours are swatches with capitalised names; name only
  in e-ink. Chapter row: shaded background plus bold only.
- E-ink: sheets start expanded (no slide), switches are plain
  On/Off buttons, drawer snaps, progress track #8c8c8c.
- Deferred, honestly: Browse filters are not collapsed into a
  sheet (they now stay visible by design); Settings sections
  have dividers, not panels; no Browse/Detail skeleton grid;
  nav indicator and chip animation in e-ink remain; sign-in has
  no brand mark; detail rating bar on covers stays.
- Tests: 30 pass, 0 failures (1 new: search filters).
- Build on the PC: EXIT=0, versionCode 19, versionName 1.13.0.
  APK 19,286,779 bytes, SHA-256
  c100f716a3aceb1e6b1865985bb3185f4455fe4ab25c8428440f47b6a065d2fe.
  Secret scan and GitHub digest are checked by ship.py at
  ship time.
- Device proof: pending. Tried once each via d330 adb
  2026-12-07: B6 192.168.110.36:33523 no route to host,
  Realme 192.168.110.34:41225 connection refused. No install,
  no data cleared, no screenshots.

## 1.13.1 — 2026-12-07

Cover star badge only with 10+ votes (Zen approved
2026-12-07).

- formatCoverBadge: the star shows only when rating > 0 and
  ratingVotes >= 10. Reads still show when present, with or
  without a qualifying star. If neither qualifies, no badge.
  This covers cover bars, Library rows, and Detail volumes,
  which all use the same function. The Detail rating line
  is unchanged.
- Tests: 31 pass, 0 failures (1 new: star gate boundary
  9 vs 10 votes, reads-only fallback, neither qualifies;
  the old star-alone-with-0-votes case now expects no badge).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 25 s,
  versionCode 20, versionName 1.13.1. APK 19,286,775 bytes,
  SHA-256
  fe963d835c0cc7cf11736f358fa3f766d2ec711f5dd8fc5bb1221093d91c61dd.
  Secret scan and GitHub digest are checked by ship.py at
  ship time.
- Device proof is a separate slice; no device install in
  this slice.

## 1.13.2 — 2026-12-07

Browse 3 per row, compact persistent filters, see-through
cover badges (Zen screenshot + addition, 2026-12-07).

- Grid: GridCells.Fixed(browseColumnCount(width)). Phone
  widths 320-448dp get 3 columns. Wider screens add columns
  at the same cover width (5 at 600dp, 7 at 840dp, 9 at
  1024dp). Load more spans the full row.
- Filter menu stays persistent and applies during search,
  but shorter: search 52dp with placeholder, genre/status/
  sort chip rows 44dp with 44dp tap targets and 4dp gaps
  (was 48dp chips with 8dp gaps), Chapters Min-to-Max fields
  48dp in one row with number keyboard (was two 56dp fields
  with long labels), Clear all 44dp. Code-geometry estimate:
  menu about 290-310dp tall, down from about 360dp. Not
  device-measured in this slice.
- Compact chips are house-shaped (radius 12, square in
  e-ink), selected solid accent, with checkbox role for
  genre and radio role for status/sort.
- Grid card: titleSmall, two lines reserved (40dp), ellipsis
  truncation, 2dp side padding so the cover keeps width.
- Cover badge: bar now shows from 80dp cover width (was
  96dp) so 3-per-row covers (about 90-105dp) keep it.
  Narrow covers use compact words ("★4.6 · 62M") at the
  same 12sp. Reads alone keep "62M reads". The 10-vote star
  gate is unchanged in both forms.
- Badge backs see-through (Zen addition): rating bar black
  45% (was 78%) with white text and a small shadow; plain
  New the same scrim with a light border; "N new" copper
  72% with dark text and a light shadow. Applies wherever
  BookCover shows (Browse, Home rows, Detail). E-ink badges
  stay solid black and white.
- Tests: 33 pass, 0 failures (2 new: column count at phone
  and wide widths; compact badge star gate and words).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 29 s,
  versionCode 21, versionName 1.13.2. APK 19,303,163 bytes,
  SHA-256
  9a87ef4c22916352772690b83e90f18122cae5450265f115e28c55b4cac5d60f.
  Secret scan and GitHub digest are checked by ship.py at
  ship time.
- Device proof is a separate slice; no device install in
  this slice.

## 1.13.3 — 2026-12-07

Type rhythm and status-bar safe area (Zen, 2026-12-07).
1.13.2 had already shipped when this arrived, so it is the
next patch, as Zen allowed.

- Root cause of the overlap: target SDK 35 draws edge to
  edge, tab screens get insets from the Scaffold, but
  Detail, Reader, and Login sit outside it with no inset
  padding. Detail and Login now use safeDrawingPadding.
  Reader chrome bands include the status/navigation insets
  and the page, context strip, ruler, and listen bar use
  the same band values, so pagination stays stable.
- Status and navigation bar icons follow the app theme, so
  they stay readable on light, sepia, and e-ink colours.
- One type rhythm: all 15 styles share trimmed line heights
  with font padding off. A spacer is now the real gap on
  screen. Section rhythm is 24dp before a heading, 8dp
  after, 12dp between paragraphs, 4dp between fact lines.
- Long text cleans into paragraphs (cleanParagraphs):
  entities, blank lines, hard breaks inside a sentence,
  uneven spaces. Used on Detail synopsis, recap tail,
  glossary description, quote/paragraph text, and update
  notes in both dialogs.
- Screens changed: Detail (insets, fact/signal/synopsis/
  volume rhythm), Reader (chrome insets, recap headings and
  paragraphs, glossary/notes rhythm), Login (insets),
  Settings (audited; section rhythm documented, update
  dialog paragraphs; insets already came from the Scaffold),
  MainActivity (bar icons, update dialog), Theme (all
  screens). Home, Library, Browse audited: insets already
  handled by the tab Scaffold, rhythm follows Theme.
- Rail arrows (Zen addition, same release because 1.13.3
  had not shipped yet): Home row arrows show only for mouse
  or stylus hover, detected from pointer type at the screen
  root (watch only, never consumed). Touch, eraser, unknown,
  and pointer exit hide them. They start hidden, so a
  touch-only device never sees them.
- Tests: 35 pass, 0 failures (2 new: paragraph cleaning;
  rail arrows by pointer type).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 16 s,
  versionCode 22, versionName 1.13.3. APK 19,303,163 bytes,
  SHA-256
  6f740cbc299fdb052af9ac8f5913dc3a78d47fcaade7dafbeaef710de4d6d845.
  Secret scan and GitHub digest are checked by ship.py at
  ship time.
- Device proof and screenshots are a separate slice; no
  device install in this slice.

## 1.13.4 — 2026-12-07

Browse filters as a collapsible panel (Zen, 2026-12-07).
Supersedes the 1.13.2 compact persistent filter menu.

- Closed, the Browse header is two rows: search, then one
  filter bar. The bar is a 44dp toggle with a tune icon,
  the word Filters, an active-count badge when filters are
  on, and a down or up chevron. The book count line sits
  on the same row. It takes no extra row.
- Tap the bar to expand genre, status, sort, chapter
  range, and Clear filters. Tap again to close. The panel
  scrolls on a short screen. E-ink opens at once, with no
  animation. Open or closed is kept in BrowseState, so
  Back from a book returns to the panel as it was left.
- Active count: each picked genre counts, status counts
  unless Any, sort counts unless Updated, each chapter
  limit counts. The search text does not count. It stays
  visible in its own row.
- Filters apply during search, panel open or closed.
  Clear filters keeps the search text and runs the search
  again with no filters. The empty screen still has
  Clear all, which also clears the search.
- Kept: 3 books per row on a phone, 44dp chips and
  toggle, 48dp chapter fields, 52dp search.
- Tests: 37 pass, 0 failures (2 new: active count and
  bar label; result summary words on the bar row).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 23 s,
  versionCode 23, versionName 1.13.4. APK 19,303,163
  bytes, SHA-256
  34140c2fca972120fb69b80ce326a5748db217cd657c3c0905255a7338f99b43.
  Same byte size as 1.13.3 by chance. The dex grew and
  carries the new panel text and version. apksigner
  verify passes, signer CN=Zayi Reader. Secret scan and
  GitHub digest are checked by ship.py at ship time.
- Device proof and screenshots are a separate slice; no
  device install in this slice.

## 1.13.5 — 2026-12-07

Browse filters as per-category dropdowns in one row
(Zen correction, 2026-12-07 14:26 WIB). Supersedes the
1.13.4 collapsible Filters panel.

- Closed, the Browse header is two rows: search, then one
  row with three dropdowns side by side, always visible:
  Genre, Status, Sort. No click-to-reveal Filters panel.
  The panel, its toggle bar, and the active-count badge
  are removed.
- Each dropdown is 52dp tall and shows two lines: the
  category in small muted words, and the picked value
  under it (Genre: All / Fantasy / Fantasy +1; Status:
  Any / Ongoing / Completed / Not known; Sort: Updated /
  Chapters / Title A–Z). A down arrow marks it as a
  dropdown. A pick that is on turns the border and value
  accent. The row keeps one width in every state: side
  padding 12dp to match the grid, 8dp gaps, equal thirds.
- Genre menu: All genres, then every genre with a tick
  box role. Picking stays open for multi-select. Done, a
  tap outside, or Back closes it. Status and Sort menus
  close on pick, radio role, tick on the picked value.
  Menu picks are at least 48dp tall. Menus use the house
  panel colour and radius 12, square in e-ink.
- Chapter range is inside the Sort dropdown (a fourth
  control would make all four too narrow to read): Sort
  picks, a divider, then Chapters Min to Max 48dp fields
  with the number keyboard and "Leave blank for no
  limit." A set range rides on the Sort category line
  (Sort · 100–500 ch. / 100+ ch. / up to 500 ch.), so it
  stays visible with the menu closed.
- Clear filters is in each menu when any pick is on, so
  the row never changes width. It keeps the search text
  and runs the search again with no filters. The empty
  screen still has Clear all, which also clears search.
  Empty words now say to change Genre, Status, or Sort.
- The book count line has no row in the two-row header.
  A screen reader hears it on the dropdown row. Each
  dropdown reads as category, full value, tap to change
  (genre names in full, chapter range in full words).
- Kept: 3 books per row on a phone, 52dp search, badge
  rule and see-through badges, plain labels.
- Tests: 38 pass, 0 failures (1 new: dropdown labels,
  genre +N, status/sort words, chapter range short and
  full; the 1.13.4 bar-label asserts are replaced).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 8 s,
  versionCode 24, versionName 1.13.5. APK 19,303,163
  bytes, SHA-256
  6eb3290a95d3dabf79960ddde65f2d70dc25d665cc595b716314658c6ea916df.
  Same byte size as 1.13.4 by chance; the hash differs.
  Secret scan and GitHub digest are checked by ship.py
  at ship time.
- Device proof: Realme, see proof-20261207-1135/.

## 1.13.6 — 2026-12-07

Home order + Ranking row (Zen addition, 2026-12-07
14:31 WIB). Server: library-server 0.16.0.

- Home order in the app and on the books web page:
  Continue, Recommended, Ranking, Recently Updated,
  Random Picks. Finished stays after Random on the web.
  Stats strip stays after Continue on the web.
- Ranking selector: Views · All time (default),
  Views · This month, Rating · All time,
  Rating · This month. One dropdown beside the title,
  48dp tall, tick on the pick, radio role. The server
  note sits under the title row. Cards show the rank
  fact in place of status: #1 · 80M views,
  #1 · ★4.7 · 31.7k votes.
- Server `GET /api/ranking?kind=...` ranks from
  book_signals. Views: largest single-site read count,
  never summed. Rating: vote-weighted, 10-vote gate,
  shelf-mean prior (4.3, 50 votes all-time, 20 monthly)
  so few-vote 5.0 cannot top the row; the shown rating
  is the real mean. Monthly: observation deltas over
  30 days. Views gain is the largest single-site gain.
  Monthly rating is the rating of votes cast in the
  window, from rating-sum and vote-count differences.
- Monthly honesty: signals have one snapshot per book,
  first saved 2026-12-06, no deltas yet. Monthly kinds
  return no items and the note "Not enough history yet.
  View counts were first saved on 6 Dec 2026. This
  ranking needs a second reading, so it starts after
  the next weekly update." (Ratings wording likewise.)
  The row and selector stay on screen with that note.
  When a second reading lands inside the window, the
  note becomes "Since <date>. Tracking started then, so
  this is not a full month yet." A full window reads
  "Last 30 days."
- Live check after deploy (d330, 0.16.0): views_all
  #1 Catastrophic necromancer 80M views, #2 The Mech
  Touch 62.1M, #3 Alchemy Emperor of the Divine Dao
  29.5M. rating_all #1 Heaven Official's Blessing
  ★4.7 · 31.7k votes. Both monthly kinds empty with
  the not-enough-history note. /api/home row_order is
  continue, recommended, ranking, updated, random.
- Browse Genre menu height capped at 520dp: it opens
  under its dropdown and scrolls, instead of covering
  the search row (seen in the 1.13.5 Realme proof).
- Tests: app 39 pass, 0 failures (1 new: ranking
  selector labels and empty monthly answer; home parse
  now covers ranking row and meta). Server 72 pass
  (46 core + 26 API; 5 new ranking unit tests, 1 new
  API test for kinds, monthly honesty, and row order).
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 36 s,
  versionCode 25, versionName 1.13.6. APK 19,319,547
  bytes, SHA-256
  889855bcf3d7d0b4b633c151733d187d4c728bda61cf1028d38165420dd5a96b.
  Secret scan and GitHub digest are checked by ship.py
  at ship time. Server secret scan runs at push time.
- Device proof: Realme + web phone width, see
  proof-20261207-1136/.

## 1.13.7 — 2026-12-07

Browse smooth infinite scroll (Zen addition,
2026-12-07 14:49 WIB). Server: library-server 0.16.1.

- Verified first: the app Browse was manual Load more
  only. The books web shelf already auto-loads the next
  60 near the bottom (sentinel 800px ahead, count line,
  filter changes reset to page one at the top).
- App: the next page now loads on its own when the
  visible rows get within three rows (9 books) of the
  end. One page at a time. Never during search (one
  page), never past the last page, and a failed page
  does not auto-retry.
- Footer spans the row at a fixed 64dp height, so a
  landing page does not make the grid jump: spinner
  plus "Loading more books" (text only in e-ink),
  Load more button as fallback, error with Try again
  and Sign in again when needed, and at the end
  "All N books shown".
- Filter, sort, chapter, clear, and search changes
  reset to page one and scroll back to the top. The
  old scroll place belonged to the old list.
- Ranking This month note shows once, not twice
  (app and web). Web Load more button reads
  "Loading…" while a page is on its way.
- Tests: app 40 pass, 0 failures (1 new: auto-load
  trigger boundaries and guards). Server 72 pass.
- Build on the PC: EXIT=0, BUILD SUCCESSFUL in 24 s,
  versionCode 26, versionName 1.13.7. APK 19,319,547
  bytes, SHA-256
  d22366f9c1b5e9643ad5fda9c103883e5f840cb3cacfd0b55accbd338a7af269.
  Secret scan and GitHub digest are checked by ship.py
  at ship time. Server secret scan runs at push time.
- Device proof: Realme count grows past 60 with no
  button tap, web shelf count grows past 60 and resets
  on filter change; see proof-20261207-1137/.

## 1.13.11 — 2026-12-07

Update red dot (Zen, 2026-12-07 15:20 WIB).

- Quiet check on launch when due, then every six hours
  while the app stays open. No launch dialog and no nag.
- A found update is saved and lights a red dot on the
  Settings bottom-bar or rail icon and by App updates
  in Settings, with the available version in plain words.
- Manual Check for updates keeps the dot in sync.
  The dot clears when the installed version catches up,
  and a stale saved version is dropped on launch.
- Failed quiet checks keep any dot already shown and
  retry in half an hour without a message.
- Tests pass on the PC, including dot-version and
  six-hour due rules. Build EXIT=0, versionCode 30,
  APK 19,343,316 bytes, SHA-256
  2bdf3d1af5b1a241977a5ebdf0e23f1995d933fb09dcdb6fde8e5d7fad4cf383.
- Device screenshot proof pending: Realme and Bigme
  wireless debugging were unreachable in prior checks.

## 1.13.12 — 2026-12-07

Recap crash fix, visual toggles, tappable buttons
(Zen, 2026-12-07 15:22-15:25 WIB).

- Root cause: closeDrawer() called itself in colour
  mode, so "Where was I? Names and story parts"
  force closed the app. Colour mode now slides the
  drawer shut; e-ink snaps it shut. Recap reads only
  chapters before the current one, at most 30 for
  names, and shows a plain empty state when no recap
  data is ready. Regression tests cover the drawer
  mode and the recap chapter plan.
- "Show last line of previous page" is on by default.
  The toggle is in the reader text menu and Settings.
  A saved off choice stays off.
- New Look settings keep choices instead of removing
  features: cover badges on by default, row arrows
  Auto by default with Always and Never, Browse
  auto-load on by default with the Load more button
  as the manual path when off.
- Tappable-text audit: every pure-text action now
  uses a bordered button with a back and a 48dp
  target. Author name, chapter rows, story-part rows,
  volume rows, download rows, tap-area rows, quote
  paragraphs, and book cards also look tappable.
- Tests pass on the PC: 49 unit tests. Build EXIT=0,
  versionCode 31, APK 19,343,528 bytes, SHA-256
  56007e257b981e3d5a261eb680ee961ef69d6c328e3ad063ec172fae6479400d.
- Device screenshot proof pending: Realme and Bigme
  wireless debugging were unreachable in prior checks.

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
- Tap-a-word server glossary: done in 1.10.0 once the
  content-index contract landed (see above).
- Quote send direct to Bookmarks site: done in 1.11.0 once the
  books server route landed (see above). No second login.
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

## 1.13.13 — 2026-12-07

Update check fallback (Zen screenshot: check failed on
v1.13.10, phone data). Cause: GitHub API allows 60
unauthenticated checks/hour per public address; carriers
share one address. API verified working from VM (200,
59/60 left). Fix: one retry, then releases Atom feed on
github.com (no API limit) with notes + SHA from feed and
constructed asset URL. Plain error reasons: rate limit /
no connection / timeout / GitHub problem. Tests 50 pass.
APK 19,343,700 bytes, SHA-256
757cbe1da73e8d5a1d23fe7126846604f3600a6c1cf374b8bfd35fb8f11ba66b.

## 1.13.14 — 2026-12-07

Own-server update mirror (Zen: must not happen again) +
Changelog button spacing (10dp clear gap under Check for
updates). library-server 0.17.0: GET /api/app-update
(manifest) + /api/app-update/download (APK, cache-bypass
path), mirror dir /mnt/gudang/work/app-update, publish
script work/publish-mirror.py wired into ship.py (APK
hash-verified on d330, manifest swapped last). App checks
mirror first, GitHub API/Atom after; download mirror
first, GitHub fallback, size+SHA checked either way.
Server tests 72 pass, blue/green deploy. APK 19,343,816
bytes, SHA-256
3fbb809475c4ffc1f28eb0f239f7c4d45a15e1442c3b38e02a6a797d85eb83e5.

## 1.13.15 — 2026-12-07

Resume update downloads. Proof found public tunnel
truncates ~14 MB responses: mirror download stopped at
13,969,080 of 19,343,920 bytes. Server 0.17.1 adds Range
to /api/app-update/download; app resumes with Range up
to 6 attempts, restarts if server ignores range.
GitHub-blocked simulation (mirror only): manifest 200
v1.13.15, download resumed 200 -> 206 x3, final
19,343,920 bytes, SHA-256 match
527bd91d1fd8b82da0decb16543e24c5b94b4e55332206e5a6df72a841ce8adf.
Device screenshot proof pending (wireless debugging).

## 1.13.16 — 2026-12-07

Download update button + kept verified APK (Zen
15:58/15:59 WIB). When update available text shows,
main Settings button says "Download update X": one
tap fetches info if needed, downloads, opens
installer. Small "Check again" beside Changelog.
Downloaded APK kept with .verified sidecar (size +
SHA-256); re-hashed on later launch, damaged copy
deleted. Button then says "Install update X" and
installs from cache, no re-download. Cached copy
removed once installed (<= current) or superseded
by newer available version. download() also returns
cache hit. Tests pass (new label cases), secret scan
clean, GitHub digest + mirror verified. APK
19,360,440 bytes, SHA-256
624adbe26b4c7b5961b7bac5162ae78935e605a5fd58c35e0738423b288e0fef.

## 1.13.17 — 2026-12-07

Recap entity fix: decodeHtmlEntities (numeric decimal/hex +
named) in extractParagraphs and cleanParagraphs; &#x27; no
longer shows raw in Where-was-I recap or synopses. Tests pass
(new entitiesDecodeInRecapAndSynopsisText). APK 19,360,528
bytes, SHA-256
0008c7cffb49a89b96bda14762bbc21f3628cb10348b3faccfd3fa41113219c5.
Release https://github.com/zayi0702/zayi-reader/releases/tag/v1.13.17,
mirror published.

## 1.13.18 — 2026-12-07

New chapters merge into downloaded books. Before: a valid
downloaded EPUB was returned forever; new chapters never
arrived until the download was deleted. Now the app records
downloaded chapter count (DB v4), checks server count on
book open and detail page, downloads only new chapter files
plus contents/navigation/cover from library-server 0.17.3
GET /api/books/{id}/delta?from_chapters=N, merges into the
local EPUB, notice "12 new chapters added." Prefix hash of
unchanged entries guards the merge; mismatch (old chapters
edited/renumbered) falls back to clean full download.
Progress/bookmarks are DB rows, untouched. Wi-Fi-only
respected; offline open never waits (15 s cap).
Proof: Glorious Evolution 648->660 chapters, delta 139,568
bytes vs 3,086,656 full EPUB, merged entries identical to
server, public URL 200. Server tests 72 pass, blue/green
deploy green:8078. App unit tests pass incl EpubDeltaTest.
APK 19,360,732 bytes, SHA-256
8a02c2ea0150477003ac6f6b63c0861a1901aa983c949569ce37e33978c2f86c.

## 1.14.0 — 2026-12-07

Finish pass (Zen nonstop mandate): deferred list cleared.
Home LazyColumn per row (~120 covers no longer compose up
front); NotesSheet LazyColumn for quotes + paragraphs;
SettingsStore writes coalesce 400 ms, flush on slider
release and onPause; Browse genre picks load once on Done,
search/chapter IME Done loads at once and hides keyboard;
settings notices error colour only for trouble
(noticeIsError, tested); navigation rememberSaveable with
Tab/Destination/detail-stack savers (encode/decode tested),
Back from tab goes Home, tab re-tap scrolls to top;
destructive Room fallback removed so updates never wipe
progress/downloads/quotes/sessions. Tests pass incl 2 new.
APK 19,427,040 bytes, SHA-256
6596093d346f432ded79e937a0df502e06e2df458c951f1089c57aeed7724463.

## 1.14.1 — 2026-12-07

Audit round two: Genre menu close applies picks once;
quotes sheet height bounded 640dp; lint RestrictedApi
false-positive suppressed on volume-key override.
Dependency upgrades pinned deliberately. Tests pass.
APK 19,427,168 bytes, SHA-256
bb45ba96f812accf8e3ba656559954ecc5d114e87ac77099130b1027def973ed.

## 1.14.4 — 2026-12-08

E-ink mode audit and fix (Zen order 2026-12-07). Audit
against the design skill e-ink rules found: no ghosting
full refresh (a comment said the device setting owned
it), animated tab pill, menu and dialog fades, ripple
and overscroll everywhere, tab re-tap animated scroll,
reader spinners ungated, scroll mode and edge slide
re-enableable in e-ink, large tap zone not automatic,
Browse smooth infinite scroll, EPUB images in colour,
minute clock timers running in e-ink, progress
repainting per chunk.

- Ghosting: black-then-white full flash every 6 page
  turns by default; Settings "Clear ghosting while
  reading" Off/3/6/10, persisted.
- No animation in e-ink: LocalIndication no-op +
  overscroll off in theme; HouseMenu/HouseAlertDialog
  plain popups in e-ink (Material in colour); plain
  e-ink tab bar/rail; drawer swipe off with Close
  button; sheet drag handle hidden; sliders step;
  Library sort chips replaced by segmented choice;
  pull-to-refresh indicator gone, Refresh button on
  Home; spinners gated everywhere; tab re-tap jumps.
- Paging: reader forced paged + large forward zone in
  e-ink colours (saved colour choices kept); Browse
  drag scroll off in e-ink with Previous/Next page
  buttons, auto-load off, Load more manual; no-fling
  momentum on all lists and scroll columns.
- Colour/contrast: covers already grey; reader page
  now renders grey as a whole, book images included;
  e-ink captions at least 12sp; shared actions 52-56dp
  in e-ink; info/arrow buttons square and solid.
- Redraw: progress in 5% steps; warm/auto minute
  clocks do not run in e-ink.
- Tests: 68 pass, 0 failures (4 new: e-ink forced
  settings, refresh interval, Browse page jump,
  percent steps). Lint release clean. Build on the PC:
  EXIT=0, BUILD SUCCESSFUL, versionCode 44,
  versionName 1.14.4. APK 19,444,156 bytes, SHA-256
  2b5d16f5a9c53ea72c83b1dae556b645b30570310ea684b8bac513a51cd2a649
  (lowercase in the release notes). Secret scan and
  GitHub digest are checked by ship.py at ship time.

## 1.14.5 — 2026-12-08

Proofread delta for downloaded books (Zen question
2026-12-08: book on phone, still reading, never swap
text under the reader). Server library-server 0.20.0:
POST /api/books/{id}/proofread-delta, per-chapter
corrected-text hashes, only changed chapters travel;
chapters delta carries proofread payload so prefix
hash stays valid. App: held manifest in downloads
(DB v5 migration), check + stage on open, merge on
reader close / pre-warm / detail update only, never
under an open book; progress and locator untouched;
fresh download merges proofread before first open;
detail "Check for improved chapters"; offline and
Wi-Fi-only wait quietly. Tests 71 pass (6 delta,
3 new proofread), lintRelease clean, build PC
EXIT=0 (client timed out, Gradle finished 2m1s).
APK 19,460,720 bytes, SHA-256
a382219e68cb6b30609f77190520347ffb2a71556ac82390e2894a37adc1658d.
Secret scan clean, GitHub digest verified, mirror
published. Server verified live book 6468: 150
changed chapters, 616,631-byte zip, second check
up_to_date, anon private 404. Device proof pending
Realme/Bigme wireless debugging.

## 1.15.0 — 2026-12-08

MTL and proofread indicators (Zen 2026-12-08: how know
a novel is MTL and proofread is done). App reads the new
server contract: proofread_chapters, proofread_total,
proofread_percent, translation_quality (top level or in
choice), translation_basis; Browse sends
proofread=started|full|none. Missing fields (old server)
mean no badge and no proofread row, never a guess.

- Covers: chip stacked under New, top left, clear of the
  rating bar and the Continue info button. "✓ Proofread"
  full, else "Proofread 3%", else "MTL" for rough MTL.
  Copper for proofread, neutral for MTL, see-through
  backs, solid in e-ink. Look toggle renamed "Show
  rating, New, proofread and MTL badges on covers".
- Detail: "Translation: Rough machine translation
  (MTL)" / clean / mixed / not checked yet;
  "Proofread: 150 of 4,857 chapters (3%)" / "Fully
  proofread" / "Not proofread yet"; started books note
  improved chapters arrive automatically.
- Browse: Proofread dropdown All / Proofread started /
  Fully proofread / Not proofread yet. Header is now
  two rows of two dropdowns (Genre+Status,
  Proofread+Sort) so full words fit at 360dp. Works
  with genre/status/sort/search (search narrows on
  device, same rules), reload resets scroll and page.
- Cache: Room DB v6 adds the four facts to books
  (migration, rows kept); Browse cache cards and
  snapshot carry them, old files read as not known.
- Tests 76 pass (5 new: badge priority, detail words,
  filter matching, DTO tolerance, cache round trip).
  lintRelease clean. Build on the PC BUILD SUCCESSFUL
  2m17s (client timed out at 120s, Gradle finished;
  log and fresh APK checked, no re-run). APK
  19,460,980 bytes, SHA-256
  b4d96f8f6bf36ddff2a6b8b77952469bfcc64149859527d29031eceac8836813.
  Secret scan clean (APK and staged source), GitHub
  release v1.15.0 asset digest verified, mirror
  published and verified on d330. Device proof pending:
  no ADB route on VM or d330.

## 1.15.3 — 2026-12-11

E-ink centre double tap fix (Zen: in e-ink mode he could
not double tap the middle to enter reading mode). Root
cause: e-ink zones put the forward zone from 40% across,
covering the centre, so middle taps turned pages. Zones
now left 20% back, centre bars, right 35% forward;
double-tap window 900ms in e-ink (slow panel), 400ms
colour. Labelled alternatives: More menu "Reading mode
(hide bars)", and in e-ink reading mode a corner Bars
button. Tests 80 pass (2 new: e-ink centre zone, window),
lintRelease clean, build on the PC (E:\fuill\zayi-reader)
BUILD SUCCESSFUL 2m2s. APK 19,477,692 bytes, SHA-256
106e02fb0d49fb8c3795af05294a300d1c2c23fa7a39193b7094db5a8f1413a0,
apksigner verified, cert CN=Zayi Reader. Secret scan
clean. Copy in Desktop fuill folder. Device proof
pending: no ADB device on d330 (Realme/Bigme wireless
debugging off). Own-server mirror published 2026-12-11
12:38 WIB (Zen: stop asking approval tap, card never
comes); manifest 1.15.3 verified live, download
19,477,692 bytes SHA-256 match, Range 206. No GitHub
release; manifest github_url removed (dead fallback).
App update check sees 1.15.3 from mirror first.

## 1.15.4 — 2026-12-11

E-ink Bars button overlap fix (Zen screenshot: button
over the last line). Root cause: page bottom reserve was
navigation inset + 8dp, button band needs 72dp. Fix:
e-ink page reserve is always 72dp above the navigation
inset (12dp bottom offset + 48dp button + 12dp gap),
bars shown or hidden, so text never enters the band and
pagination never shifts on toggle. Button height locked
48dp, narrower padding. Pure logic pageBottomReserveDp
with regression test. Tests 81 pass (75 + 6, 1 new),
lintRelease clean, build on the PC (E:\fuill\zayi-reader)
BUILD SUCCESSFUL 1m32s. First build attempt died when
the PC worker restarted mid-build; relaunched detached
via WMI, no stale APK (output deleted before build).
APK 19,477,716 bytes, SHA-256
267b2e6b682d291794874a294b5df5f123d969375f95e61dc1948b35adb4e795,
apksigner verified v2, cert CN=Zayi Reader, aapt2
1.15.4 / versionCode 50. Secret scan clean. Copy in
Desktop fuill folder, hash verified. Own-server mirror
published first, verified live: manifest 1.15.4, full
download 19,477,716 bytes SHA-256 match, Range 206.
publish-mirror.py no longer writes a guessed github_url.
Device proof pending: no ADB route on d330; Zen updates
in app and checks the corner on the Bigme.

## 1.15.5 — 2026-12-12

Stale downloaded text fix (Necromancer: server corrected,
app said up to date, old text stayed). Root cause: both
chapter-merge paths stored the chapters-delta
proofread_manifest as held without fetching proofread
text. The next check sent current hashes, the server
sent no zip, Detail said up to date.

- Both chapter merges keep the held manifest, never the
  delta manifest, then refresh proofread and append its
  notice. Staged merge refreshes too, except the new
  local-only merge before open.
- Heal once: DB v7 migration clears
  downloads.proofreadManifest only; staged proofread
  files purged once at app start (pref flag). Next check
  sends known={} and fetches every proofread chapter.
  Download file and progress untouched.
- mergeProofreadDelta fails when a held changed chapter
  has no payload. Stored manifest: only chapters truly
  replaced, or not sent with file held. No href or no
  local file: dropped, refetched next check.
- openBook merges staged work before open when pending
  exists: local files only, waits on the book-file
  mutex. Fast reopen or killed close-merge no longer
  shows old text. A merge needing a full copy keeps the
  staged file for close or pre-warm.
- Manual check is strict: failures throw and log
  (ZayiUpdate), Detail shows the real error. "Already
  up to date." only when the server was reached and
  sent nothing.
- Tests 86 pass (5 new: manifest poison, missing
  payload, manifest truly held, pending merge order,
  heal SQL), lintRelease 0 errors, build on the PC
  (E:\fuill\zayi-reader) BUILD SUCCESSFUL 2m51s
  (testReleaseUnitTest lintRelease assembleRelease;
  client timed out at 120s, Gradle finished, log
  checked, no re-run). APK 19,494,280 bytes, SHA-256
  425c178941062d81fed36f34cdd2570b4fc12c95f14d5f30ea3f36fe01769288,
  apksigner verified v2, cert CN=Zayi Reader, aapt2
  1.15.5 / versionCode 51. Secret scan clean. Copy in
  Desktop fuill folder, hash verified. Own-server
  mirror published first, verified live: manifest
  1.15.5, full download 19,494,280 bytes SHA-256
  match, Range 206. Device proof pending: Zen updates
  in app, then opens or checks Necromancer; improved
  chapters fetch and merge, place kept.

## 1.16.0 — 2026-12-18

Scroll stays across chapters. Side taps off in scroll
mode, toggle default off. Search in book, Who is this,
offline status, reading stats, TTS polish. Sentence
highlight not shipped. E-ink device proof pending.

- Tests 91 pass (80 CoreLogicTest + 11 EpubDeltaTest,
  0 failures), lintRelease 0 errors, 62 warnings.
  Build on the PC (E:\fuill\zayi-reader)
  testReleaseUnitTest lintRelease assembleRelease;
  client timed out at 120s, Gradle finished on the PC,
  test XML, lint report, and APK checked, no re-run.
  APK 19,511,380 bytes, SHA-256
  dee4453d8d704cd47154f5b75b0dd45c509967a0c3cb3b8f9834627979b11072,
  apksigner verified v2, cert CN=Zayi Reader,
  versionName 1.16.0 / versionCode 52. Secret scan
  clean. Copy in Desktop fuill folder, hash verified.
  Own-server mirror published first, verified live:
  manifest 1.16.0, full download 19,511,380 bytes
  SHA-256 match, Range 206. Device proof pending.

## 1.16.1 — 2026-12-18 (premium UI)

Premium UI pass shipped in the 1.16.0 build above and
kept in 1.16.1: cover-first shelves with spine edge and
shadow, house buttons with pressed/hover/focus/disabled/
loading states, labelled Continue pill, quiet bottom bar,
copper spine tick on section heads, designed empty/loading
states, shape scale 6/10/14/16/24 (e-ink square). 1.16.1
fixes proofread chips ellipsised beside the info button
(found on Realme proof of 1.16.0).

- Tests 91 pass, lintRelease pass, BUILD SUCCESSFUL on
  PC. APK 19,511,408 bytes, SHA-256
  521b67eaeea634b50d67ca059bbb7e7ecc1bb072b709cd3a159fd13117d41c06,
  apksigner CN=Zayi Reader, versionCode 53. Secret scan
  clean. Desktop fuill copy made. Mirror published
  first, verified live 1.16.1 + Range 206. GitHub
  release v1.16.1 asset digest verified.
- Device proof: Realme dark Home/Browse/Library viewed
  (proofs/premium-20261218). Light/sepia/e-ink, 360/390,
  Detail/Settings/Reader and the 1.16.1 chip fix not
  device verified: shared-device contention, then ADB
  refused. Zen verdict final.

## 1.17.0 — 2026-12-23

E-ink full page (no Bars button, one info row chapter/percent/
clock/battery, edge taps turn page, centre double-tap bars),
Continue sync fix, offline queue flush before Home read, visible
sync status, tap-zone preview. No ads.

- Signed on Oracle after encrypted keystore move from PC
  (Zen approved; PC original kept, ciphertext backup on d330,
  no plaintext transfer). Cert SHA-256
  2b162bd06419586fb70dda9bc620ac01cb19624f12533e4dd1d3af1f99b373b7
  matches live 1.16.1, CN=Zayi Reader.
- Tests 95 pass, lintRelease pass, BUILD SUCCESSFUL on Oracle.
  APK 19,511,592 bytes, SHA-256
  bf5559bac21dfd473b81244ca9ebff15bf6d86e581174af2e01255897443da1a,
  assets/CHANGELOG.md inside, secret scan clean, versionCode 55.
- Mirror published first, verified live manifest 1.17.0, full
  download SHA-256 match, Range 206. Desktop fuill copy made.
  GitHub release v1.17.0 asset digest verified.
- Device proof pending: Y700/Bigme B6 update not yet done.
  Exact locator sync still needs server work.

## 1.17.1 — 2026-12-23

Reader bars fix (Zen screenshots): bars reserve page
height while open, header below camera cutout
(status ignoring visibility + displayCutout, side
insets landscape), footer never clips last line.
Reading mode one info row every theme: chapter,
percent read, clock, Battery percent. Footer time
short one line. Title two lines. Tap fractions in
page space; edge toggle centre only; bars consume
taps. Moon+ 10.8 REA benchmark, no code copied.

- Signed on Oracle. Tests 96 pass (85 CoreLogic +
  11 EpubDelta), lintRelease pass, BUILD SUCCESSFUL.
  APK 19,511,692 bytes, SHA-256
  966f065df0f81286fa36ffd27343004dc2a36f8c3df3db1547db5fb9de53664b,
  cert CN=Zayi Reader SHA-256 2b162bd0…73b7 match,
  versionCode 56, assets/CHANGELOG.md inside.
- Mirror published first, verified live manifest
  1.17.1, full download SHA-256 match, Range 206.
  Desktop fuill copy hash verified.
- Proof: proofs-1171-reader-bands.png geometry mock
  360/390 light/dark/e-ink bars open/closed with
  cutout. Not device proof. Y700/B6/Realme owed.

## 1.17.2 — 2026-12-23

Battery icon with percent inside (Zen): info row
battery text replaced by 44x20dp battery icon,
fill level, percent inside readable on fill and
empty (clipped two-colour text), bolt while
charging, red fill at 20% or under, e-ink square
black/white. Cutout-safe row unchanged, no page
overlap. Accessibility label "Battery N%,
charging".

- Signed on Oracle. Tests 96 pass (85 CoreLogic +
  11 EpubDelta), lintRelease pass, BUILD SUCCESSFUL
  3m59s. APK 19,511,748 bytes, SHA-256
  4c7efd7976ceda279fca05efe1111ecaa1a6c22f3336a8edee89e990bd38b132,
  cert CN=Zayi Reader SHA-256 2b162bd0…73b7 match,
  versionCode 57, assets/CHANGELOG.md inside,
  secret scan clean.
- Mirror published first, verified live manifest
  1.17.2, full download SHA-256 match, Range 206.
- Proof: proofs-1172-battery-icon.png geometry mock
  360/390 light/dark/sepia/e-ink, 61/charging/15/100.
  Not device proof. Zen device verdict final.

## 1.17.3 — 2026-12-23

Page shake fix (Zen video, Ch. 1316, battery icon
visible): frame audit 308 frames, text dx=0 dy=0
after open, first line settles 213 to 197 px during
open, scrollbar thumb flickers right edge, touch
taps top. Root causes fixed: nav inset used visible
navigationBars (page height moved as transient
system bars came and went) — now ignoring
visibility like status; any settings change sent
Readium preferences (brightness/ruler/warm reflow)
— now layout fields only, readerLayoutKey;
AndroidView setLayerType on every recomposition —
now only on change; WebView scrollbar and
overscroll bounce — disabled recursively, late
page views included.

- Signed on Oracle. Tests 97 pass (86 CoreLogic +
  11 EpubDelta), lintRelease pass, BUILD SUCCESSFUL
  4m1s. APK 19,511,848 bytes, SHA-256
  adcad5c670b36d05fc296507b833b9c16282fb8448042083f980fee4be5b7f95,
  cert CN=Zayi Reader SHA-256 2b162bd0…73b7 match,
  versionCode 58, assets/CHANGELOG.md inside,
  secret scan clean.
- Mirror published first, verified live manifest
  1.17.3, full download SHA-256 match, Range 206.
- Proof: proofs-1173-page-shake.png Zen video
  frames. Not device proof of the fix. Zen device
  verdict final.

## 1.17.4 — 2026-12-23

Fast open fix (Zen: opening books long time, did update
download book again). Answer: update itself deletes
nothing (same key, files/books + DB v7 untouched), but
open could re-download: downloadedFile evicted on exact
size mismatch, and merges replace file before row size
updates. Now size drift heals row, book kept. Open waits
bounded: place sync skipped when fresh (45s), cap 800ms
was 2500ms every open; staged merge wait cap 4s, defers
to close/pre-warm. Readable-copy rebuild: first chapter
heads decide patch (was whole-book scan on clean books),
fast zip level, one rebuild at a time, status shows
"Preparing book copy". Delta/proofread merges fast zip
level. Download progress bar also for re-download.
Server logs: library + Caddy keep no request log, so no
server-side download evidence; d330 import job was busy
that evening, sync cap likely hit.

- Signed on Oracle. Tests 98 pass (87 CoreLogic + 11
  EpubDelta), lintRelease pass, BUILD SUCCESSFUL.
  APK 19,511,988 bytes, SHA-256
  54ed395ca6f627893a7273fa97be574c73011166a3e769bb73df0d629d4abcb6,
  cert CN=Zayi Reader SHA-256 2b162bd0…73b7 match,
  versionCode 59, changelog inside, secret scan clean.
- Mirror published first, verified live manifest 1.17.4,
  full download SHA-256 match, Range 206.
- GitHub source 215c4d15, release v1.17.4 asset digest
  match.
- Not device proof. Zen device verdict final: update,
  open big book twice, second open should be fast and
  show no download.

## 1.17.5 — 2026-12-23

Sync fix: opening a book no longer claims the stale
place newest. Every open merges first. Newer remote
place prompts. See SYNC-FIX-1175-20261223.md.
Mirror live, GitHub v1.17.5 digest match.
Device proof owed.

## 1.17.6 — 2026-12-23

Adaptive phone, e-ink, tablet layouts. Compact phone
values unchanged. E-ink rules unchanged at all widths.
Tablet: bigger Home cards, Library two columns,
Detail/Settings/Login centred caps, reader one-column
measure cap 760dp, two columns wide landscape, drawer
and sheet tablet widths. See ADAPTIVE-1176-20261223.md.
Tests 100 pass, lint pass, signed Oracle build.
APK 19,528,764 bytes, SHA-256
038a14dc84767b476afd89ae3f3946d6b43756e3874bf0ff9f35709274ea2d9e.
Mirror live verified (manifest, download hash, Range
206). GitHub source a54cea2b, release v1.17.6 asset
digest match. Device proof owed: phone, Y700,
Tab A11+, Bigme.

## 1.17.7 — 2026-12-23

Tablet audit fixes: resolved reader columns (AUTO
wide landscape only, never phone/e-ink), keep-one-line
off in two-page mode, Browse load-more three rows,
Home arrow one visible page, sharper big covers,
e-ink dialog cap 560dp, Library three columns wide
landscape. Tests 100 pass, lint pass, signed Oracle.
APK 19,528,940 bytes, SHA-256
741d9b2d7951216e789f5426174c4a0f83a971d9bcaf7377a019240b8edbecbb.
Mirror live verified. GitHub source 270b6846,
release v1.17.7 digest match. Device proof owed.

## 1.17.8 — 2026-12-25

Next-chapter tap fix (Zen screenshot: Carefree Path of
Dreams Chapter 36 end, right tap stuck, chapter list
jump worked, Patreon URL off right edge). Wrap CSS in
readable copy (.fixed2), stuck-turn recovery jumps next
chapter at chapter end or shows Next chapter button,
Previous/Next chapter buttons in bottom bar, PixelCopy
tap timeout. See NEXT-CHAPTER-1178-20261225.md.
Tests 102 pass, lint pass, signed Oracle build, cert
CN=Zayi Reader SHA-256 2b162bd0…73b7 match, APK
19,545,480 bytes, SHA-256
18d77696246b82032ab746a764bf3defdf77756acbeea2a8425975387bdc2d00.
Mirror live verified manifest/download hash/Range 206.
Device proof owed: Zen right tap Chapter 36 to 37.

## 1.17.9 — 2026-12-25

Zen order: delete Next chapter button, and Previous
chapter button. Removed bottom-bar Previous/Next row
and stuck-turn recovery button bar; bottom band back
to 44dp (62dp with remaining time), no wasted row.
Kept 1.17.8 fixes: right tap chapter-end auto jump,
left tap chapter-start auto jump, long URL wrap,
PixelCopy timeout. Chapter list/tap/swipe unchanged.
Tests 102 pass, lint pass, signed Oracle, cert
CN=Zayi Reader SHA-256 2b162bd0…73b7, APK
19,545,560 bytes, SHA-256
bfbcf6b7b5a6a7073ce9b9f6cc87e37390bf0c9306de4d00faba438d5f63a2ff.
Mirror live verified manifest/download Range 206.
Geometry proof proofs-1179-no-chapter-buttons.png.
Device proof owed.
