# Zayi Reader

A personal Android e-reader for one reader with a large novel library.
It talks to the owner's books server API. It does not use OPDS.
The server is the source of truth. This app is a client.

Design read: a personal library and reader for one reader with 4,000+ long
novels. Main job: resume reading fast, then find the next book.

## What it does

- Login with an ID and password only (1.11.1). The usual server
  address is set inside the app and is not shown. A small Advanced
  link reveals the server address and a per-device token fallback
  for the rare case they are needed. A different address saved
  before is kept. The password is sent to the server only and is
  never stored. The server returns a device token, stored
  encrypted with an Android Keystore key.
- Home rows: Continue reading, Recently updated, Recommended by genre,
  Random picks. Cache first, then the server answer. Big row arrows and
  swipe. Pull to refresh.
- Browse with genre multi-select, status, chapter range, and sort.
  Search uses the server fuzzy search, so a typo still finds the book.
- Book detail: cover, author, status, chapters, size, updated date,
  synopsis, signals, series volumes. Read is the one primary action.
  Then Download for offline, Mark finished, Follow for new chapters.
- Library of downloads with sizes and a storage total. Works offline.
- Downloaded books gain new chapters and proofread
  chapters by delta (1.14.5, fixed 1.15.5). A chapters
  delta never stores the server proofread manifest as
  held; only a proofread merge does, and only for
  chapters truly replaced or held. DB v7 clears held
  manifests once and staged proofread files are purged
  once, so a poisoned copy heals on the next check with
  download and progress untouched. Staged work merges
  before open (local files only, book-file mutex). The
  manual check throws on failure; "Already up to date"
  means the server was reached and sent nothing.
- Reader on the Readium EPUB navigator: paged and scroll modes, typography
  bottom sheet (font size, line spacing, margins, paragraph spacing,
  first-line indent, alignment, serif / sans / custom font), dark,
  light, sepia, and e-ink themes, chapter drawer, tap zones (left 1/4 back,
  right 1/4 forward, centre for chrome), volume keys.
- Reader display depth (1.1.0): edge slide for brightness (left edge) and
  font size (right edge), warm blue-light filter with strength control
  (never in e-ink mode), custom font import from a file (checked, stored
  app-private), keep-last-line context strip after a page turn, and a
  remaining-time estimate for chapter and book from word counts and
  measured pace.
- Auto day/night theme (1.1.0): follow the system setting or a schedule
  with day and night start hours. E-ink mode always wins.
- Progress saves locally on every page turn, then syncs to the server.
  Offline writes queue in Room and flush with WorkManager. Latest timestamp
  wins. Automatic sync never rewinds. A manual chapter jump sends an
  explicit flag and may rewind.
- One daily digest notification when followed books gain chapters.
  No per-book alerts. No FCM, so it works on e-ink and de-Googled devices.
- In-app updates from GitHub Releases: check at most once a day on launch,
  plus a manual check in Settings. The changelog shows before download.
  The download is checked against the release record when one is
  present, else against a `SHA-256: <64 hex chars>` line in the
  notes. The update dialog shows the notes as plain words, with
  markdown marks and the hash line removed.
- E-ink mode for the Bigme B6 (audited 1.14.4): pure black on
  white everywhere, no animation (no ripple, overscroll, menu or
  dialog fades, animated tab pill, sheet or drawer slides, or
  spinners), 56dp rows, paged reading (left edge back,
  centre double tap shows or hides the bars, right side
  forward; More menu Reading mode and a corner Bars
  button in a reserved band below the text as labelled
  ways in and out), Browse paging by button, grey covers and book images,
  and a ghosting full-refresh flash every 6 page turns by
  default (Settings: off, 3, 6, or 10). E-ink devices are
  detected on first run; the manual theme choice always wins.
- Continue cards resume in one tap (1.2.1). Details are the info
  button or a long press. Search sits at the top of Home. Browse has
  a labelled sort row, a result count, and Clear all.
- Reader depth (1.3.0-1.5.0): text settings live preview, Novel /
  Compact / Comfort presets plus a saved personal preset, chapter
  go-to, keep-last-line strip with bars on, remappable tap zones,
  large e-ink forward zone, page backgrounds, two-page tablet
  layout, reading ruler, auto page turn, warm filter schedule.
- Statistics (1.4.0): today, week, all time, gentle streak, pace
  by genre. Finish planner and catch-up count on book details.
  Author shelf and numbered series map.
- Bookmarks and quotes (1.6.0): save a paragraph with a colour and
  note, search, share, jump back. Dictionary and translate look-up.
  Save to Bookmarks (1.11.0) sends a quote to Bookmarks with the
  sign-in already on the device. A repeat stays one copy.
- Read-aloud (1.7.0): device voice, chapter auto-advance, speed,
  pitch, sleep timer. Offline, no account.
- Recap and arcs (1.8.0): end of last chapter, spoiler-safe name
  list from chapters already read, story arc map. On-device only.

- Plain words and safe taps (1.12.0): errors never show codes,
  host names, or server text. An ended sign-in says so and offers
  Sign in again. The Advanced address field is empty while the
  usual address is in use. Sign out asks first and keeps the
  saved address. Recap names come from chapters before the
  current one. Deletes ask first. The bookmark button toggles.
  Reader loading and error states have a Back button. Settings
  answers beside the control that was tapped.
- E-ink and cover rating (1.12.1): a new install on an e-ink
  reader (Bigme, BOOX, and kin) starts in the e-ink theme with a
  white home. A saved theme is never changed. Covers carry a
  small bottom bar with rating and reads when the server knows
  them. The update file goes to the installer with a grant the
  installer can pass on, from the external app cache, so the
  Bigme B6 install finishes in the app.
- Menus and colours (1.13.0): recap closes the chapter list,
  series Back returns to the first book, reader top bar uses a
  labelled More menu, listen has a mini bar, tabs keep their
  place, Browse filters apply during search, Reading settings
  has groups, one Book font choice, plain labels from the menu
  audit, one-time e-ink colours prompt for saved dark themes,
  radius 12 on every shape, serif titles, copper discipline,
  sepia/cream/sand contrast fixes, badge and placeholder cover
  fixes, quote colour swatches, calm chapter row, e-ink sheets
  and switches without animation.
- Cover star gate (1.13.1): the cover star rating shows only
  with 10 or more votes. Reads still show on their own. If
  neither qualifies, there is no badge bar.
- Browse density (1.13.2): 3 books per row on a phone, more
  columns on wider screens at the same cover width. The
  persistent filter menu is compact: 52dp search, 44dp chip
  rows (44dp tap targets), one 48dp Chapters Min-to-Max row.
  Narrow covers use the compact badge words (star plus count,
  10-vote gate unchanged) at 12sp. Cover badge backs are
  see-through: rating bar black at 45% with a text shadow,
  plain New the same scrim, "N new" copper at 72%. E-ink
  badges stay solid black and white.
- Type rhythm and safe area (1.13.3): all 15 type styles
  share trimmed line heights with font padding off, so a
  spacer is the real gap on Detail, recap, glossary, and
  Settings. Long text is cleaned into paragraphs
  (cleanParagraphs) and spaced 12dp. Detail, reader chrome,
  and Login respect the status/navigation insets; tab screens
  already did through the Scaffold. Status bar icons follow
  the app theme.
- Rail arrows (1.13.3): Home row arrows show only for mouse
  or stylus hover input, detected from pointer type. Touch
  hides them and swipes instead.
- Scroll, search, and stats (1.16.0): scroll mode stays on
  across chapters and reopen; side taps do not turn pages
  in scroll mode (switch in Settings, default off). Search
  in this book from the More menu, offline on a downloaded
  book. Who is this? shows a spoiler-safe name card. Book
  page shows plain offline status. Library stats show
  chapters a day at your pace, with a Settings switch.
  Listen keeps speed, sleep timer, and next-chapter
  continue; the paragraph being read is marked in Quotes
  and notes. Sentence highlight is not shipped.

## Design choices, with reasons

- House tokens match the books server: dark `#14161a` background,
  `#1c1f25` panel, `#262b33` bar, `#2c313a` line, `#d9d4cb` text,
  `#9a948a` muted, copper `#d08a4e`, radius 12. Light `#f6f1e7` and
  sepia `#efe2c8` for reading. Reason: the app and the web library are
  one product and must feel like one product.
- Rows work like Netflix, with big centred arrows. Reason: rows hold many
  books and small corner buttons fail on touch and on e-ink.
- Little facts always show: status, chapter count, file size, New badge,
  progress. Reason: the reader decides from facts, not from covers alone.
- Plain labels in ASD-STE100 style. Reason: short labels scan fast.
- No gradients, no glass, no emoji icons, no fake data, no dead controls.
- One module, manual navigation, manual wiring. Reason: one reader, one
  server, V1 scope. Split only when build time hurts.
- All Readium calls sit in `reader/ReadiumGateway.kt`. Reason: a toolkit
  API change is then fixed in one file, not across every screen.

## Server API (library-server 0.10.0, aligned 2026-12-06)

The client codes against the live server shapes. JSON keys are snake_case.
Unknown fields are ignored. Most fields may be missing or null.

- `GET /api/home?limit=` returns `{generated_at, row_order, rows}` where
  `rows` has keys `continue`, `updated`, `recommended`, `random`, each a
  list of cards. The token device personalises the continue row.
- Card fields: `id`, `title`, `author`, `status` (`Ongoing`, `Completed`,
  or null), `chapters`, `size_bytes`, `cover_url`, `genres`, `updated_at`
  (epoch seconds), `new_badge`, `progress` (object or null), `finished`,
  `follow`, `download_url`, `group_title`, `volume_count`.
- `GET /api/books?genres=a,b&status=&min_ch=&max_ch=&grouped=1&sort=&page=&per_page=`
  returns `items`, `page`, `pages`, `total`. Sort is `updated`, `chapters`,
  or `title`. Genre names come from `GET /api/genres` (`[{name, count}]`).
- `GET /api/search?q=` returns `hits` with card fields. Fuzzy: a typo
  still finds the book.
- `GET /api/books/{id}` returns the card fields plus `synopsis`, `signals`
  (one object: rating, votes, reads, sources), `series_volumes` (cards),
  and canonical `progress`.
- `GET /api/books/{id}/download` returns the EPUB file (Range supported).
- `GET /api/books/{id}/cover` returns the cover image (ETag supported).
- `PUT /api/progress/{book_id}` takes `device_id`, `chapter_index`,
  `position` (0 to 1), `percent` (0 to 1), `updated_at` (unix SECONDS,
  when the position was read), and `explicit` (true only for a manual
  jump). Reply is `{accepted, progress}`. A stale write gets 409
  `progress_conflict` with the canonical row; the app adopts it and does
  not retry. The Readium locator JSON stays on the device; the server
  stores chapter and position only.
- `GET /api/progress` returns `{count, items}` of progress rows.
- `PUT /api/books/{id}/finished` takes `{"finished": true|false}`.
  `PUT /api/books/{id}/follow` takes `{"follow": true|false}`.
- `GET /api/updates?since=<unix seconds>` returns `{since, generated_at,
  count, items}` of cards for followed books with new chapters.
- `POST /api/auth/login` takes `{username, password, device_name}` and
  returns `{token, username}`. A bad ID or password is a generic 401.
- Auth is `Authorization: Bearer <token>` on every other call. Public reads work
  without a token; writes and personal reads need one. A bad token is 401
  even on public reads.
- App writes work through the public host: Caddy passes bearer PUT/DELETE
  on the progress, finished, and follow routes to the origin, which
  validates the token.

If the server shapes change, change `data/api/Dto.kt` first.
The UI reads domain cards, not DTOs, so screens should not need changes.

## Build

Needs JDK 17, Android SDK platform 35, build-tools 35.
Versions are pinned in `gradle/libs.versions.toml`: Kotlin 2.1.20,
AGP 8.9.2, Gradle 8.13, compile and target SDK 35, min SDK 26,
Readium 3.1.2 from Maven Central.

The Gradle wrapper is in this tree:

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

Debug builds use application id `id.zayi.reader.debug`, so a debug build
and a release build can sit on one device.

Release signing reads `keystore.properties` in the project root:

```
storeFile=/path/to/release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

That file and every keystore are git-ignored from commit one. Without the
file, release builds are unsigned. Every release must use the same signing
key, or Android refuses the update and forces an uninstall.

Before a release: bump `versionCode` and `versionName` in
`app/build.gradle.kts`, build, secret-scan the tree and the APK, then
publish the APK on GitHub Releases with the changelog and a
`SHA-256: <hex>` line in the notes. The update repo is fixed in the
app (`zayi0702/zayi-reader`); there is no setting for it. The repo is
public and the APK holds no secrets, so no token is needed to check
for updates.

## Project layout

```
app/src/main/java/id/zayi/reader/
  MainActivity.kt        tabs, rail on tablet, detail and reader push
  ZayiApp.kt             manual wiring
  ui/home/               Netflix rows, cache-first, pull to refresh
  ui/browse/             filters, sort, fuzzy search, grid
  ui/detail/             facts, Read, download, finished, follow, volumes
  ui/library/            downloads, sizes, delete, offline
  ui/reader/             Readium host, chrome, drawer, text sheet
  ui/settings/           account, themes, reader defaults, updates
  ui/login/              ID and password; Advanced holds address + token
  ui/common/             cards, cover, states, plain formatting
  ui/Theme.kt            house tokens, dark/light/sepia/e-ink
  data/api/              OkHttp client and DTOs
  data/db/               Room: book cache, downloads, progress, queue
  data/sync/             WorkManager sync, daily digest, update checker
  data/BookRepository.kt cache, downloads, progress rules
  data/SecretStore.kt    Keystore-encrypted token
  data/ServerAddress.kt  usual address, custom address kept
  data/SettingsStore.kt  app and reader settings
  reader/                Readium gateway and read-aloud
```

## Public repo rules

- No tokens, passwords, or keystores in code, config, or commit
  messages. Ever. The one exception is the public usual server
  address in data/ServerAddress.kt. It is not a secret.
- `.gitignore` covers `local.properties`, `*.keystore`, `*.jks`, and env
  files from commit one.
- Test data uses fake titles and fake servers only.
- Secret-scan before every push and every release.
