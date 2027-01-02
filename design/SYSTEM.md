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
| `GAP` | 12 | The one padding: `SIDES`, `SECT`, `RAIL`, `FIELD`, `CARD_SIDE`, `ACTS`, `PIECES`, `SHEET_END`, `TYPED`, `FIELD_IN`; between covers; cover to words |
| `SIDES`, `CARD_SIDE` | = `GAP` | Every page's and the foot's side edge |
| `SIGN_GAP` | 4 | A small sign to the small words after it |
| `ON_LINE`, `ON_GAP` | 3, 4 | The line under what is on: its height, and how far under |
| `LIGHT` | 0.08 | The white in a ground that is a little lighter (`raised`); half of it is `dim` |
| `FIELD_IN` | = `GAP` | Where typing begins in its field |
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
| `ROW` | 48 | Every row of a list, Downloads included; the texts and buttons of an empty page |
| `ITEM` | 44 | Rows of every sheet and of Settings |
| `SECT` | = 24 | A heading's line; `GAP` is seen over and under it |
| `KEY` | 44 | The height pressed of buttons, links, part headings, fields; = `TYPED`, `FILTER_ROW` |
| `BOX` | 28 | The height seen of buttons with a ground; = `FILTER_CHIP`, `PIECES` |
| `FILTER_CHIP`, `FILTER_ROW`, `CHIP_WORDS` | = 32, = 44, six widths | Library's chips, and on which line each lands |
| `END_KEY`, `CROSS_REACH`, `GRIP` | 48, = 48, 48 | What is pressed at a row's end |
| `CARD_H`, `CARD_REACH` | 44, 2 | Home's cards, and how far what is pressed reaches over them |
| `FIELD_BOX`, `FIELD`, `DONE` | 44, = 68, 72 | The search's field; the button beside a typed name |
| `CARD_BODY`, `CARD` | | What plays |
| `NAV`, `ACTS`, `PIECES`, `PIECES_UP`, `PIECES_TOP`, `FOOT_TOP` | 60, = 63, = 40, 12, = 12, 0 | The places; the page's actions; an artist's parts and how far they are pressed upward |
| `MENU`, `MENU_WORD`, `MENU_COLUMNS` (`fold.blood`) | 48, 20, 5 | The menu behind More |
| `SHEET_HEAD`, `SHEET_TOP`, `SHEET_END`, `TYPED` | 60, = 64, = 12, = 68 | Every sheet; the part a name is typed in |
| `CARD_SAYS`, `UNDO_KEY`, `CROSS`, `MARK` | 48, 60, 44, 18 | The card of Undo |
| `SW_W`, `SW_H` | 40, 22 | Switches in Settings and of Lyrics |
| `NAMES`, `FOLD_ROW`, `LYRICS_ROW`, `TOOLS`, `SEEK` | 62, 44, 48, 44, 44 | The player: names, Up next, Lyrics, the tools of both, the song's line |
| `KEYS`, `LOW_KEYS`, `LAST_ROW`, `PLAYER_BTN`, `PLAY_W`, `PLAY_H`, `SLEEP_KEY`, `SPEAKERS_KEY`, `PLAYER_EDGE` | 58, 48, 48, 48, 64, 48, = 8 | The player's buttons; Audio only |
| `LOW`, `ONE_ROW` (`app.blood`) | 512, 488 | From which screen height the player is low, and from which width its buttons stand in one row |
| `SOURCE` (`foot.blood`) | 110 | The most the source's name takes in what plays |
| `BARS_WIDE`, `BARS_HIGH` (`sound_bars.blood`) | 16, 14 | The three bars; the width also an album's number column |

**How many are shown:** `GRID` 8 cards on Home, and 8 Earlier · `FIRST` 5 songs of a catalog, then `MORE` 16 at a time · `YOURS` 8 of
one's own songs on an artist's page · `RECENT` 8, at most `RECENT_MOST` 12.

### Pictures
| Value | Is | Changes |
|---|---|---|
| `COVER` | 36 | Covers of every row and sheet; what plays (`CARD_COVER`) |
| `SMALL_ART` | 44 | The folded picture of a page, the player's small cover |
| `COVERS_ACROSS`, `NAME`, `WHOSE`, `WHOSE_UP`, `OVER_ART`, `RAIL` | 3, 21, 16, 8, = 6, | Covers across on every page; the lines under them |
| `WHO_TALL` | 32 | An artist's name in a row, as pressed |
| `HEAD_LOW` | 2 | Under a head's last line |
| `HEAD_ART`, `ARTIST_PHOTO` | 160, 190 | The picture of an album or a playlist; an artist's photo |
| `COVER_MOST`, `COVER_MIN` | 300, 48 | The player's cover |
| `PEEK`, `PEEK_GAP` | 16, 3 | The small covers at a folded part's end |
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

"A little lighter than the ground" is `raised` (`LIGHT`); what is fainter, as the cards under Earlier, is `dim`. With a grey cover
`key` and `lit` are lifted (`Hue.glow`), so that what is on is never darker or fainter than what is off.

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
| `Shuffle`, `Repeat`, `RepeatOne`, `Eight` | Shuffle, repeat, repeat one, similar songs go on | Player, actions, sheets, Settings. The page's Shuffle is drawn apart (`shuffle_sign`) |
| `Film` | YouTube Music | Settings |
| `Again`, `Export`, `Import`, `Info` | Try again; export; import; track details | Buttons and sheets; Settings |
| `After`, `AddTo`, `Clear` | Play next, add to list, clear the queue | Menu, sheets, player |
| `Plus`, `Saved` | Save, saved | Player, sheets; `Plus` also New playlist and Add an addon; `Saved` also Keep. The page's Save is drawn apart (`save_sign`) |
| `Tick` | Chosen, done | Sheets, Done, Saved songs' picture |
| `Minus`, `Bin`, `Wipe` | Take out of a list; delete; close, clear, dismiss | Sheets; episodes and Delete; sheets, field, card, Recent, chip, Cancel |
| `Rename`, `Key`, `Plug` | Type a name; a key; an addon | Sheets, Settings |
| `Dots`, `Grip`, `Menu` | Options; carry; More | Rows, player; rows; places |
| `Back`, `Up`, `Down` | Back; up; down | Actions; what plays; what plays, the player's way out. Folding arrows are `arrow_in` |
| `FoldUp`, `OpenUp`, `Order` | Fold all, open all; order | Menu; also Library's order button |
| `Home`, `Search`, `Library`, `Settings` | The places, each with a filled form | Places; `Search` also in the field and on buttons |
| `Queue`, `Words`, `Earlier`, `Later` | Up next, lyrics, words sooner or later | Player; `Words` also in Settings |
| `Speaker`, `Clock`, `Headphones` | Speakers, sleep timer, sound only | Player |
| `Folder`, `Hand` | Folder, left hand | Podcasts, Settings, buttons; Settings |

Where a sign stands at the edge, `ink_in`, `edge_nudge` and `end_mark_nudge` move it so its ink and not its box keeps the distance:
a sign drawn anew needs its number in `ink_in`.

Android has its own: the app's icon (`icon_mark.xml`) and the mark of the download notification (`download_mark.xml`), a copy of
`Download`.

## 4 Pieces

"Changes" is where a change of the piece arrives. "Not reached" is where the same thing is drawn by other code.

### Rows
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The row**: cover or number, name, second line, something at the end | `card_row` (`row.blood`), filled through `Card`; its end through `End`, `end_width`, `ending` | Every list: `song_row`, `thing_row` (Library, Search, Recent, a held thing), `episode_row`, `download_row` | Settings; sheets; what plays; Home's grid |
| **The second line**: sign of the kind, phone or download sign, words | `second_line`, `signs_wide` (`pieces.blood`) | Rows, covers, Home's cards, what plays | Settings and sheets, which have words only |
| **The settings row** | `setting_row`, `setting_switch`, with `signed_words` | Settings. The switch also in the player's Lyrics | The note under the backup rows |
| **The sheet row** | `sheet_row`, in `sheet_cells` | Every sheet | |
| **A line of text**, cut with dots and read whole | `line`, `fitted`, `ink` | Nearly every name | Numbers, buttons, messages. Two-line names use `broken` |

### Covers and cards
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **A picture**: one cover or four, a circle for an artist, the kind's sign where there is none, bars while it plays | `Art`, `art`, `shot` | Every picture on every page and sheet | |
| **The cover with its words** | `tile`; laid by `tile_row` and `rail_row`, `COVERS_ACROSS` | Every grid and sideways row | Home's grid |
| **Home's card** | `cards_row` | Home's eight and Earlier | |
| **What plays** | `card`, `reached` | The foot of every page | The player |
| **The bars** of what plays | `sound_bars` | Everywhere | |

### Buttons and choices
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **A sign to press** | `sign_button`, `nudged` | Row ends, field, sheets' close, card, what plays, player, video | Places, menu, tools |
| **The button**: words on a ground | `Key`, `button` (`pieces.blood`), in a list `button_row` | All, Show more, Try again, folder, Search, New playlist, Done, Make, Save, Add, Retry, Cancel, Remove, Audio only | |
| **The chip** | `chip` | Library's filters, an artist's parts | |
| **The line under what is on** | `on_line` | Buttons, chips, Shuffle, Repeat, Shuffled, Speakers, Sleep timer, Lyrics, Up next | |
| **A sign with its word under or beside it** | `signed_key`, `signed_words` | The player's last row, settings and sheet rows | Places and menu (`under_sign`) |
| **The page's actions** | `acts_row` draws, `foot_keys` is pressed (`press.blood`) | Every page gone into | |
| **A player's button that can be on** | `switched` | Shuffle and Repeat | |
| **The places and the menu** | `nav`, `menu`, `menu_word`, `under_sign` | All pages | |
| **A dim while pressed** | `press_mark` | Places, menu, sheets, player, cards, buttons | Rows of a list get the toolkit's |

### Headings and heads
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The heading** | `heading`; one that folds is `sect_row` with `arrow_in` | Every part of every page, Recent, Downloads' groups | |
| **The page's name** | `title_row` | Home, Search, Settings, a folder | Library's lists have none |
| **The page's head**: picture, name, artist, facts | `page_head` | Album, artist, playlist, Saved songs, a download | |
| **About** | `about_row` | Album | |

### Sheets, fields and messages
| Piece | Code | Changes | Not reached |
|---|---|---|---|
| **The sheet** | `sheet`, `sheet_head` | All sheets, also a held thing's (`thing_sheet`) and the question before a restore | |
| **The field** | `editor`, `field_hint`; grounds `field_ground` with `query_field`, and `naming` with `name_field` | Search; names, key, address | The two grounds are two drawings with the same values |
| **The card** | `undo_card` | Everything done, said or failed, also what Android's side has to say | Android's bubble when no screen of the app is there |
| **Why there is nothing** | `says_row`, `App.says`, `App.remedy` | All empty and failed pages | Lyrics' "No lyrics" (`words_page`) |
| **What is still coming** | `wait_row`, `squares_row`; `lit_line` | Songs, covers; Search's field, a held cover | |
| **The download's status** | `download_status` | Album, playlist, a download's page | |
| **A progress line** | `lit_line`, `reached` | What plays, the player, an episode, a download, the card, Search | The rail under it is drawn by each |
| **The order hint** | `order_row` | A playlist while Order is on | |

### The player
| Piece | Code |
|---|---|
| The whole, and how its heights are shared | `player_page`, `App.shares` |
| Cover, names, sound details | `cover_of`, `names_row`, `audio_details` |
| Lyrics and Up next, opening in place | `fold_row` by `lyrics_row` and `next_row`; `shuffled_mark`; `tools_row` |
| The words | `words_page` |
| The song's line with times; the buttons | `track`, `player_foot` |
| A video on its side | `video_player`, `video_text` |

### What holds it together
`screen`, `foot` and `grounds`, `blocks`, `rows_of`, `list_rows`, `row_of`, `track_row`, `shifted`, `who_width`, `Look`, `fill`,
`mixed`, `veil`. Heights of rows are not in the pieces but in `App.tall`. Lists and keys of one page: `item_row`, `filter_rows`,
`filter_keys`, `order_key`, `pieces_row`, `sheet_act`, `word_in`, `plain_key`, `save_key`, `shuffle_key`, `sleep_button`,
`more_button`, `audio_only`.

## 5 Each kind of thing, place by place

Every kind has one row (`card_row`, cover 36, 48 high) and one cover with words (`tile`, three across). The second line is the
sign of the kind, the phone or download sign, then the words; artists are round.

| Kind | Words under its name | Where it differs |
|---|---|---|
| A song | artist; in an album also its length | A number stands for the cover in an album. At the end: dots, a cross in Recent, a handle while ordering and in Up next |
| An album | artist; year among an artist's own | |
| A playlist | how many songs, or by whom | Four covers; the saved songs have a tick |
| An artist | "Artist" | Round; his page has a photo, round once folded |
| A podcast folder or episode | episodes, or what is left | Thin line of how far; a bin at the end |
| A download | how it stands, how much | One or two buttons at the end, a line at its foot |

What plays (`card`) and Home's grid (`cards_row`) have the same picture and second line in their own shape.

## 6 States

| State | Looks | Code |
|---|---|---|
| Plays | Name in `lit`, three bars over the picture or in the number's place | `sound_bars`, `App.tile_plays` |
| Plays, paused | The bars at rest | `bars_pose` |
| On | White, a 3 high line in `lit` under the word or sign | `on_line` |
| On, a setting | The switch's ground in `switched`, the knob at the right | `setting_switch` |
| Chosen, a chip or an artist's part | The line; Library's chip also has a cross | `chip` |
| Chosen, in a sheet | A tick | `sort_row`, `sleep_sheet` |
| Here, a place | The sign filled | `nav` |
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
| `Library` | `Over`, `Item` or `Tiles`; `Says`, `Press`, `Make`. Podcasts: `Sect`, `Song`, `Empty`. Tracks: `Sect`, `Song` | chips; order where it orders | Tracks: Shuffle. Fold all |
| `Downloads` | `DownloadSection`, `DownloadItem`, `Says` | chips, order | |
| `Album`, `Far` album | `Head`, `DownloadStatus`, `Sect` with `Song` and `Wait`, About (`About`), More by (`Rail`) | Back, Save (only `Far`), Shuffle, Play | Add to list, Play next, the download's, Fold all |
| `Artist`, `Far` artist | `Head`; one of five parts: `Song`, `More`, `Word`, `Tiles`, `Wait`, `Squares`, `Says`, `Press` | the parts; Back, Save (only `Far`), Shuffle, Play | Add to list, Play next, Fold photo |
| `List` | `Head`, `DownloadStatus`, `Order`, `Sect`, `Song`, `Says` | Back, Shuffle, Play | Delete, Rename, Export M3U, Order, Play next, the download's, Fold all |
| `Far` playlist | As an album without its parts | Back, Save, Shuffle, Play | Add to list, Play next, the download's, Fold all |
| `Saved` | `Head`, `Sect`, `Song` | Back, Shuffle, Play | |
| `OfflineGroup` | `Head`, `DownloadStatus`, `Sect`, `Song` | Back, Shuffle, Play | the download's |
| `Cast` | `Title`, `Sect`, `Song`, `Empty`, `Says`, `Press` | Back | Fold all |
| `Settings` | `Title`, `Sect`, `Set`, `Apart`, `BackupNote` | | Fold all |
| `Player`, `Queue`, `Words` | One page with its rows open or shut, see 4 | | its dots |

`Pick` is a row of the sheets that list playlists or artists.

| Sheet (`App.sheeted`) | Opened by | Holds, from the top |
|---|---|---|
| Of a song (`song_sheet`, `App.sheet_acts`) | its dots | Go to artist or Artists, Go to album, Play from …, Download or Cancel, Delete, Try again, View download, Remove (playlist, Up next), Save or Saved, Add to list, Play next |
| Of what plays | the player's dots | Go to artist, Go to album, Play from …, the download's |
| Of an addon (`song_sheet`) | holding it in Settings | Remove |
| Of a held thing (`thing_sheet`) | holding an album, artist, playlist, folder or episode on any page | Remove from Home, Delete, Save or Saved, Add to list, Play next, Shuffle, Play, as fits it |
| Add to list (`picking`) | the menu, a song's sheet, player, Up next | the playlists, New playlist |
| Artists (`picking`) | a name that stands for several | the artists |
| Order (`sort_sheet`) | Library's order button | Lately played, Lately added, By name, As a list, As covers, New playlist |
| Speakers (`speaker_sheet`) | player | Choose audio output |
| Sleep timer (`sleep_sheet`) | player | 5 to 60 min, End of current item, Off or Cancel timer |
| A name, key or address (`naming`) | New playlist, Rename, TorBox, Add an addon | the field and Make, Save or Add |
| The ask (`ask_sheet`) | taking out or deleting what is downloaded; Remove; a backup that was read | Take out or Remove download, Keep; Restore backup |

Android draws: the folder and file pickers, the choice of speakers, the permission for notifications, a bubble for a message only
when no screen of the app is there (`Phone.say`), the media controls (`Session`), the download
notification (`DownloadService`), the keyboard, the film's picture (`Video`).

## 8 What passes the shared pieces by

A change of the piece at the left does not reach what is at the right.

1. **The row** (`card_row`): `setting_row`, `sheet_row`, `card` and `cards_row` lay out picture or sign and words themselves.
2. **Save, Shuffle and Play of a page** (`save_sign`, `shuffle_sign`, `play_key`) are drawn apart from `sign_as`, as they move.
3. **The two fields' grounds** are two drawings with the same values.
4. **The places and the menu** set a sign over its word by `under_sign`, the player's last row by `signed_key`.
5. **Heights**: a piece does not know its own. `App.tall`, `App.head_tall`, `App.foot_height`, `App.shares`, `App.sheet_height` and
   `DownloadJob.status_height` hold them apart from the drawing.
6. **What a finger hits without a button** is worked out from the same layout a second time: `App.tile_at`, `App.act_at`,
    `App.zone`, `App.gripped`, `App.held_row`, `App.on_cross`, `App.on_card`, `App.on_field`, `App.lyrics_thumb`.
7. **Numbers in the drawing** that no value names: a few distances in `page_head`, `App.strip`, `track` and the player's foot.
8. **Android's** surfaces (7) know none of it but the mark's stroke and the colour of the typing mark.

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
