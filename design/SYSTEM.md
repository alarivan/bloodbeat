# Everything Bloodbeat is drawn from

What there is, where it stands, and what moves when one thing is changed. Read from the code of 0.8 (`core/`, commit
`d8d9de7`) and looked at on the emulator. [PAGES.md](PAGES.md) says what each page is to do and wins over this file;
[INCONSISTENCIES.md](INCONSISTENCIES.md) says what does not fit yet.

**To change something:** find it below, read "Changes", then "Not reached": those places draw the same thing by hand and would
stay as they are.

1. [How this is kept, and why so](#1-how-this-is-kept-and-why-so)
2. [Values](#2-values): sizes, letters, colours, time
3. [Signs](#3-signs)
4. [Pieces](#4-pieces): rows, cards, buttons, sheets and the rest
5. [Each kind of thing, place by place](#5-each-kind-of-thing-place-by-place)
6. [States](#6-states)
7. [Pages, menus and sheets](#7-pages-menus-and-sheets)
8. [What passes the shared pieces by](#8-what-passes-the-shared-pieces-by)
9. [Every feature, whatever the design](#9-every-feature-whatever-the-design)
10. [Another design](#10-another-design)
11. [Is this list whole?](#11-is-this-list-whole)

## 1 How this is kept, and why so

**Three layers and one list.** Values (one table), pieces (one drawing function for each thing), pages (only put pieces in
order). Beside them the list of features, which no design may lose. All of it in Blood and in these files; no framework, no
format, no tool.

- **Start with what is there.** An interface inventory, every distinct treatment of a thing side by side, is the usual first
  step; it shows what differs without meaning to, and that nothing is forgotten in a redesign
  ([Brad Frost, Interface Inventory](https://bradfrost.com/blog/post/interface-inventory/),
  [how to conduct one](https://bradfrost.com/blog/post/conducting-an-interface-inventory/)). That is this file and its page of
  pictures.
- **Values with names.** A named value is used instead of a number, so a change reaches all its places
  ([Material 3, Design tokens](https://m3.material.io/foundations/design-tokens/overview)). Material has three classes of them,
  for many products and themes; a small product mostly needs only the first two
  ([Design tokens explained](https://matbrown.io/blog/design-systems/design-tokens-explained)). `core/measures.blood` and
  `core/tint.blood` are those two already.
- **Styles, components, patterns** is the division of the [GOV.UK Design System](https://design-system.service.gov.uk/): reusable
  parts, and how they are used together for a task ([patterns](https://design-system.service.gov.uk/patterns/)). Here: values,
  pieces, pages. [Atomic design](https://atomicdesign.bradfrost.com/chapter-2/) has five levels for the same; two more than one
  app needs.
- **Not taken: the tokens file format** ([DTCG 2025.10](https://www.w3.org/community/reports/design-tokens/CG-FINAL-format-20251028/)).
  It is for exchanging values between tools. Here one language reads them.
- **For another design: what a thing says and does is kept apart from how it looks**, as
  [CSS Zen Garden](https://csszengarden.com/) shows with one page in many designs, and as the
  [headless component](https://martinfowler.com/articles/headless-component.html) does in code. Bloodbeat is half way there: see 10.

**The rule that makes it work:** a page never draws by hand. What it needs and no piece has becomes a field of a piece, or a new
piece with a line in this file.

## 2 Values

All in dp, in `core/measures.blood` unless another file is named. "=" means it follows another value by itself.

### Room
| Value | Is | Changes |
|---|---|---|
| `GAP` | 12 | The one padding: `SIDES`, `SECT`, `RAIL`, `FIELD`, `CARD_BODY`, `CARD_SIDE`, `ACTS`, `PIECES`, `PIECES_TOP`, `SHEET_END`, `TYPED`; between covers; cover to words in the row, the song row, the sheets, Downloads, Home's cards; over a page's end |
| `SIDES`, `CARD_SIDE` | = `GAP` | Every page's and the foot's side edge, also of switches, Retry, Remove, Done and the order button |
| `THUMB_INSET` | 20 | Edge to the ink of dots, crosses, bins, handles, Back, Play, the sheets' close, the arrow of what plays; `PLAYER_EDGE` |
| `PAD` | 6 | Half a gap: cover to words in what plays, sign to word in buttons, in an album's song rows |
| `DENSE` | 4 | Between the page's actions |
| `CHIP_PAD`, `CHIP_GAP`, `CHIP_CROSS` | 8, = 6, = 15 | Inside, between and for the cross of Library's chips |
| `TITLE_TOP`, `TITLE_LOW` | 8, 1 | Over and under a page's name; `TITLE` |
| `IN` | 10 | Each step further into a podcast directory |
| `CORNER` | 5 | Covers, buttons, chips, fields, Home's cards, switches, the card of Undo, the download status |
| `KEEP` (`app.blood`) | 20 | Free under what plays while the places are away |

### Heights and widths
| Value | Is | Changes |
|---|---|---|
| `ROW` | 48 | Songs, Search, Recent, episodes, the texts and buttons of an empty page; = `LROW` |
| `LROW` | = 60 | Library as a list |
| `DOWNLOAD_ROW` (`downloads.blood`) | 72 | A row of Downloads |
| `ITEM` | 44 | Rows of every sheet and of Settings |
| `SECT`, `SECT_IN`, `WORD` | = 24, 44, 28 | A part's heading right under a name, and Albums of yours; of a directory in another; the word Recent. A heading further down is `KEY` high |
| `KEY` | 44 | The height pressed of buttons, links, part headings, fields; = `TYPED`, `FILTER_ROW` |
| `BOX` | 28 | The height seen of buttons with a ground; = `FILTER_CHIP`, `PIECES` |
| `FILTER_CHIP`, `FILTER_ROW`, `CHIP_WORDS` | = 32, = 44, six widths | Library's chips, and on which line each lands |
| `END_KEY`, `CROSS_REACH`, `GRIP` | 48, = 48, 48 | What is pressed at a row's end |
| `CARD_H`, `CARD_REACH` | 44, 2 | Home's cards, and how far what is pressed reaches over them |
| `FIELD_BOX`, `FIELD`, `DONE` | 44, = 68, 72 | The search's field; the button beside a typed name |
| `CARD_BODY`, `CARD` | = 64, = 67 | What plays |
| `NAV`, `ACTS`, `PIECES`, `PIECES_UP`, `PIECES_TOP`, `FOOT_TOP` | 60, = 63, = 40, 12, = 12, 0 | The places; the page's actions; an artist's parts and how far they are pressed upward |
| `MENU`, `MENU_WORD`, `MENU_COLUMNS` (`fold.blood`) | 48, 20, 5 | The menu behind More |
| `SHEET_HEAD`, `SHEET_TOP`, `SHEET_END`, `TYPED` | 60, = 64, = 12, = 68 | Every sheet; the part a name is typed in |
| `CARD_SAYS`, `UNDO_KEY`, `CROSS`, `MARK` | 48, 60, 44, 18 | The card of Undo |
| `SW_W`, `SW_H` | 40, 22 | Switches in Settings and of Lyrics |
| `NAMES`, `FOLD_ROW`, `LYRICS_ROW`, `TOOLS`, `SEEK` | 62, 44, 48, 44, 44 | The player: names, Up next, Lyrics, the tools of both, the song's line |
| `KEYS`, `LOW_KEYS`, `LAST_ROW`, `PLAYER_BTN`, `PLAY_W`, `PLAY_H`, `SOUND_KEY`, `PLAYER_EDGE` | 58, 48, 48, 48, 64, 48, 140, = 8 | The player's buttons; Audio only |
| `LOW`, `ONE_ROW` (`app.blood`) | 512, 488 | From which screen height the player is low, and from which width its buttons stand in one row |
| `SOURCE` (`foot.blood`) | 110 | The most the source's name takes in what plays |
| `BARS_WIDE`, `BARS_HIGH` (`sound_bars.blood`) | 16, 14 | The three bars; the width also an album's number column |

**How many are shown:** `GRID` 8 cards on Home, and 8 Earlier · `FIRST` 5 songs of a catalog, then `MORE` 16 at a time · `YOURS` 8 of
one's own songs on an artist's page · `RECENT` 8, at most `RECENT_MOST` 12.

### Pictures
| Value | Is | Changes |
|---|---|---|
| `COVER` | 36 | Covers of songs, Search, Recent, episodes, Downloads, playlists and artists in sheets |
| `LCOVER` | 48 | Covers in Library's list |
| `CARD_COVER` | 40 | Cover of what plays and in a sheet's head |
| `SMALL_ART` | 44 | The folded picture of a page, the player's small cover |
| `WIDE`, `NAME`, `WHOSE`, `WHOSE_UP`, `RAIL` | 96, 21, 16, 8, = 51 | A sideways row: its covers, the lines under them, how far an artist's name there is pressed upward |
| `ACROSS_LIBRARY` | 4 | Covers across in Library; 2 and 3 on an artist's page are in `App.artist_rows` |
| `HEAD_ART`, `ARTIST_PHOTO` | 160, 190 | The picture of an album or a playlist; an artist's photo |
| `COVER_MOST`, `COVER_MIN` | 300, 48 | The player's cover |
| `PEEK` | 16 | The small covers at a folded part's end |
| `PLACE_SHARE` | 0.44 | How much of an empty picture its sign takes |

### Signs' sizes
`ICON_INLINE` 12 before small words · `ICON_ROW` 18 rows' ends, sheets, Settings · `ICON_BTN` 18 in buttons · `ICON_FIELD` 20 ·
`NAV_ICON` 22 places and menu · `CARD_ICON` 24 what plays, sheets' heads · `PLAYER_ICON` 24 · `STROKE` 2.1 of 24, all strokes.

### Letters
One face, Schibsted Grotesk, in four weights (`FACE_REGULAR`, `FACE_MEDIUM`, `FACE_SEMIBOLD`, `FACE_BOLD`). Line heights:
`L_TITLE`, `L_ARTIST`, `L_HEAD`, `L_NAME`, `L_SUB`, `L_LINE`.

| Style | Is | Stands in |
|---|---|---|
| `T_ARTIST` | 30 bold | An artist's name on the photo |
| `T_TITLE` | 24 bold | A page's name |
| `T_LINE` | 23 bold | The lyrics |
| `T_HEAD` | 22 bold | An album's, a playlist's name on its page |
| `T_SONG` | 20 bold | The song in the player, the episode over a video |
| `T_PART` | 16 bold | A part's heading, the folded name of a page |
| `T_SHEET` | 16 bold | A sheet's heading |
| `T_FIELD` | 16 regular | What is typed |
| `T_NAME` | 14 | Every row's name: regular in songs, Search, sheets, Settings; medium in Library and Downloads; semibold in what plays, Lyrics, Up next, the card of Undo; bold in a deeper part's heading |
| `T_BY` | 14 regular | The artist in the player |
| `T_SUB` | 12 regular | Every second line; semibold on Retry and Remove |
| `T_SMALL` | 12 | Facts, counts, times; medium or semibold on buttons and chips |
| `T_CARD` | 12 | Names under covers (medium) and on Home's cards (semibold) |
| `T_WORD` | 12 medium | Places and menu |

`T_SUB`, `T_SMALL`, `T_CARD` and `T_WORD` are one size under four names: change all four to change "small letters".

### Colours
All come from one hue, a cover's (`core/tint.blood`). Two sets at a time: `Hue.page` for the page (its own picture's), `Hue.foot`
for the foot, the player, the sheets and the card (what plays). `Look.of` hands a set to the drawing.

| Ink | Changes |
|---|---|
| `WHITE` | Every sign and word that is pressed or a name |
| `soft` | Second lines, kinds' signs, hints, a sheet's head sign, empty pictures' signs |
| `faint` | What cannot be done now: Play and Shuffle on an empty page, Next at the end, a song that is gone |
| `lit` | What plays (name, bars), progress, the line under what is on, the line sung, the line under a link |
| `key` | Filled buttons, the chosen chip, Retry, Audio only when on, Saved songs' picture |
| `switched` | A switch that is on |
| `ground`, `top` | The page's fall from top to ground; the foot |
| `card` | What plays; the card of Undo is mixed from it |
| `menu`, `sheet`, `fold` | The menu; sheets; the player's Lyrics and Up next |
| `up` | Empty pictures, what is still coming, a carried song, Cancel and Remove in Downloads |
| `deep` | Behind the places, with `MENU_HIDES` 0.82 |
| `sung` | Lyrics not being sung |
| `ALARM` | The one red: the bang |
| `RAIL_SHARE` 0.15 | The empty part of a progress line |

"A little lighter than the ground" has no name. It is written out with seven strengths of white: 4.5% Earlier's cards · 8% backup
rows · 9% Home's cards, download status, card of Undo · 10% chips, order button, fields · 12% light buttons, Done, Audio only ·
14% an artist's part · 17% a switch that is off.

### Time
| Value | Is | Changes |
|---|---|---|
| `UP_NS`, `DOWN_NS` (`fold.blood`) | 320, 220 ms | Sheets, menu, parts, places, the card of Undo |
| `SWING_NS`, `ROWS_NS` (`motion.blood`) | 320, 240 ms | The player coming and going; rows that make room |
| `UNFOLD_NS` (`player.blood`) | 300 ms | Lyrics and Up next opening |
| `PRESS_NS` (`press.blood`) | 520 ms | The page's actions answering; `FRAME_NS`, `FRAME_MS` say how often a frame is drawn |
| `DYE_NS` (`tint.blood`) | 500 ms | One colour into another |
| `GLIDE_NS`, `FREE_NS` (`words.blood`) | 320 ms, 4 s | Lyrics moving on, and waiting after a finger |
| `BARS_SETTLE_NS` (`sound_bars.blood`) | 200 ms | The bars coming to rest |
| `HOLD_NS`, `UNDO_NS`, `SAID_NS` (`app.blood`) | 420 ms, 10 s, 6 s | A hold; Undo; a message without Undo |
| `SETTLE_NS` (`recent.blood`) | 400 ms | Search taking no press after its rows moved |
| `SLIDE`, `QUICK`, `ACROSS`, `DOWN` (`fold.blood`), `OFF` (`card.blood`), `SLOP` (`app.blood`) | 24, 400/s, 60, 70, 40, 8 | How far a finger slides before it counts |

## 3 Signs

`sign_as` in `core/icons.blood` draws them all, mostly through `sign_in`; change a sign there and it changes everywhere below. Words
and signs of actions are paired in `said` (`foot.blood`), kinds in `said_sort` (`row.blood`).

| Sign | Means | Stands in |
|---|---|---|
| `Song`, `Disc`, `Person`, `Lists`, `Podcast` | Song, album, artist, playlist, podcast | Kinds in Search, Recent, Home's cards, Downloads; pictures that are missing; sheets "Go to"; `Podcast` also on Settings' folder, what plays and the player; `Song` also a break in the lyrics |
| `Phone` | On this phone, and downloaded | Before second lines; the player's "From"; View download |
| `Download`, `Wifi`, `Failed` | Downloading or to download, waiting, did not come | Songs, Downloads, the status; `Wifi` also in Settings. The card of Undo draws its own "!" |
| `Play`, `Pause`, `Next`, `Previous` | Playing | What plays, the player, sheets; `Play` also for YouTube Music in Settings. The page's Play is drawn apart (`play_key`) |
| `Shuffle`, `Repeat`, `RepeatOne`, `Eight` | Shuffle, repeat, repeat one, similar songs go on | Player, actions, sheets, Settings; `Repeat` also on Try again. The page's Shuffle is drawn apart (`shuffle_sign`) |
| `After`, `AddTo`, `Clear` | Play next, add to list, clear the queue | Menu, sheets, player |
| `Plus`, `Saved` | Save, saved | Player, sheets; `Plus` also New playlist and Add an addon; `Saved` also Keep. The page's Save is drawn apart (`save_sign`) |
| `Tick` | Chosen, done | Sheets, Done, Saved songs' picture |
| `Minus`, `Bin`, `Wipe` | Take out of a list; delete; close, clear, dismiss | Sheets; episodes and Delete; sheets, field, card, Recent, chip, Cancel |
| `Rename`, `Key`, `Plug` | Type a name; a key; an addon | Sheets, Settings |
| `Dots`, `Grip`, `Menu` | Options; carry; More | Rows, player; rows; places |
| `Back`, `Up`, `Down` | Back; up; down | Actions; what plays, Export; what plays, the player's way out, Restore, Import. Folding arrows are `arrow_in` |
| `FoldUp`, `OpenUp`, `Order` | Fold all, open all; order | Menu; also Library's order button |
| `Home`, `Search`, `Library`, `Settings` | The places | Places; `Search` also in the field and on buttons. `Home` and `Search` have a filled form, `Library` and `Settings` have none |
| `Queue`, `Words`, `Earlier`, `Later` | Up next, lyrics, words sooner or later | Player; `Words` also in Settings |
| `Speaker`, `Clock`, `Headphones` | Speakers, sleep timer, sound only | Player; `Headphones` also for Show track details |
| `Folder`, `Hand` | Folder, left hand | Podcasts, Settings, buttons; Settings |
| `Film` | Nothing: it is not used | |

Where a sign stands at the edge, `ink_in`, `edge_nudge` and `end_mark_nudge` move it so its ink and not its box keeps the distance:
a sign drawn anew needs its number in `ink_in`.

Android has its own: the app's icon (`icon_mark.xml`) and the mark of the download notification (`download_mark.xml`), a copy of
`Download`.

## 4 Pieces

"Changes" is where a change of the piece arrives. "Not reached" is where the same thing is drawn by other code.

### Rows
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The row**: cover, name, second line, something at the end | `card_row` (`row.blood`), filled through `Card` | Search (`found_song`, `found_thing`), Recent (`recent_row`), Library's list (`item_row`), episodes (`episode_row`) | Songs everywhere but Search and Recent; Downloads; what plays; sheets |
| **The song row**: cover or number, name, artist, length, dots, handle | `song_row`, with `who_line`, `dots`, `ending` (`screen.blood`) | Home's catalogs, Tracks, Saved songs, album, artist, playlist, a download's page, Up next; also a song that is gone | Songs in Search and Recent |
| **The download row**: cover, name, up to three lines, one or two buttons, progress | `download_item` (`downloads.blood`) | Library's Downloads | The status on an album's or a playlist's page |
| **The settings row**: sign, name, second line, switch | `setting_row`, `setting_switch` (`screen.blood`) | Settings. The switch also in the player's Lyrics | The note under the backup rows (`.BackupNote` in `row_of`) |
| **The sheet row**: sign or cover, one or two lines | `sheet_row` (`sheet.blood`) | Every sheet: `sheet_act`, `card_sheet`, `ask_sheet`, `picking`, `sort_row`, `speaker_sheet`, `sleep_sheet` | |
| **A line of text**, cut with dots and read whole | `line`, `fitted` (`screen.blood`), `ink` | Nearly every name | `text_box` with `ink` alone: numbers, buttons, messages. Two-line names use `broken` (`words_screen.blood`) |
| **A small line** after a phone | `artist_line` | Under covers, song rows | `card_row`, `cards_row`, `card` lay the same line by hand |

### Covers and cards
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The cover with its words** | `tile`, `tile_words`, `album_words` (`screen.blood`); laid by `tile_row` and `rail_row` | Library as covers, an artist's Albums, Singles, Similar and albums of yours, Home's catalogs, More by | Home's grid |
| **Home's card** | `cards_row` (`library_screen.blood`) | Home's eight and Earlier | |
| **What plays** | `card`, `reached` (`foot.blood`) | The foot of every page | The player |
| **A picture**, or a sign where there is none | `shot`, `blank`; cut by `framed`; four in one `covers` | All of them | |
| **A round picture** | `round_cover` | Covers, sheets | `thing_art` cuts its own circle, a heading's faces a third |
| **A row's picture with bars** | `row_cover`; `thing_art` with `bars` | `row_cover`: songs, Search, Recent, episodes. `thing_art`: Library, Home's cards, a card's sheet | They are two drawings of one thing |
| **The bars** of what plays | `sound_bars` (`sound_bars.blood`) | Everywhere | |

### Buttons and choices
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **A sign to press** | `sign_button`, `nudged` (`foot.blood`) | Row ends, field, sheets' close, card, what plays, player, video | Places, menu, tools |
| **A button with a ground** | `button_row` (`screen.blood`): filled or light | Empty and failed pages: folder, Search, New playlist, Try again | Four more by hand: Done (`order_row`), Audio only (`audio_only`), Retry, Cancel, Remove and Try again (`download_button`), Make, Save and Add (`naming`) |
| **A word to press** with a line | `linked`, `more_row` (`sections.blood`) | Show more, All | |
| **The page's actions** | `acts_row` draws, `foot_keys` is pressed; `plain_key`, `save_key`, `shuffle_key`, `play_key`, `word_in` (`press.blood`) | Every page gone into | |
| **A player's button that can be on** | `switched` (`player.blood`) | Shuffle and Repeat in the player | The line of "on" is drawn by hand in `shuffle_key`, `shuffled_mark`, `tools_row`, `sleep_button` too |
| **Library's chips** | `filter_rows`, `filter_keys`, `order_key` (`library_screen.blood`) | Library and Downloads | |
| **An artist's parts** | `pieces_row` (`sections.blood`), pressed by `foot_keys` | Artist | Chips do the same job and look otherwise |
| **The places** | `nav`, `under_sign` (`foot.blood`) | All pages | |
| **The menu behind More** | `menu`, `menu_word`, `under_sign` | All pages that have more | |
| **Speakers, Sleep timer** | In `player_foot`; `sleep_button`, `more_button` | Player | `tools_row` draws the same sign and word for Lyrics and Up next |
| **A dim while pressed** | `press_mark` (`screen.blood`) | Places, menu, sheets, player, Home's cards, download buttons | Rows of a list: the toolkit gives the press to the list. The page's actions move instead (`App.posed`). Backup rows have a copy of it |

### Headings and heads
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The page's name** | `title_row` (`screen.blood`) | Home, Search, Settings, Saved songs, a folder, a download, Library's Podcasts, Tracks and Downloads | Library's other lists have none |
| **The page's head**: picture, name, artist, facts, arrow | `page_head` | Album, artist, playlist, also folded | Saved songs and a download's page have only a name |
| **A part that folds** | `sect_row` (`sections.blood`), `arrow_in` | Home, Settings, Tracks, album, playlist, podcast directories | Lyrics and Up next (`fold_row`) |
| **A word over rows that do not fold** | `word_row` (`search.blood`); `.DownloadSection` in `row_of`; `menu_word` | Recent and Albums of yours; Downloads' three; Actions | Three drawings, two sizes |
| **About** | `about_row` | Album | |

### Sheets, fields and messages
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The sheet** | `sheet`, `sheet_head` (`sheet.blood`) | All sheets in 7 | Android's own question before a restore |
| **The field** | `editor`, `field_hint` (`foot.blood`) hold the text; grounds are `field_ground` with `query_field`, and `naming` with `name_field` | Search; names, key, address | The two grounds are two drawings with the same values |
| **The card of Undo** | `undo_card` (`card.blood`) | Everything done, said or failed | Android's toasts: backup, restore, M3U, a folder that cannot be used, settings that could not be kept |
| **Why there is nothing** | `says_row`, words in `App.says`, the button in `App.remedy` (`online.blood`) | All empty and failed pages, a catalog, a directory | Lyrics' "No lyrics" (`words_page`) |
| **What is still coming** | `wait_row`, `squares_row`; `lit_line` breathing | Songs, covers; Search's field, a held cover | |
| **The download's status** | `download_status` | Album, playlist, a download's page | |
| **A progress line** | `lit_line`, `reached`, `download_progress_line` | What plays 3 high, the player 6, an episode 2, a download 2, Undo 2, Search 2 | The rail under it is drawn by each |
| **The order hint** | `order_row` | A playlist while Order is on | |

### The player
| Piece | Code |
|---|---|
| The whole, and how its heights are shared | `player_page`, `App.shares` (`player.blood`) |
| Cover, names, sound details | `cover_of`, `names_row`, `audio_details` |
| Lyrics and Up next, opening in place | `fold_row` by `lyrics_row` and `next_row`; `shuffled_mark`; `tools_row` |
| The words | `words_page` (`words_screen.blood`) |
| The song's line with times; the buttons | `track`, `player_foot` |
| A video on its side | `video_player`, `video_text` |

### What holds it together
`screen` (a page on its ground, the foot over it, the sheet over all), `foot` and `grounds`, `blocks` (stops a press from going
through), `rows_of`, `list_rows`, `row_of`, `track_row` (the list and which piece a row is), `shifted` (a row on its way), `who_width`,
`Look`, `fill`, `mixed`, `veil`. Heights of rows are not in the pieces but in `App.tall` (`pages.blood`).

## 5 Each kind of thing, place by place

Cover in dp; "kind" and "phone" are the small signs.

### A song
| Where | Piece | Cover | Second line | Kind | Phone | End |
|---|---|---|---|---|---|---|
| Search | `card_row` | 36 | artist | yes | yes | dots |
| Recent | `card_row` | 36 | artist | yes | yes | cross |
| Home, a catalog | `song_row` | 36 | artist | no | only a downloaded one | dots |
| Tracks, Saved songs, artist's Yours | `song_row` | 36 | artist | no | no, but for a downloaded one; on Yours where others are among them | dots |
| Artist's Popular, playlist | `song_row` | 36 | artist | no | yes, where others are among them | dots |
| Playlist while ordering, Up next | `song_row` | 36 | artist | no | yes | dots and handle |
| Album | `song_row` | number | artist, length | no | yes, where others are among them | dots |
| A download's page | `song_row` | 36 | artist | no | yes | dots |
| What plays | `card` | 40 | artist · source | no | no | pause, next, arrow |
| Player | `names_row` | up to 300, or 44 | artist; From … | no | yes | add, save |
| A song's sheet | `sheet_head` | 40 | artist; From …, length, download | no | no | close |
| Downloads | `download_item` | 36 | kind, state, song at fault | yes | no | buttons |

### An album
| Where | Piece | Cover | Second line | Kind | Phone |
|---|---|---|---|---|---|
| Home's cards | `cards_row` | 44 | rest of the name, or "Album" | yes | yes |
| Home's catalogs, More by | `tile` | 96 | artist; year | no | More by: yes |
| Library's list | `card_row` | 48 | Album · artist | no | yes |
| Library's covers | `tile` | 4 across | artist | no | no |
| Artist: Albums, Singles | `tile` | 2, 3 across | year | no | yes |
| Search, Recent | `card_row` | 36 | artist | yes | yes |
| Its page | `page_head` | 160, or 44 | artist; facts | word | no |
| Downloads | `download_item` | 36 | kind, state | yes | no |

### A playlist
| Where | Piece | Cover | Second line | Kind | Phone |
|---|---|---|---|---|---|
| Home's cards | `cards_row` | 44, four | rest of the name, or "Playlist" | yes | if downloaded |
| Home's catalogs | `tile` | 96 | by whom | no | no |
| Library's list | `card_row` | 48, four | Playlist · songs, or by whom | no | if downloaded |
| Library's covers | `tile` | 4 across | songs, or by whom | no | no |
| Search, Recent | `card_row` | 36, one | by whom | yes | no |
| Add to list | `sheet_row` | 36, four | songs | no | no |
| Its page | `page_head` | 160 or 44, four | facts | word | no |
| Downloads | `download_item` | 36, its first song's | kind, state | yes | no |

Saved songs stand in Library as one more playlist: a tick on `key`, "Saved songs", the count.

### An artist
| Where | Piece | Picture | Second line | Kind | Phone |
|---|---|---|---|---|---|
| Home's cards | `cards_row` | 44 round | "Artist" | yes | yes |
| Home's catalogs | `tile` | 96 round | none | no | no |
| Library's list | `card_row` | 48 round | "Artist" | no | no |
| Library's covers | `tile` | 4 across, round | "Artist"; none for a source's | no | no |
| Similar | `tile` | 3 across, round | none | no | no |
| Search, Recent | `card_row` | 36 square | "Artist" | yes | yes |
| Several of one song | `sheet_row` | 36 round | none | no | no |
| His page | `page_head` | photo, folded 44 square | facts | no | no |

### A podcast
| Where | Piece | Picture | Second line | End |
|---|---|---|---|---|
| A top folder in Library | `card_row`, `tile` | 48, 4 across: the sign | Podcast · episodes | |
| A folder on the Podcasts page | `sect_row` | the folder's sign | count beside the name | arrow |
| An episode there | `card_row` | 36: the sign | what is left, a thin line | bin |
| An episode in Library | `card_row`, `tile` | 48, 4 across | Episode · what is left | |
| What plays | `card` | 40: the sign | folder · sign | pause, bin, arrow |
| Player | `names_row`, `cover_of` | the sign or the film | folder; From … | bin |
| Up next | `song_row` | 36: a note | folder | dots, handle |

### A source, an addon, a setting
`setting_row` in Settings; its name in "From …" in the player, in a song's sheet, beside a catalog's name on Home.

## 6 States

| State | Looks | Code |
|---|---|---|
| Plays | Name in `lit`, three bars over the picture or in the number's place | `sound_bars`, `App.tile_plays` |
| Plays, paused | The bars at rest | `bars_pose` |
| On, in the player and the page's Shuffle | White, a 3 high line in `lit` under it | `switched`, `shuffle_key`, `tools_row`, `sleep_button`, `shuffled_mark` |
| On, a setting | The switch's ground in `switched`, the knob at the right | `setting_switch` |
| Chosen, a chip | Ground in `key`, a cross | `filter_rows` |
| Chosen, an artist's part | A light ground | `pieces_row` |
| Chosen, in a sheet | A tick | `sort_row`, `sleep_sheet` |
| Here, a place | The sign filled, where it has such a form | `nav` |
| This page is the queue | Play's border in `lit`, its sign Pause | `play_key` |
| Cannot be done | `faint`; on an empty page not pressed | `acts_row`, `player_foot` |
| Gone | `faint`, "No longer to be found" or "Unmatched" | `song_row` |
| Comes | Breathing shapes; a breathing line | `wait_row`, `squares_row`, `lit_line` |
| Failed | The red bang, words white or soft; a button where something helps | `Failed`, `undo_card`, `says_row` |
| Empty | One sentence and a button | `says_row`, `button_row` |
| Downloading, waiting, downloaded | `Download`, `Wifi`, `Phone` before the second line | `App.download_mark` |
| Pressed | Dims to 65%; in lists nothing; the page's actions shrink and spring | `press_mark`, `App.posed` |
| Held and carried | A band in `up`, over the others | `song_row`, `shifted` |
| Folded | Arrow down, a hint at the end | `sect_row`, `Peek` |
| Left hand | What is pressed on the other side | `App.nth`, `App.sided`, `App.near`, `App.far` (`hand.blood`) |
| Without motion | Only the end state | `App.reduced` |
| Low or wide screen | Player's buttons in one row; sheets in two columns | `App.one_row`, `App.in_pairs` |

## 7 Pages, menus and sheets

From `App.page_as` (`pages.blood`); the rows are `Row`, and `row_of` says which piece draws each. Every page has what plays and the
places; pages gone into have the row of actions.

| Page (`Place`) | Its rows | Actions | Behind More |
|---|---|---|---|
| `Home` | `Title`, catalogs as `Sect` with `Rail`, `Song`, `Longer`, `Wait`, `Squares`, `Unreached`, `Again`; Earlier; `Cards`, `Apart`. With nothing yet `Says`, `Press`, `Find` | | Fold all |
| `Search` | `Title`, `Hit`, `Song`, or `Word` and `Recent`; `Wait`, `Says`, `Press` | the field | |
| `Library` | `Over`, `Item` or `Tiles`; `Says`, `Press`, `Make`. Podcasts: `Title`, `Sect`, `Song`, `Empty`. Tracks: `Title`, `Sect`, `Song` | chips, order | Tracks: Shuffle. Fold all |
| `Downloads` | `Title`, `DownloadSection`, `DownloadItem`, `Says` | chips, order | |
| `Album`, `Far` album | `Head`, `DownloadStatus`, `Sect` with `Song` and `Wait`, About (`About`), More by (`Rail`) | Back, Save (only `Far`), Shuffle, Play | Add to list, Play next, the download's, Fold all |
| `Artist`, `Far` artist | `Head`; one of five parts: `Song`, `More`, `Word`, `Tiles`, `Wait`, `Squares`, `Says`, `Press` | the parts; Back, Save (only `Far`), Shuffle, Play | Add to list, Play next, Fold photo |
| `List` | `Head`, `DownloadStatus`, `Order`, `Sect`, `Song`, `Says` | Back, Shuffle, Play | Delete, Rename, Export M3U, Order, Play next, the download's, Fold all |
| `Far` playlist | As an album without its parts | Back, Save, Shuffle, Play | Add to list, Play next, the download's, Fold all |
| `Saved` | `Title`, `Song` | Back, Shuffle, Play | |
| `OfflineGroup` | `Title`, `DownloadStatus`, `Over`, `Song` | Back, Shuffle, Play | the download's |
| `Cast` | `Title`, `Sect`, `Song`, `Empty`, `Says`, `Press` | Back | Fold all |
| `Settings` | `Title`, `Sect`, `Set`, `Apart`, `BackupNote` | | Fold all |
| `Player`, `Queue`, `Words` | One page with its rows open or shut, see 4 | | its dots |

`Pick` is a row of the sheets that list playlists or artists.

| Sheet (`App.sheeted`) | Opened by | Holds, from the top |
|---|---|---|
| Of a song (`song_sheet`, `App.sheet_acts`) | its dots | Go to artist or Artists, Go to album, Play from …, Download or Cancel, Delete, Try again, View download, Remove (playlist, Up next), Save or Saved, Add to list, Play next |
| Of what plays | the player's dots | Go to artist, Go to album, Play from …, the download's |
| Of an addon (`song_sheet`) | holding it in Settings | Remove |
| Of a Home card (`card_sheet`) | holding it | Remove from Home, Shuffle, Play |
| Add to list (`picking`) | the menu, a song's sheet, player, Up next | the playlists, New playlist |
| Artists (`picking`) | a name that stands for several | the artists |
| Order (`sort_sheet`) | Library's order button | Lately played, Lately added, By name, As a list, As covers, New playlist |
| Speakers (`speaker_sheet`) | player | Choose audio output |
| Sleep timer (`sleep_sheet`) | player | 5 to 60 min, End of current item, Off or Cancel timer |
| A name, key or address (`naming`) | New playlist, Rename, TorBox, Add an addon | the field and Make, Save or Add |
| The ask (`ask_sheet`) | taking out or deleting what is downloaded; Remove | Take out or Remove download, Keep |

Android draws: the folder and file pickers, the choice of speakers, the permission for notifications, the question before a restore
(`BackupFiles.java`), toasts (`BackupFiles`, `Kept`, `Http`, `MainActivity`), the media controls (`Session`), the download
notification (`DownloadService`), the keyboard, the film's picture (`Video`).

## 8 What passes the shared pieces by

A change of the piece at the left does not reach what is at the right.

1. **The row** (`card_row`): `song_row`, `download_item`, `card`, `sheet_row`, `setting_row` each lay out cover, name and second
   line themselves. Make the cover larger: `COVER` reaches rows, songs, Downloads and sheets, not Library (`LCOVER`), what plays
   (`CARD_COVER`) or Home (`CARD_H`).
2. **The button with a ground** (`button_row`): `order_row`, `audio_only`, `download_button`, `naming`.
3. **The line under what is on** (`switched`): `shuffle_key`, `shuffled_mark`, `tools_row`, `sleep_button`.
4. **Save, Shuffle and Play of a page** (`save_sign`, `shuffle_sign`, `play_key`) are drawn apart from `sign_as`, as they move.
5. **The round picture**: `round_cover`, `thing_art`, `sect_row`.
6. **The light ground**: seven strengths written out (2, Colours).
7. **The sign with its word** has its distance written in place: 3 in chips, 4 before small words and in Sleep timer, 5 in the
   page's actions, 6 in buttons, 8 in Lyrics and Up next, 12 in sheets and Settings.
8. **Headings that do not fold**: `word_row`, `.DownloadSection`, `menu_word`.
9. **Heights**: a piece does not know its own. `App.tall`, `App.head_tall`, `App.foot_height`, `App.shares`, `App.sheet_height` and
   `DownloadJob.status_height` hold them apart from the drawing.
10. **What a finger hits without a button** is worked out from the same layout a second time: `App.tile_at`, `App.act_at`,
    `App.zone`, `App.gripped`, `App.held_row`, `App.on_cross`, `App.on_card`, `App.on_field`, `App.lyrics_thumb`.
11. **Numbers in the drawing** that no value names: the head's 7, 8, 10 and 15 (`page_head`, `App.strip`); `+ 6` of a part's line
    (`sect_row`); 26 of the artist in what plays (`card`); 14, 6, 18 and 3 of the song's line (`track`); 88 of the sleep timer and
    120 of Speakers (`player_foot`); 60 and 80 of Downloads' buttons; 80 of Done; the sheet's round 10.
12. **Android's** surfaces (7) know none of it but the mark's stroke and the colour of the typing mark.

Nothing leads to these any more: the sign `Film`, the hint `Peek.Mic`, the tile `New` in `tile`, the words "New list" in `said`.

## 9 Every feature, whatever the design

What a new design has to offer. Taken from `Msg` and `Act`, `Setting`, the gestures in `fold.blood` and `App.tick`, and Android's
side. Nothing here says how it looks.

### Everywhere
- Go to Home, Search, Library, Settings; see which of them one is in; go back; leave the app.
- See what plays: picture, name, artist or folder, source, how far. Pause and go on, next, open the player, go to the artist or the
  folder. An episode: delete it instead of next. Previous and next by sliding.
- Put the places away and bring them back.
- See what was just done and undo it, also several removals at once; dismiss it; be told what failed, and play from another source.
- Everything for either hand; every control named for a screen reader; no motion where the phone asks for none; upright, on its side,
  on a low screen; the same place again after Android made the screen anew.

### Of a song
Play it where it stands · go to its artist, or choose among several · go to its album · play next · add to a list, be told it is there
already from another source, make a new list for it · save, take out · download, cancel, try again, delete the download, see the
download it belongs to · play from another source that has it · see artist, source, length, download state, that it plays, that it is on
the phone, that it is gone.

### Of an album, an artist, a playlist, the saved songs
Open · play · shuffle · play at once from a list by holding · save, take out (a source's) · add all to a list · play all next ·
download, cancel, try again, delete the download (album, playlist) · see that it plays, is on the phone, is downloaded.

### Home
What was started last, eight and the eight before · open, play, shuffle, remove from Home · each addon's catalogs: open and fold,
albums, artists and playlists to open or play, songs to play, show more, more at the row's end, try again · with nothing yet: choose the
music folder, search · fold and open all.

### Search
Type, clear · one's own and every source at once, the best nearest the field · open, play, play by holding · a song's options · more
at the far end · be told when a source did not answer, try again · Recent: open, play, take out.

### Library
All, or only playlists, albums, artists, podcasts, tracks, downloads · by lately played, lately added, name · as a list or covers ·
saved songs · new playlist · tracks by when they came, shuffle them · choose the folder, also again when it is gone · fold and open all.

### Album
Picture, name, artist, year, songs, length · its songs in order with numbers and lengths · what is still coming · about it: day, genre,
label, words · more by the artist, and all of it · fold the picture, the parts.

### Artist
Photo, name, how much there is · yours, popular, albums, singles, similar, one at a time · all of one's own songs · albums of one's
own · try again · fold the photo.

### Playlist
Its four covers, name, songs, length · rename, delete, export as M3U · change the order by carrying, by holding or by handles · remove a
song · songs that are gone or unmatched · download status with try again.

### Podcasts
Folders in folders, how many in each · episodes: play from where it was left, what is left, heard · delete with undo · choose the
folder, also again.

### Downloads
What runs, what needs attention, what is there · of each: kind, how far, size, why it failed and at which song · cancel, retry, remove
with a question and undo · open its songs, also with the source off.

### Settings
Music folder · podcast folder · YouTube Music on or off · TorBox's key, also to take it out · addons: add, on or off, remove with undo ·
download on Wi-Fi only · similar songs after the queue · lyrics for all songs · show track details · left hand · export and restore a
backup, with its note · import M3U.

### Player
Picture, name, artist or folder, source, details of the sound · pause, next, previous, move within it, times · by sliding: another song,
close, open · shuffle, repeat all, repeat one · add to a list, save · options · lyrics for this song, follow, tap a line to go there,
scroll, earlier, later · Up next: what comes, jump to one, carry, remove, play next, save, continue with similar songs, add all to a list,
clear, go back into order · speakers · sleep timer in minutes, at the end, off, time left · an episode: delete; a film: watch, sound
only, on its side with controls shown and hidden.

### Outside the app
Controls on the lock screen, in the notifications and on headsets, also after a restart · download notification that opens Downloads ·
the permission for notifications.

## 10 Another design

**What is ready.** What is known and decided (`App`) is apart from the drawing; a drawing only sends `Msg`. One line starts all of
it: `fn draw(a, v) { screen(a, v) }` (`app.blood`). `Card` in `row.blood` already is a thing's facts without its look.

**Three sizes of change**
1. *Another skin*, same places: values (2), `Hue.page` and `Hue.foot`, `sign_as`. Three files. Reaches everything but section 8.
2. *Another look of the pieces*, same pages: the functions in section 4, and the heights in `App.tall`.
3. *Another design altogether*: a second `screen` beside this one, and a switch where `draw` calls it.

**What stands in the way of 3**, in the order to remove it; the first two are the consistency work anyway:
1. One piece for one thing: section 8, points 1 to 8.
2. One value for one meaning: a name for the light ground, one for the distance of a sign from its word.
3. What a song, an album, an artist, a playlist, an episode and a download say, worked out in one place as `Card` is, and only laid out
   by the pieces. Today `thing_under`, `found_thing`, `recent_row`, `tile` and `download_item` each decide it.
4. Heights and hits with the design: points 9 and 10. Scrolling, holding, carrying and sliding ask the design where things are
   instead of knowing it.
5. Then the switch: a value in `Kept` and one `match` in `draw`. Section 9 is the list the second design is checked against.

Not needed: a theme engine, a tokens file, a component framework.

## 11 Is this list whole?

Every function that draws, every value of `measures.blood`, every time of motion, sign, row and place: run this in the repository. It
prints what is in the code and not in this file, and nothing when the list is whole. That each `Msg`, `Act` and `Setting` has its
feature in section 9 was gone through by hand, and is to be again when one is added.

```sh
names() {
  # Everything that draws.
  sed -nE 's/^(priv )?fn ([a-z_]+).*mut v: ui\.View<Msg>.*/\2/p' $(ls core/*.blood | grep -v _tests)
  # Sizes, and the times of motion.
  sed -nE 's/^const ([A-Z_]+):.*/\1/p' core/measures.blood
  sed -nE 's/^const ([A-Z_]+_NS):.*/\1/p' core/{fold,motion,player,press,tint,sound_bars}.blood
  # Signs, rows, pages.
  grep -oP '^enum Sign \{ \K.*(?= \})' core/icons.blood | tr -d ' ' | tr , '\n'
  awk '/^enum Row/{r=1;next} /^}/{r=0} r&&!/\/\//' core/pages.blood | grep -oP '^ +\K[A-Z]\w+'
  awk '/^pub enum Place/{r=1;next} /^}/{r=0} r&&!/\/\//' core/pages.blood | grep -oE '\b[A-Z][A-Za-z]+'
}
names | sort -u | while read -r n; do grep -qw -- "$n" design/SYSTEM.md || echo "$n"; done
```
