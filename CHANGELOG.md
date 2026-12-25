## 1.17.9 — 2026-12-25

- Previous chapter and Next chapter buttons are
  deleted. The bottom bar is progress and position
  only again, with no wasted button row.
- Right tap at a chapter end still jumps to the
  next chapter. Left tap at a chapter start still
  jumps back. Chapter list, tap and swipe stay.
- Long links still wrap inside the page.

## 1.17.8 — 2026-12-25

- Right tap at a chapter end no longer sticks. If a
  page turn does not move, the reader jumps to the
  next chapter, or shows a Next chapter button.
- Previous chapter and Next chapter buttons now sit
  in the bottom bar, always visible with the bars.
- Long links wrap inside the page. A long Patreon
  address no longer runs off the right edge or
  widens the page.
- A page tap can no longer vanish while the
  keep-one-line strip is captured.

# Changelog

## 1.17.7 — 2026-12-23

- Tablet audit fixes. Two-page reading now follows
  screen width: wide landscape only for Auto, never
  on phone or e-ink.
- Keep-one-line strip turns off in two-page mode.
  It mixed both pages into one line.
- Browse loads more books earlier on tablet, three
  rows from the end at any column count.
- Home shelf arrows jump one visible page.
- Big tablet covers decode sharper. E-ink dialogs
  cap at a readable width. Library uses three
  columns on wide landscape.

## 1.17.6 — 2026-12-23

- Phone, e-ink, and tablet layouts are all tuned.
  Phone layout is unchanged. E-ink keeps black and
  white, big targets, and no animation.
- Tablet Home shelves use bigger covers and wider
  side padding. Browse keeps more books per row.
  Library downloads use two columns on tablet.
- Book details, Settings, and sign-in stop
  stretching across a tablet screen. They sit
  centred at a readable width, with a bigger
  detail cover.
- Tablet reading: one page caps at a readable
  line width and centres. Side margins still turn
  pages. Two pages use the full width in
  landscape. Chapter drawer and reading sheets
  get tablet widths.

## 1.17.5 — 2026-12-23

- Reading place sync fixed. Opening a book on a
  second device no longer makes its old place look
  newest, so phone and tablet open the same chapter.
- Every open checks the other device place first.
  The screen says when it synced to a newer chapter.
- A newer place found while reading asks first,
  like Moon+: Go there or Stay here. No silent jump,
  no silent overwrite.
- A manual chapter jump on another device is
  followed, even when it goes back.

## 1.17.4 — 2026-12-23

- Books open fast again. Opening no longer waits on
  a fresh place sync, and a busy server adds under a
  second, not seconds.
- Downloaded books stay downloaded. A size change
  after new chapters merge no longer deletes the
  book and downloads it again.
- Preparing the readable copy and merging new
  chapters are much faster on big books, and the
  screen says what it is doing.

## 1.17.3 — 2026-12-23

- Page shake fix. The page height no longer moves
  when system bars come and go. Brightness, warm
  filter, and ruler changes no longer reflow the
  page. No scrollbar thumb or overscroll bounce
  in reading mode. Layout stays stable.

## 1.17.2 — 2026-12-23

- Battery in reading mode is now a battery icon
  with the percent inside it. Fill shows charge.
  A bolt shows while charging. Every theme,
  e-ink included, no overlap with the page.

## 1.17.1 — 2026-12-23

- Reader bars no longer cover the page. Header sits
  below the camera cutout. Footer never clips the
  last line.
- Reading mode shows chapter, percent read, time,
  and Battery percent in one clear row, every theme.
- Footer time left is short and fits one line.
  Long book titles show two lines in the header.

## 1.17.0 — 2026-12-23

- E-ink reader fills the page. No Bars button, no
  notification bar. One slim row shows chapter and
  percent read, the time, and battery.
  Right tap turns the page, even at the edges.
  Double-tap the middle for the bars.
- Continue sync fix, offline queue flush first,
  visible sync status, tap zone preview. No ads.

## 1.16.2 — 2026-12-22

- Continue sync fix. Returning to the app refreshes
  Continue. Opening a book syncs your place first.
  Phone reading now shows on tablet.

## 1.16.1 — 2026-12-18

- Proofread badges on Continue cards now show in full.
  In 1.16.0 they were cut short beside the info button.

## 1.16.0 — 2026-12-18

Scroll mode stays scroll mode. Search inside a book.
A calmer, richer look for the whole app.

- New look: covers stand on their own like books on a
  shelf, with a spine edge and soft shadow. No more
  boxes inside boxes.
- Buttons feel solid now. Press, hover, focus, off,
  and loading states are all clear. Read and Download
  carry small icons.
- The floating button now says Continue. It no longer
  covers book titles as a plain round button.
- Bottom bar is quieter: copper icon, clear label.
- Proofread badges no longer hide under the info
  button on Continue cards.
- Empty and loading screens, sign-in, Library stats,
  and section heads share the same bookish style.
  Light, sepia, dark, and e-ink colours all keep it.

- Search in this book: More menu, type a name, skill,
  or place. Results show chapter and a short piece of
  text. Tap one to jump there. Works offline on a
  downloaded book.
- Who is this? in the More menu. Name card shows
  first chapter, other spellings, and first mention.
  Nothing from chapters ahead. No card yet says so
  plainly.
- Book page shows plain offline status: chapters on
  this device, new chapters waiting. Improved
  chapters merge on their own.
- Library reading stats show about how many chapters
  a day at your pace. Switch in Settings hides stats.
- Listen keeps speed, sleep timer, and next-chapter
  continue. Paragraph being read is marked in
  Quotes and notes.

- Turn on "Scroll instead of pages" and it stays on
  across chapters. Next chapter, previous chapter,
  and chapter-list jumps all keep scrolling.
- Before, the next chapter came back as pages.
  You had to turn scroll on again.
- Scroll stays on until you turn it off. It is
  saved, so reopening the book keeps it too.
- In scroll mode, tapping the left or right side
  no longer turns the page. Swipe to scroll.
  Centre double-tap still shows or hides the bars.
  A new switch can bring side-tap turns back.

## 1.15.5 — 2026-12-12

Improved chapters now reach a downloaded book.
Old text no longer stays stuck.

- A new-chapters update no longer marks improved
  chapters as already on the device. It fetches
  the improved text too.
- This update heals books already stuck. The next
  check fetches every improved chapter. Your
  download and your place stay as they are.
- Staged chapters merge before the book opens.
  A fast reopen shows the new text.
- "Check for improved chapters" now shows a real
  error when the check fails. It no longer says
  "Already up to date" by mistake.

## 1.15.4 — 2026-12-11

- E-ink Bars button no longer covers the last line.
  Its corner band is kept clear below the text.

## 1.15.3 — 2026-12-11

- E-ink reading mode works from the middle of the page.
  Double-tap the centre to hide or show the bars.
  Before, the middle turned to the next page instead.
- The More menu has Reading mode (hide bars).
  In e-ink reading mode, a Bars button stays in
  the bottom corner.

## 1.15.2 — 2026-12-10

- Browse "Loading more books" no longer sticks.
  Next page loads ahead, times out with Try again,
  and can be cancelled. Leaving and returning
  resumes the next page, books kept.
- Search shows books saved on this device at once,
  typo and all, while the server answer loads.
  With no connection, the saved matches stay.
  A typo in a title or author name still finds a
  saved book. Punctuation and accents do not matter.
- Book covers stay saved on the device longer.
  Home and Browse paint at once, and seen covers
  still show with no connection.

## 1.15.1 — 2026-12-10

- Browse no longer stays on "Loading books" after
  leaving and returning mid-load.
- Browse books warm up behind Home, so first tap
  shows saved books at once.

## 1.15.0 — 2026-12-08

See if a book is machine translated. See how much
proofread is done.

- Book covers show a small badge. "MTL" means rough
  machine translation. "Proofread 3%" means proofread
  has started. A tick and "Proofread" means every
  chapter is done.
- The book page says it in full. For example:
  "Translation: Rough machine translation (MTL)" and
  "Proofread: 150 of 4,857 chapters (3%)".
- Improved chapters arrive automatically. You do not
  need to download the book again.
- Browse has a new Proofread choice. Pick All,
  Proofread started, Fully proofread, or Not
  proofread yet.
- Settings, Look: one switch shows or hides rating,
  New, proofread and MTL badges on covers.

## 1.14.5 — 2026-12-08

Improved chapters reach downloaded books.

- When chapters are proofread on the server, the app
  checks on open and downloads only the changed
  chapters, not the whole book.
- Text never changes while you read. Improved
  chapters wait beside the book and merge when you
  close it, so your exact place stays put. They
  show next time you open the book.
- A fresh download already holds the improved text.
- Book page: "Check for improved chapters" for a
  downloaded book. Offline reading is unchanged;
  edits simply wait for a connection.

## 1.14.4 — 2026-12-07

E-ink mode, audited and fixed.

- Ghosting clears itself: every 6 page turns the page
  flashes black, then white. Change it in Settings,
  "Clear ghosting while reading": off, or every 3, 6,
  or 10 pages.
- No animation in e-ink colours: no ripple, no
  overscroll, menus and dialogs open in one frame,
  the tab bar changes in one frame, sheets and the
  chapter list do not slide, sliders move in steps.
- Browse pages by button in e-ink colours: Previous
  page and Next page replace the whole page. Nothing
  loads on its own; Load more is a button.
- Reading always uses pages in e-ink colours, with
  most of the page turning to the next page. Scroll
  mode and edge slide return with colour themes.
- Book images show in grey in e-ink colours, covers
  included. Progress moves in 5% steps, so the panel
  does not repaint for nothing.
- Home gets a Refresh button in e-ink colours instead
  of pull-to-refresh.

## 1.14.3 — 2026-12-07

Reading settings in the order you use them.

- Most used first: brightness, warm filter, font
  size, line spacing, page margin, paragraph
  spacing, book colours.
- Middle: alignment, first line pushed in, and
  the control switches (last line, double-tap).
- Least used last: ready-made styles, my style,
  book font and adding your own font, page tap
  areas, page background and columns.

## 1.14.2 — 2026-12-07

Reading mode needs a double tap.

- Double-tap the centre to show or hide the bars.
  One accidental centre tap does nothing, so the
  last row stays visible.
- Side taps still turn pages. Top and bottom edge
  taps still show or hide the bars.
- Turn it off in Settings or Reading settings:
  "Double-tap centre for reading mode".

## 1.14.1 — 2026-12-07

Audit round two.

- Closing the Genre menu any way applies your picks
  once, not only the Done button.
- Quotes sheet height is bounded, so it never takes
  the whole screen on a tall phone.
- Lint is clean of errors. Dependency upgrades stay
  pinned on purpose until a tested upgrade round.

## 1.14.0 — 2026-12-07

Finish pass: faster, steadier, nothing lost.

- Home loads only the rows near your screen, not every
  cover at once. Quotes and notes do the same.
- Slider changes save once when you let go, not many
  times while you drag. Live preview stays instant.
- Browse genre picks load once when you tap Done.
  Search and chapter Done load at once and close the
  keyboard.
- Settings notices use the error colour only for
  trouble. Good news stays in the house colour.
- Your place survives rotation and the app being
  closed by Android: tab, book page, and reader return.
- Back from a tab goes Home first. Tapping the current
  tab again returns to its top.
- Updates can never wipe your progress, downloads,
  quotes, or sessions to fix a database change.

## 1.13.20 — 2026-12-07

Floating continue button, instant open, Browse offline.

- A floating button bottom-right opens the book you read
  last, at your exact place, from any screen. Toggle in
  Look settings, on by default. Hidden in the reader.
- Books open instantly from your device. New-chapter
  checks run in the background, never blocking reading.
- Browse shows your last loaded books at once on a slow
  connection, refreshes behind them, retries quietly.
  No blank error screen when saved books exist.

## 1.13.19 — 2026-12-07

Pages fill the screen, boxes breathe, audit fixes.

- Reader pages now fill the page height. The large blank
  space at the bottom is gone, except at a chapter end.
- Button boxes no longer stick to each other. Consistent
  gaps between boxed rows everywhere, drawer included.
- A book that fails to open is never deleted before its
  replacement download finishes.
- Go to chapter with a wrong number explains the range
  instead of jumping and losing your place.
- Library search can always be cleared. Browse results
  never go stale. Ranking retries after a failure.
- Quote saving confirms visibly. Switch labels toggle.
  Cover flicker fixed. Plain update error words.
- Continue reading updates at once: the book you just
  read moves first when you return Home.
- Cards in a row are now equal height.

## 1.13.18 — 2026-12-07

New chapters arrive without downloading the whole book again.

- A downloaded ongoing book checks for new chapters when
  you open it. Only the new chapter files download, then
  they merge into your copy. Your place and bookmarks
  stay where they were.
- The book page shows a "Get 12 new chapters" button
  when new chapters are waiting.
- A short note tells you when chapters were added.
- If old chapters changed on the server, the book
  downloads clean in full instead of mixing copies.
- Wi-Fi only downloads still apply. Offline reading
  never waits for the check.

## 1.13.17 — 2026-12-07

Recap text reads clean.

- Apostrophes and other marks in the Where was I
  recap no longer show as raw codes like &#x27;.
  They read as the real characters.
- The same fix covers book synopses.

## 1.13.16 — 2026-12-07

One tap to update, and no download twice.

- When an update is available, the main button in
  Settings says Download update. One tap downloads
  and opens the installer.
- A small Check again button sits beside Changelog.
- If the update file already downloaded but install
  did not proceed, the file is kept and checked. The
  button says Install update. It does not download
  again. The kept file goes away once installed, or
  when a newer version appears.

## 1.13.15 — 2026-12-07

Update downloads resume if the connection drops.

- A long update download can stop part-way on
  phone data or through the tunnel.
- The app now continues from the byte it reached
  instead of starting over or failing.
- Size and hash are still checked before install.

## 1.13.14 — 2026-12-07

Updates no longer depend on GitHub alone.

- The app checks your own books server first for
  updates. GitHub limits and outages cannot block
  the check.
- The update file also downloads from your server,
  with GitHub as the second address. Size and hash
  are checked either way.
- The Changelog button under Check for updates has
  clear space. It no longer sticks to the button.

## 1.13.13 — 2026-12-07

Checking for updates works on phone data too.

- GitHub limits update checks from one connection.
  Phone carriers share one connection across many
  people, so the check could fail with no clear reason.
- The app now tries a second way that has no such
  limit, and tries again once on a passing failure.
- If a check still fails, it says why in plain
  words: limit, no connection, too slow, or a
  GitHub problem.

## 1.13.12 — 2026-12-07

Recap is fixed. Choices stay in Settings.

- "Where was I? Names and story parts" no longer
  force closes the app. If a book has no recap yet,
  it says so in plain words.
- "Show last line of previous page" is on by default.
  Turn it off in the reader text menu or in
  Settings, under Reading.
- Settings has a new Look part. Choose cover badges,
  row arrows, and loading more books as you scroll.
  The old look stays the default.
- Anything you can tap now looks like a button,
  with a back and a border. No pure text links.

## 1.13.11 — 2026-12-07

A red dot shows when an update is ready.

- The Settings button gets a small red dot
  when a newer version is available.
- Settings also shows the dot by App updates,
  with the new version number in plain words.
- The app checks quietly when it opens and
  every six hours while it stays open.
  It does not pop up or nag.
- Tap Check for updates in Settings to install.
  The dot clears after the update.

## 1.13.10 — 2026-12-07

Page margin is easy to find. The page uses more height.

- Reading settings now calls it Page margin.
  It was called Side space before.
- Pick Narrow, Normal, or Wide in one tap.
  The slider below still sets an exact margin.
  The preview at the top follows as you change it.
- The top and bottom bars are thinner.
  More of the screen is book, less is empty space.
  Page turns do not shift when bars show or hide.

## 1.13.9 — 2026-12-07

See what changed, inside the app.

- Settings has a small Changelog button
  under Check for updates.
- Tap it to see what changed in this version
  and recent versions, in plain words.
- The notes come with the app. No connection
  is needed to read them.

## 1.13.8 — 2026-12-07

A bad download now heals itself.

- The app checks every downloaded book.
  Empty, short, or damaged files are thrown away.
- A book that will not open is downloaded once more
  on its own. No manual clear is needed.
- Large books open again. The server sent empty files
  for books over 16 MB; that is fixed on the server too.

## 1.13.7 — 2026-12-07

Browse loads more books as you scroll.

- Browse now loads the next page on its own.
  It starts three rows before the end.
  You do not need to tap Load more.
- While a page loads, the foot of the grid says
  "Loading more books" with a small spinner.
  The grid does not jump when the page lands.
- The Load more button stays as a fallback.
  If a page fails, the foot shows the error
  and a Try again button. It does not retry on its own.
- Changing Genre, Status, Sort, or search starts again
  at the top with page one.
- At the end it says how many books were shown.
- Ranking This month now shows its note once,
  not twice.

## 1.13.6 — 2026-12-07

Home has a Ranking row. Rows are in a new order.

- Home order is now Continue reading, Recommended by
  genre, Ranking, Recently updated, Random picks.
  The books web page uses the same order.
- Ranking shows the most viewed books first.
  Tap the selector to change it: Views · All time,
  Views · This month, Rating · All time, or
  Rating · This month.
- Each ranking book shows its place and fact.
  For example, #1 · 80M views, or #1 · ★4.7 · 31.7k votes.
- This month needs two readings of the counts.
  Counts were first saved on 6 Dec 2026.
  So This month says "Not enough history yet" for now.
  It starts after the next weekly update.
  It never shows all-time counts as this month.
- A rating needs 10 or more votes to rank.
  A few 5-star votes cannot beat a loved book.
- The Genre menu in Browse now opens under its dropdown
  and scrolls. It no longer covers the search row.

## 1.13.5 — 2026-12-07

Browse filters are three dropdowns in one row.

- Browse opens with two rows at the top. Search is row one.
  Genre, Status, and Sort are row two, side by side.
- The three dropdowns stay on screen. There is no Filters
  panel to open first.
- Each dropdown shows what is picked. For example, Genre
  shows All, or Fantasy, or Fantasy +1 for two genres.
- Tap Genre to pick one genre or more. The menu stays open
  while you pick. Tap Done or tap outside to close it.
- Tap Status to pick Any, Ongoing, Completed, or Not known.
- Tap Sort to pick Updated, Most chapters, or Title A to Z.
  The chapter range is in the Sort menu too: Min to Max.
  A chapter limit shows on the Sort dropdown, for example
  Sort · 100–500 ch.
- Clear filters is in each menu. It keeps your search words.
  It removes only the filter picks.
- Filters still apply while you search.
- Browse still shows 3 books per row on a phone. Every
  dropdown and menu pick is still easy to tap.

## 1.13.4 — 2026-12-07

Browse filters fold away. More room for books.

- Browse now opens with two rows at the top. Search is
  row one. Filters is row two.
- The Filters bar shows how many filters are on. For
  example, a small 3 means three filters are on.
- Tap Filters to open the panel. Genre, status, sort,
  and chapter range are inside it. Clear filters is
  inside it too.
- Tap Filters again to close the panel.
- The book count sits on the Filters row. It takes no
  extra row.
- Filters still apply while you search. They apply with
  the panel open or closed.
- Clear filters keeps your search words. It removes
  only the filters.
- Browse still shows 3 books per row on a phone. Every
  button and chip is still easy to tap.

## 1.13.3 — 2026-12-07

Text sits even. Top buttons clear the status bar.

- Book details: the top bar no longer sits under the
  status bar. The same fix covers the reader top bar and
  the sign-in screen.
- Line spacing is even on every text screen. Gaps between
  lines and sections are the same on book details, recap,
  word look-up, and Settings.
- The book summary reads as clean paragraphs with even
  space between them. Recap and word meanings do the same.
- Status bar icons stay readable in light and dark colours.
- Home rows have no scroll arrows on touch. They covered
  the books. Swipe the row instead. With a mouse or stylus,
  the arrows still show.

## 1.13.2 — 2026-12-07

Browse shows more books. Filters take less room.

- Browse shows 3 books per row on a phone. Wider screens
  show more per row, at about the same cover size.
- The filter menu is smaller. Search, genre, status, sort,
  and chapter range stay on screen, but each row is shorter.
  Every chip is still easy to tap.
- Chapter range is one short row: Chapters, Min, to, Max.
  The number keyboard opens for it.
- Book titles fit the narrower cards. Long titles end
  cleanly instead of pushing the facts down.
- The rating bar on covers is more see-through, and so is
  the New badge. The words stay easy to read.
- The rating still shows only with 10 or more votes.

## 1.13.1 — 2026-12-07

Cover star needs votes behind it.

- The star rating on a book cover now shows only when at
  least 10 people have voted. A rating from a few votes
  no longer gets a badge.
- The read count still shows when the server knows it,
  with or without the star.
- If neither the star nor the read count qualifies,
  the cover has no badge bar.

## 1.13.0 — 2026-12-07

Menus make sense. Colours calm down.

- Where was I opens on the page. The chapter list closes first,
  and tapping a part of the story lands on the page.
- Books in a series: Back returns to the first book page.
  It no longer drops you back to the tabs.
- The reader top bar has room for the title. Listen, Bookmark,
  and Quotes and notes are in one More menu with words.
- While listening, a small bar shows Listening or Paused.
  Pause and Stop are one tap away, with no sheet to open.
- Home, Library, and Settings keep their place. Scroll, search,
  and sort stay where you left them.
- Browse filters stay on screen while you search, and they
  narrow the search results. Chapter limits apply at once,
  the same as the chips.
- Tapping Search on Home opens Browse with the keyboard ready.
- Reading settings is the new name for the text sheet. It has
  groups: Text, Page, Comfort, and Controls.
- Settings has one Book font choice, not two. App colours and
  Book colours say what each one changes.
- Plain words in more places: Ready-made styles, My style,
  Side space, Page tap areas, Voice height, Stop after,
  Parts of the story, and more.
- Empty Home and Library screens have a Browse books button.
- On an e-ink reader with dark colours saved, the app asks once:
  Use e-ink colours? Your answer is remembered.
- One corner shape everywhere. Buttons are no longer pills.
  Book and section titles use a serif face.
- Copper is used less. It now marks the main action, the picked
  choice, and new chapters with a number.
- Sepia, cream, and sand text is darker, so it is easier to read.
- The New badge no longer wraps on small covers. Covers with no
  picture look like a plain book cover.
- Quote colours show a colour box with the name.
- The chapter you are reading is bold on a shaded row.
  No side bar, no extra label.
- On e-ink, sheets open at once and switches are plain
  On and Off buttons. The progress track is visible.

## 1.12.1 — 2026-12-07

E-ink starts light. Covers show rating.

- On an e-ink reader, a new install starts with a white home
  screen and the e-ink reading theme. No dark first screen.
- A theme you picked yourself is kept, as before.
- Updates install in the app on the Bigme B6. The update file
  now goes to the installer in a way the B6 can read to the end.
- If the installer cannot open, the app says so in plain words.
- Book covers show the rating and read count on a small bar at
  the bottom, when the server knows them. For example:
  ★4.6 · 62M reads.
- No rating on the server means no bar. Nothing is made up.
- Library rows show the same facts as words. The small cover
  there stays clear.

## 1.12.0 — 2026-12-07

Plain words. Safe taps.

- Errors are plain now. No codes, no host names, no server text.
  If your sign-in has ended, the app says so and offers
  Sign in again.
- The Advanced server address is empty while the usual address
  is in use. Only a different address you saved shows there.
- Sign out asks first. Your downloads, progress, and saved
  server address stay.
- Recap names come from chapters before the one you are reading.
  No spoilers from the current chapter.
- A failed Load more, a refused notification permission, and a
  dictionary or translate tap with no word or no browser all
  say what happened, in plain words.
- Deletes ask first: downloads, quotes, and bookmarks. The
  bookmark button now toggles. A second tap removes the
  bookmark instead of making a copy.
- Reader loading and error screens have a Back button.
- Update notes show as plain words. A failed update download
  says so plainly.
- Settings answers beside the button you tapped. Check,
  download, account, and font jobs each show their own state.

## 1.11.1 — 2026-12-07

Sign-in asks for ID and password only.

- The server address is no longer shown on the sign-in screen.
  The usual address is set inside the app.
- A small Advanced link on the sign-in screen shows the server
  address and the token sign-in, for the rare case they are
  needed. Settings Account has the same Advanced link.
- A different server address saved before is kept and used as
  is. People already signed in stay signed in.

## 1.11.0 — 2026-12-07

Quotes go to Bookmarks.

- Tap a paragraph in Quotes and notes, then Save to Bookmarks.
  The quote, your note, the book, and the chapter go to
  Bookmarks with the sign-in already on this device. No second
  login.
- Saved quotes gain Send to Bookmarks, so an old quote can go
  there too.
- The same quote sent twice stays one copy. The app says
  "Already in Bookmarks" instead of making a second one.
- No connection means a plain message and no save. Save the
  quote here first if you want to keep it and send it later.

## 1.10.0 — 2026-12-07

Names and words from your book.

- Look up a word or name in Quotes and notes. If the book knows
  it, you see what it is, when it first appears, and other
  spellings of it. Only names from chapters you have reached, so
  no spoilers.
- Long press a paragraph and the app picks a known name or phrase
  from it when it can. The word stays editable, and dictionary
  and translate still work as before.
- Update downloads are checked against the release record before
  install. A damaged or wrong file stops the update.

## 1.9.0 — 2026-12-07

Polish.

- Save your own text preset. "Save mine" stores size, spacing,
  margins, indent, alignment, and background. "My preset"
  applies it in one tap.
- Search with no exact match now says so, and labels the books
  below as the closest matches. Gibberish no longer pretends.

## 1.8.0 — 2026-12-07

Recap, names, and story arcs.

- Chapter list gains "Where was I? Names and story arcs".
- Where was I shows the end of the last chapter.
- Names in this book lists names seen often in chapters you
  already read. Nothing from ahead, so no spoilers.
- Story arcs map the book from arc, volume, book, or part
  titles, or in hundreds of chapters. Tap an arc to jump there.
  Your arc is marked.
- All of it runs on this device from the downloaded book.

## 1.7.0 — 2026-12-07

Read-aloud.

- Listen button in the reader bars. The device voice reads the
  chapter from near your place and moves to the next chapter on
  its own.
- Play, pause, and stop. Speed and pitch sliders. Sleep timer:
  off, 15, 30, or 60 minutes.
- Works offline with the voice already on the device. No account.

## 1.6.0 — 2026-12-07

Bookmarks, quotes, and word look-up.

- Bookmark button in the reader bars saves your place.
- Quotes and notes sheet: tap a paragraph from this chapter to
  save it as a quote, with a colour and an optional note. Saved
  quotes can be searched, shared to any app, jumped back to, or
  deleted.
- Look up a word: dictionary and translate open in your browser.
  Long press a paragraph to start with a word from it.
- Quotes live on this device for now. A book glossary joins the
  same sheet when the server offers it.

## 1.5.0 — 2026-12-07

Reader controls.

- Tap zones can be changed: left, centre, and right tap each can
  turn back, turn forward, show or hide the bars, or do nothing.
  A large next-page zone option helps on e-ink.
- Page backgrounds: Paper, Cream, Sand, Slate, Black, or the
  theme colour. Text colour pairs with the background.
- Two pages side by side for tablets, or one page, or auto.
- Reading ruler: a guide band you drag down the page.
- Auto page turn every 5 to 60 seconds. It pauses while the bars
  are open. In scroll mode it scrolls for you.
- Warm filter on a schedule: set the evening start and morning
  end. Manual warm filter still works.

## 1.4.0 — 2026-12-07

Reading statistics and planning.

- Library shows your reading: today, last 7 days, all time, a
  gentle streak, your measured pace, and pace by genre when there
  is enough data. Sessions are recorded on this device.
- Downloads can be searched and sorted when you have more than
  three.
- Book details: where you left off, chapters to catch up, and a
  finish planner. Pick 7, 14, 30, or 60 days and see chapters
  per day.
- Tap an author name for more books by that author.
- Series volumes are numbered in reading order, with progress
  and a "You are here" mark.

## 1.3.0 — 2026-12-07

Reader comfort.

- Text settings now show a live preview. Size, spacing, margins,
  indent, alignment, font, and theme update in the sample as you
  change them.
- One-tap presets: Novel, Compact, Comfort. Custom values stay
  available below the presets.
- Chapter list: type a chapter number and tap Go. Jump to current
  chapter button. Chapter count shown.
- Keep last line strip now stays visible with the reader bars on.
  It has its own reserved band, so the page never shifts.
- Bigger loading indicator when a book opens.

## 1.2.1 — 2026-12-07

Ranked fixes from the end-user UX audit.

- Continue reading: tap a book to resume at once, straight into the
  reader. Book details are the info button on the cover, or a long
  press. Back from the reader returns to Home.
- Continue row is most recently read first.
- Search entry at the top of Home. One tap opens search.
- Browse: sort has its own labelled row (Recently updated, Most
  chapters, Title A to Z), a result count line, and Clear all when
  any filter or search is on. The empty state offers Clear all too.
- Book details: space for the rating is reserved, so the buttons
  no longer shift when the rating loads.

## 1.2.0 — 2026-12-07

Sign in with an ID and password.

- The login screen now asks for an ID and password first, with the
  server address below. The address field shows a hint only. No
  server address is hardcoded.
- The password has a show and hide button. It is sent to your
  server only and is never stored on the device. The server
  returns a device token, stored encrypted like before.
- A wrong ID or password gives one plain message. A network
  failure gives a different message.
- "Use token instead" keeps the old token login as a fallback.
- Settings shows the signed-in ID and server. Sign out clears
  the token. Token logins work as before.
- Also includes every 1.1.1 audit fix below. The two lines were
  built apart and are merged in this release.

## 1.1.1 — 2026-12-07

Fixes from a full end-user UX audit on the Realme test phone.

- Updates need no setup. The GitHub repo field is gone from
  Settings; the update source is fixed in the app. The result of
  Check for updates now shows under the button.
- Tap the centre of a page to show or hide the reader bars.
  Left edge goes back, right edge goes forward.
- Progress saves on every page turn, so resume is exact even if
  the app is killed mid-chapter.
- Opening a book no longer waits on a slow server progress merge.
- Plain words: no "Status unknown", no "Signals from ...", font
  size without "px", "Under 1% read" instead of "0% read" after
  starting a long book, whole hours for very long books.

## 1.1.0 — 2026-12-07

Reader display depth, from the Moon+ feature study adopt list.

- Edge slide controls in the reader: slide on the left edge for
  brightness, on the right edge for font size. Both persist.
- Warm blue-light filter with a strength slider. Never in e-ink mode.
- Paragraph spacing, first-line indent, and alignment (left, justify,
  centre, right) in the reader Text settings. All persist.
- Custom font import: pick a TTF, OTF, WOFF, or WOFF2 file. It is
  checked, stored in app-private storage, and selectable as the
  reader font. A bad file fails with a plain message.
- Keep last line after a page turn: the last line of the page you
  left stays visible as context at the top of the next page.
- Time left in chapter and book in the reader chrome, from chapter
  word counts and your measured reading pace. It is an estimate and
  says so.
- Auto day and night theme: follow the system setting, or a schedule
  with day and night start hours. E-ink mode always wins.

## 1.0.1

- Fix release. Signed build, in-app update proved on device.

## 1.0.0

- First signed release. Library, browse, search, detail, downloads,
  Readium reader, progress sync, daily digest, GitHub Releases
  updates, e-ink basic mode.

