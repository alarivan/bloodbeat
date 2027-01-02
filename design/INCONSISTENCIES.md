# What does not fit yet

Found on 2 January 2027 in 0.8 (`d8d9de7`), from [SYSTEM.md](SYSTEM.md), the code and the emulator with invented music. "Seen" was seen on
the screen, "read" only in the code. The pictures named here are on the review page (`build/design/system/`, not in the repository).
Nothing of it is changed yet. What is repaired or decided leaves this list; what is decided goes into [PAGES.md](PAGES.md).

## Wrong now

Against a decision in PAGES.md or one of the owner's, or plainly a fault. One way is proposed for each.

1. **Remove on a failed download starts it again.** Library → Downloads, a row with both Retry and Remove. *Seen.*
   - Differs: Pressing Remove does what Retry does: nothing is asked and the download runs again. A screen reader reads both as “Retry”. Where Remove stands alone it works.
   - One way: Remove always asks and removes. The two buttons share one name inside the program; each needs its own.
   - Code: `download_button` names both by `download_verb`, which says “retry” for both (`downloads.blood`).
   - Pictures: `btn-retry`, `list-downloads`
2. **The sign of its kind is missing on most rows and covers.** Library as a list and as covers, Home's sideways rows, an artist's page, Add to list, songs on every page but Search. *Seen.*
   - Differs: The owner decided that every card and row shows it. Search, Recent, Home's cards and Downloads do. The others say it in a word or not at all.
   - One way: The sign stands first in every second line, from the one row and the one cover. Whether also on the songs of an album: question 3.
   - Code: `item_row` passes `kind: false`; `song_row`, `tile_words`, `album_words`, `picking` have no sign.
   - Pictures: `album-search`, `album-home`, `album-list`, `album-covers`, `track-search`, `track-playlist`
3. **The phone sign comes and goes.** Library's artists; Tracks; Saved songs; an artist's Yours; Home's song rows. *Seen.*
   - Differs: The same artist has it on Home and not in Library. In Tracks the phone's own songs have none while a downloaded one does, so the sign says the opposite of what it means.
   - One way: Whatever is on the phone has the sign, on every page.
   - Code: `thing_under` says no for artists; `marks_phones` says no for Library, Saved and Home.
   - Pictures: `artist-home`, `artist-list`, `track-search`, `track-tracks`, `track-artist`, `track-artist-yours`
4. **With a grey cover, “on” looks like “off”.** Library's chips, Audio only, the name of what plays; every podcast, as it has no cover. *Seen.*
   - Differs: The colour that marks the chosen one has no colour then, and is even darker than the others: chosen #383838, not chosen #404040. The name of the episode that plays is fainter than its neighbours.
   - One way: What is on is never darker or fainter than what is off. See question 4: a line under it works on grey too.
   - Code: `Inks.key` and `Inks.lit` in `tint.blood` have a fixed lightness.
   - Pictures: `chips-grey`, `chips-colour`, `btn-audio-off`, `btn-audio-on`, `cast-lit`
5. **Nothing marks the place when it is Library or Settings.** The places, on every page. *Seen.*
   - Differs: The owner decided that the place one is at has its sign filled. Home and Search do. Library and Settings have no filled sign, so none of the four is marked.
   - One way: Draw a filled form of both signs.
   - Code: `sign_as`: `.Library` and `.Settings` ignore `solid` (`icons.blood`).
   - Pictures: `tabs5`, `tabs4`
6. **The running sleep timer has no tick.** Player → Sleep timer. *Seen.*
   - Differs: With 15 minutes chosen no row is ticked. Order and Off are ticked when chosen.
   - One way: Tick the one that was chosen, and keep the time left in the heading.
   - Code: `sleep_sheet` compares the time left with the whole time.
   - Pictures: `sheet-sleepon`, `sheet-sort`
7. **“Off, the music stops at the end” while it is on.** Settings → Similar songs after the queue. *Seen.*
   - Differs: The line under it never changes, so the switch says on and the words say off.
   - One way: On: “Similar songs go on after the last one”. Off: “The music stops at the end”.
   - Code: `setting_row`, `.Similar`.
   - Pictures: `switch-on`
8. **Edge controls stand on four lines instead of one.** Settings' switches; Retry, Remove, Try again, Done, Make, Library's order button; the field's cross; folding arrows. *Seen and measured.*
   - Differs: The owner decided 20 dp. Dots, bins, crosses, handles and the sheets' close are at 20. Switches and buttons are at 12, the field's cross at 28. Folding arrows are at 16 on purpose: their middle is on the dots' line.
   - One way: 20 to what is seen of every control at the thumb's side. The arrow stays centred on the same line.
   - Code: `SIDES` and `CARD_SIDE` in `setting_row`, `download_item`, `download_status`, `order_row`, `order_key`, `naming`; 44 dp box in `field_ground`.
   - Pictures: `settings-from`, `track-playlist`, `btn-retry`, `field-typed`
9. **The space over a heading is 12, 22 or 31.** Home, Settings, Tracks, album and playlist pages. *Seen and measured.*
   - Differs: Right under the page's name it is 12, between the first two headings 22, between the next 31. “Songs” stands 15 under an album's facts and 24 under a playlist's.
   - One way: 12 seen over and under every heading. What is pressed may reach out of it.
   - Code: `App.tall`, `.Sect`: 24 or 44 by what stands before it.
   - Pictures: `sect-home`, `sect-list`, `sect-album`
10. **Three places do not keep the one padding.** What plays; the player over Lyrics; songs that are still coming. *Seen and measured.*
   - Differs: Cover to name is 6 in what plays and 12 in every row. “From …” stands 3 over Lyrics, but 12 with track details on. Shapes of songs on their way begin 6 before the names that replace them, so the page jumps.
   - One way: 12 in all three.
   - Code: `card` and `wait_row` use `PAD`; `NAMES` leaves no room under `names_row`.
   - Pictures: `track-plays`, `track-playlist`, `names-tight`, `names`, `waiting`
11. **The menu behind More and the places are two colours.** More, on every page. *Seen and measured.*
   - Differs: The owner decided one piece. The menu is darker than the places under it (#20112C and #2D183F in the picture).
   - One way: Both in the menu's colour while it is open.
   - Code: `grounds` takes `ink.ground`, `menu` takes `ink.menu`.
   - Pictures: `menu-open`
12. **An artist is a square when his photo is folded.** Artist page, folded. *Seen.*
   - Differs: A circle is an artist everywhere but here (and in Search, by decision).
   - One way: Round.
   - Code: `page_head` cuts with `look.square`.
   - Pictures: `head-artist-folded`, `artist-list`
13. **One of two artists has no word under him.** Library as covers. *Seen.*
   - Differs: The phone's artists have “Artist” under the name, a source's have nothing.
   - One way: The same line for both.
   - Code: `tile`: `.FarArtist` passes no words.
   - Pictures: `artist-covers`, `artist-covers-far`
14. **A playlist or album without a picture shows a note.** Library, Home, Downloads, a page's head. *Seen for a playlist, read for an album.*
   - Differs: A note is a song. A playlist with no songs shows its own sign, one whose cover did not come shows a note.
   - One way: Every empty picture shows the sign of its kind.
   - Code: `shot` knows only `.Person` and `.Song`.
   - Pictures: `list-nocover`, `list-empty`
15. **A playlist has two different pictures.** Downloads, against Library, Home and its page. *Seen.*
   - Differs: Downloads shows the cover of its first song.
   - One way: Its own picture everywhere.
   - Code: `App.download_cover`.
   - Pictures: `list-downloads`, `list-rail`
16. **The same album can be saved on one page and not on another.** Album page. *Seen on two albums.*
   - Differs: Opened from a source, as in Search, it has Save. Opened from Library, where it stands because of one saved song, it has none.
   - One way: Save wherever the album is not on the phone.
   - Code: `App.target_at` knows only `Place.Far`.
   - Pictures: `album-download-failed`, `album-far`
17. **The order button does nothing on three lists.** Library → Podcasts, Tracks, Downloads. *Seen that it is there, read that it does nothing.*
   - Differs: It opens Order with ticks, but none of the orders nor list or covers changes these lists. Only New playlist works there.
   - One way: Show it only where it does something, or let Tracks follow it.
   - Code: `App.songs_rows`, `cast_rows` and `download_rows` do not read `kept.order`.
   - Pictures: `chips-colour`, `sheet-sort`
18. **An artist's name is a small target.** What plays, and every song row. *Seen and measured.*
   - Differs: The owner decided 32 dp for artists' names in lists. It is 23 in rows and 26 in what plays. In what plays it lies over the middle, so a press there may open the artist and not the player.
   - One way: 32, and what plays opens the player but for the name itself.
   - Code: `song_row`, `card_row`: the row less the name; `card`: 26 written in place.
   - Pictures: `track-plays`, `track-playlist`
19. **Two words for one thing.** Downloads and its menus. *Seen; Delete download read in code.*
   - Differs: Retry in the list, Try again on the page and in the menu. Remove in the list, Delete download in the menu, Remove download in the question.
   - One way: Try again, and Remove download. In the narrow row: Retry becomes Again only if Try again does not fit.
   - Code: `download_item`, `said`, `ask_sheet`.
   - Pictures: `btn-retry`, `btn-tryagain`, `sheet-ask`
20. **One sign, several meanings.** Settings, menus, player. *Seen.*
   - Differs: The owner decided one sign, one meaning, one word. Up is the places come back and Export. Down is fold, close, Restore and Import. The double arrow is a playlist's order and Library's. Play is YouTube Music. Headphones are Audio only and Show track details. Two arrows going round are Repeat and Try again.
   - One way: New signs for export, import, try again, YouTube Music and track details. Plus stays for everything that adds, the cross for everything that closes.
   - Code: `setting_row`, `said`, `App.remedy`.
   - Pictures: `settings-backup`, `menu-playlist`, `settings-from`, `btn-audio-off`
21. **Sheets do not line up in themselves.** All sheets. *Seen.*
   - Differs: The heading's words begin at 64, a row's at 42, with a cover at 60, in the question at 48. The question's signs are 24, the others' 18. In Sleep timer they are faint, elsewhere white.
   - One way: One column for signs and covers, 40 wide, words at 64. Signs 18 and white.
   - Code: `sheet_row` puts the words behind whatever the sign's width is.
   - Pictures: `sheet-song`, `sheet-add`, `sheet-ask`, `sheet-sleep`
22. **In the left hand “Recent” goes to the right.** Search, left hand. *Seen.*
   - Differs: The owner decided that words stay left-aligned. All other headings do.
   - One way: Left.
   - Code: `word_row` uses `a.near()`.
   - Pictures: `left-recent`
23. **Android's own windows look foreign.** Settings: Restore backup; messages after export, import, restore, a wrong folder. *Seen; the other messages read in code.*
   - Differs: The owner decided one sheet for every question and one card for every message. These are Android's grey window and its bubble, in its letters, and take no notice of the hand.
   - One way: The app's sheet and card. Only the file and folder pickers stay Android's.
   - Code: `BackupFiles`, `Kept`, `Http`, `MainActivity`.
   - Pictures: `alert`, `toast`
24. **Seven shades of “a little lighter”.** Grounds of cards, chips, buttons, fields, switches. *Read; visible side by side.*
   - Differs: 4.5, 8, 9, 10, 12, 14 and 17% of white for the same thing.
   - One way: One shade with one name, and a second for what is fainter (Earlier).
   - Code: Written out in ten places; see SYSTEM.md, 2.
   - Pictures: `btn-light`, `field-search`, `parts`, `settings-backup`
25. **Left over in the code.** Nowhere to be seen. *Read.*
   - Differs: A sign (`Film`), a heading's hint (`Peek.Mic`), a cover (`New` in `tile`) and the words “New list” lead to nothing.
   - One way: Take them out.
   - Code: `icons.blood`, `sections.blood`, `screen.blood`, `foot.blood`.

## To decide

Real choices: both ways fit what was decided so far. **Recommended** is marked.

1. **How large is a row?** The same kind of row has four sizes: 48 high with a cover of 36 (songs, Search), 60 with 48 (Library), 72 with 36 (Downloads), 64 with 40 (what plays). The names are thin in some and bold in others.
   - **One size** (recommended): 48 high, cover 36, everywhere. Library shows a quarter more rows; Downloads says its state in the second line.
   - Two sizes: 48 for songs and Search, 60 for what opens; drawn by one piece.
   - One larger size: 60 high, cover 48, everywhere; fewer songs on a screen.
   - Why: Dense and the least variety. Then one change reaches every row.
   - Pictures: `track-search`, `album-list`, `album-downloads`, `track-plays`
2. **What does the second line say?** Once each row has its kind's sign, the word repeats it.
   - **Sign and the rest** (recommended): “◎ Vesna Quarry”, “▤ 9 songs”. The word only where there is nothing else, as for an artist.
   - Sign, word and the rest: “◎ Album · Vesna Quarry”. Clearer, and cut off sooner.
   - Why: It is what Search and Home already do.
   - Pictures: `album-search`, `album-list`, `list-downloads`
3. **The song's sign, also inside an album?** The owner's rule says every row. In an album, a playlist or Up next all rows are songs, so the same note stands on each.
   - **Everywhere** (recommended): The owner's rule without exception; each artist's name has 16 dp less.
   - Only where kinds are mixed: Search, Recent, Library, Home, Downloads; lists of songs stay calm.
   - Why: It is the rule he gave. The second is calmer, if he wants the exception.
   - Pictures: `track-search`, `track-playlist`, `track-album`
4. **How does “on” look?** Six ways today: a line under it, a coloured ground, a light ground, a switch, a tick, a filled sign.
   - **A line** (recommended): White word, a coloured line under it: buttons, chips, an artist's parts. Switches in Settings, ticks in sheets, filled signs for places stay.
   - A coloured ground: For buttons, chips and parts. Needs a lighter colour for grey covers.
   - As now: Only the grey covers are repaired.
   - Why: White with colour only around it, as the owner decided, and it is seen on grey covers too.
   - Pictures: `keys-on`, `chips-colour`, `parts`, `switch-on`, `sheet-sort`, `tabs5`
5. **One button** Buttons with a ground come in five widths and two heights, drawn in five places.
   - **One button** (recommended): 28 high, as wide as its words; beside a field as high as the field.
   - Today's sizes, one piece: They look as now, but one change reaches all.
   - Why: The least variety.
   - Pictures: `btn-filled`, `btn-done`, `btn-retry`, `btn-audio-off`, `btn-make`
6. **Artists in Search: round or square?** Round everywhere but in Search and Recent, where he chose square covers for all.
   - **Round everywhere** (recommended): An artist looks the same on every page.
   - Square in Search: Stays as the owner decided.
   - Why: The same thing looks the same, and the shape says the kind before the sign is read.
   - Pictures: `artist-search`, `artist-list`, `artist-home`
7. **How many sizes of covers?** Four: four across in Library, three across (Singles, Similar), two across (an artist's albums), and 96 in sideways rows.
   - **Two** (recommended): Four across in Library, three across everywhere else, sideways rows too.
   - One: Three across everywhere; Library shows fewer.
   - As now: An artist's albums stay large.
   - Why: Denser, and two sizes are enough.
   - Pictures: `library-covers`, `artist-singles`, `artist-albums`, `home-albums-rail`
8. **A name over Library's lists?** Tracks, Podcasts and Downloads have their name on top. All, Playlists, Albums and Artists have none.
   - **None** (recommended): The chosen chip says it, at the thumb.
   - On all: Each list begins with its name, as other pages do.
   - Why: The chip already says it, and one more row fits.
   - Pictures: `library-albums`, `library-tracks`
9. **What does holding do?** On Home's cards it opens a sheet. On Home's covers, in Search and in Library it plays at once. In a playlist and Up next it carries the song. In Settings it opens Remove.
   - **Always a sheet** (recommended): Play, Shuffle, Play next, Add to list and more, for albums, artists and playlists everywhere. Playing takes one more press. Songs are still carried.
   - Always play: Home's cards too; Remove from Home needs another place.
   - Why: One gesture, one meaning, and it gives albums and playlists the options songs have.
   - Pictures: `sheet-card`
10. **Do the places stand still?** With More there are five, without it four, so Home, Search, Library and Settings move from page to page.
   - **Five, always** (recommended): More is faint where a page has nothing more; the thumb finds each place where it was.
   - As now: More is there only where it does something.
   - Why: The thumb learns one position.
   - Pictures: `tabs5`, `tabs4`
11. **A head for the saved songs and for a download?** Albums and playlists have a picture, facts and More. Saved songs and the page of a download have only a name, and their songs cannot be added to a list or played next together.
   - **The same head** (recommended): Picture, count, length and More, as a playlist.
   - Only a name: As now.
   - Why: They are lists of songs like the others.
   - Pictures: `head-saved`, `head-download`, `head-folded`
12. **One heading?** Headings that fold have an arrow and a count. “Albums of yours”, Downloads' three groups and “Recent” do not fold; “Recent” is also small and faint.
   - **One heading** (recommended): The same letters and space everywhere; the arrow only where it folds. Recent does not fold, as the owner decided.
   - One that always folds: Downloads' groups and Albums of yours get an arrow.
   - Why: One piece, and nothing folds that he did not ask for.
   - Pictures: `sect-home`, `sect-artist`, `sect-downloads`, `sect-recent`
13. **Left hand: does the sign change sides?** In Settings the sign goes to the right of the words, in sheets and buttons it stays before them.
   - **It stays before its word** (recommended): Only what is pressed at the edge changes sides.
   - It goes along: Sheets and buttons are mirrored too.
   - Why: Words are read from the left in either hand.
   - Pictures: `left-settings`, `left-sheet`
14. **How do “All” and “Show 7 more” look?** They are words with a line in the cover's colour under them: the same as Shuffle when it is on.
   - **The one button** (recommended): On a light ground, like Try again.
   - A word without a line: Calmer, less clearly a button.
   - Why: A line then always means on.
   - Pictures: `btn-link`, `btn-link-all`, `btn-actions-on`

## Different on purpose

- An album's numbers stand 4 from the edge (the owner, 27 December).
- The page's actions stand 4 apart: the one dense exception.
- Folding arrows stand with their middle on the dots' line, so their edge is at 16.
- Covers in Search do not follow the kind, until question 6.
- Nothing shows under a finger in lists.
- Previous, next, progress and sideways rows keep their direction in the left hand.
- What plays is higher than a row, as its buttons are larger.

## In which order

1. The faults that wait for no answer: 1, 5 to 17, 19, 20, 22, 23, 25.
2. The answers to "To decide", written into PAGES.md.
3. One piece for one thing, the largest reach first: the row (questions 1 to 3, faults 2, 3, 18), what is on (question 4, fault 4), the button (5, 14), covers (6, 7), headings and heads (8, 11, 12), sheets and holding (9, 13, fault 21), the places (10).
4. Names for the values still written out (fault 24), then SYSTEM.md's section 8 is empty and a change reaches everything.
