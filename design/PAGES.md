# Bloodbeat, page by page

What each page is drawn from, and every feature: [SYSTEM.md](SYSTEM.md). What does not fit yet: [INCONSISTENCIES.md](INCONSISTENCIES.md).

Decided with the owner. `prototype.html` is every page to try in a browser, in the look of 0.6; it needs the covers in
`build/design/covers/` (so it is served from `build/design/fold/`), which are real ones and not kept here.

## Everywhere
- **One piece for one thing** (the owner, 2 January 2027): a row, a button, what is on, a picture, a heading and a sheet are each
  drawn in one place (`core/pieces.blood`, `core/row.blood`, `core/sheet.blood`) and look the same on every page. His answers:
  - **One row:** 48 high with a cover of 36, everywhere. A download says how it stands in its second line.
  - **One second line:** the sign of the kind, the phone sign where it is on the phone, then the words ("◎ Vesna Quarry",
    "▤ 9 songs"). The kind's word stands only where there is nothing else to say, as under an artist. This holds for songs too,
    also inside an album; an artist's name that can be pressed has 16 dp less for it.
  - **What is on has a line:** the word stays white and a short line in the colour of what plays stands under it (buttons,
    chips, an artist's parts). Switches in Settings, ticks in sheets and the filled signs of the places stay as they are.
  - **One button:** 28 high and as wide as its words, on a ground; beside a field as high as the field. All and "Show 7 more"
    are this button too, as Try again is.
  - **Artists are round** wherever they are shown, Search and a folded photo included.
  - **Covers stand three across** wherever covers stand in a grid or a sideways row.
  - **No heading names Library's lists:** the chosen chip says it, at the thumb.
  - **Holding always opens a sheet,** for albums, artists and playlists on every page: Play, Shuffle, Play next, Add to list,
    Save, and what belongs there. Playing takes one more press. Songs are still carried.
  - **Five, always:** More stands beside the four places on every page, faint where the page has nothing more.
  - **One head:** Saved songs and a download have the head of a playlist: picture, how many, how long, and More.
  - **One heading:** the same letters and space everywhere; the arrow only where it folds. Recent does not fold.
  - **A sign stays before its word** in either hand; only what is pressed at the edge changes sides.
- **The look is "Tint", drawn for the owner and chosen by him on 26 December 2026.** Letters in Schibsted Grotesk, white on dark
  grounds, corners of 5 dp, no lines and no frames, nothing round but artists. It is being built in steps; what is written here
  is what the app does now.
- **Colour comes from the covers** (`core/tint.blood`). The foot, the player and the sheets have that of what plays; an album's,
  an artist's or a playlist's page has that of its picture; every other page that of what plays. Orange covers turn it brown,
  black-and-white ones grey, and so does an episode. When a cover is read, or another song comes, the colour changes over in half
  a second. The app has no colour of its own and no setting for one; the one chosen in 0.6 stays in what is written down. Small
  letters keep a contrast of 4.5 to 1 on every ground, whatever the cover. **One ink:** everything drawn on the screen is white;
  the page's colour stands around it, in grounds, beds, lines and borders — never in a sign or a word itself, but what is sung,
  and the name of what plays may take the colour. A failure is the one red of its bang; its words stay white or faint.
  What cannot be done may be faint.
- Signs are drawn (`core/icons.blood`): strokes with round ends, those that start or stop something filled. Letters the font does
  not have, as Russian ones, come in the phone's own, on the same line and in the same weight.
- What does not fit its line ends in dots; a screen reader says all of it. An album's or a playlist's name may take two lines.
- **Every button is within the thumb's reach,** nothing to press at the top. A page that does not fill the screen stands on the
  foot. What is pressed is 48 dp high wherever its neighbours allow, never under 44, but for an artist's name in a list or under a cover (32
  there), which leaves the rest to the song or the cover. What is seen of a button is often smaller than what is pressed.
- **Everything is dense** (the owner's choice of drawing B, `build/design/dense/`), from one table of measures
  (`core/measures.blood`). Letters in dp: a page's name 24 bold, an artist's 30, an album's 22, a part's 16, a row's name 14, its
  second line and the words of the places 12, buttons and small words 12, a line of the lyrics 23; never under 12. Rows are 48 high with a cover of 36,
  a sheet's 44, a part's name 24 (pressed 44), what can be done with a page stands in a row 63 high, all of it pressed, what plays is 67
  with a cover of 40, the places are 60, the search's field 44, the card of Undo 48, the player's cover 300 at the most.
- **One padding, seen** (the owner, 28 December 2026: "it should all be the same padding"; `GAP`, 12 dp, one line to change):
  from the screen's edges to what is drawn, both alike; between a page's blocks (its name and what is under it, Home's parts);
  from a page's end to the foot; over, under and beside the row of actions, Library's filters and Search's field; round the
  cover of what plays. It is measured to what is seen, not to what is pressed, and it is also the space between two covers,
  between Home's cards and Library's covers. Rows keep their own heights, and an album's numbers stay close to the edge (the
  owner, 27 December).
  Edge controls use the wider thumb inset (`THUMB_INSET`, 20 dp to the ink), mirrored in the left hand. This replaces the
  12 dp edge rule for controls only. The player's buttons move their targets in and keep the signs centered inside them.
- Shape says the kind: a square is an album or a playlist, a circle an artist, and the sign of the kind says it again. A
  playlist shows four of its covers, on every page the same picture.
- **The foot,** from its top: what can be done with the page; what plays; the places. What plays and the places are always there.
  The search has its field over what plays.
- **The page runs on behind the places** (the owner, 28 December 2026), down to the screen's edge, seen through a nearly black
  that hides 82% of it, one strength from their top to the screen's foot, and behind nothing else: what can be done with the page,
  Library's filters, the search's field and what plays are solid. With nothing playing the places lie straight over the page, or
  under its row of actions. Nothing behind them can be pressed, held or carried, and a page at its end stops a full gap clear of
  the foot as before. While More's menu is out the places are solid, one piece with it.
- **A screen made anew is where the last one was** (27 December 2026): after another text size, display size or language, or
  when Android dropped the screen while the app was away, the same page stands there, scrolled as it was, an open player open.
  Sheets and menus do not come back.
- **The places,** each with its sign and its word, all of them white: Home, Search, Library, Settings. The one one is at has its
  sign filled; a page gone into belongs to the place it was opened from. The app begins with Home.
- **What can be done with the page** has a row of its own over what plays, only on pages that were gone into: Back, Save or Saved
  (where it can be saved), Shuffle, and Play. A directory of podcasts has only Back. On an artist's page a row
  of his parts stands over it.
  - **Play is the sign alone,** always white, in a border with a finer outline round it (his choice, 27 December 2026). Border and
    outline are white, and take the page's colour in half a second while the queue holds this page's songs; then Play is also
    Pause, the triangle parting into the two bars, and pauses and goes on instead of starting anew.
  - **The queue is this page's** when it holds just its songs that can play, in any order: not after one was added or taken out,
    after similar songs ran on, or from another source. Played to its end, Play and Shuffle start the page anew.
  - **Shuffle** switches shuffle on and off while the queue is the page's, the song going on; else it starts the songs shuffled.
    While on, its sign stands turned over, its word white and bold, and a line in the page's colour stands under both. So it is
    with everything of the player that can be on: white, with a short thick line in the colour of what plays when on. Up next
    says "Shuffled", white, beside the sign.
  - **The row answers a finger** (27 December 2026): under it the sign and word shrink, Play's outline draws in; let go, they
    spring back, and a light runs once round the outline where playing starts or stops. Save bursts into "Saved" and turns back.
    With motion off only the new state shows.
- **Parts fold.** A page's parts each have a row with the name, how much is in it, and an arrow on the line of the row's other end
  buttons; a tap anywhere on it opens the part or
  folds it up, in place, in a third of a second. Folded, it shows a hint of what is in it at its end: three small covers, or a few
  words. What opens low on the page comes into view. Where a part is a piece of something larger, All stands in its row once it is
  open. What was folded or opened stays so, also when the app is started anew, and for every page of its kind.
- **A row of covers goes sideways** where a part has one; begun up or down, the finger scrolls the page.
- **The picture of an album, an artist or a playlist folds too,** by the arrow beside the name: it then stands small before it.
- **Nothing repeats.** More stands at the thumb end of the bottom bar, faint where the page has nothing more. It opens between what plays
  and the places; there is no Go to group. It holds a playlist's Delete, Rename, Order, Play next; an album's or artist's Add to list
  and Play next; Tracks' Shuffle. Last there, right over More, stands Fold all,
  which becomes Open all; the menu stays, so that a second tap undoes the first: where only some parts were open it is Open again, and
  opens those. On a page without parts it is Fold photo. The page
  darkens, the menu and the places are one colour, More has become Close, and a tap beside it shuts it. A slide up that begins on More opens it too, with the finger.
- **A slide down puts the places away, a slide up brings them back,** on what plays or on the places, and they go with the finger.
  One slide is one step: up once more on what plays opens the player; down with the menu open shuts only that. 24 dp count, or less
  when it is quick. An arrow at the end of what plays does the same both ways. While the places are away 20 dp stay free under what
  plays, since a slide from the very edge is Android's; a touch Android takes for itself changes nothing here. They are back when the app is started anew, and when nothing plays.
- **What plays:** the cover, the song's name, below it the artist and where the sound comes from; pause, next, and the arrow. How far
  it is runs along the lower edge, without times. The cover and title open the player; the artist's name opens the artist. A slide
  sideways is the song before or after, always another one. An episode has its bin in the place of next.
- **A sheet** comes up from the bottom edge over everything, with a cross, for: what a held album, artist or playlist can do,
  what a song can do, the playlists to add to, the
  artists of one song, and a name to type. A slide down, a tap beside it or back shuts it. What is most likely is nearest the thumb.
  Where a low screen has no room for all of it, what a song can do stands two in a row.
- **The card of Undo** (chosen by him on 27 December 2026, over a red bar, after how Superhuman Mail does it): a small card at the
  thumb's edge of the screen, over the foot, in the foot's colour: what was done in a word or two, Undo, and an X (Dismiss). It
  comes in from the edge and is flicked off over it. It stands for ten seconds on every page, on Search over the keyboard, and in
  the player, where it is over the song's line while a list is open, else over the rows, on nothing that is pressed; a line in it
  runs out. It takes no room and nothing moves for it, but for one place: under a video, the picture and the names move up to
  make room for it over "Audio only". On a very low screen it can lie over part of the player's buttons. Closed, what was done
  stays done.
  - **Removals add up:** songs out of playlists and the queue, playlists, episodes, addons, downloads and what was taken out of the library.
    "2 removed", ten seconds from the last, and one Undo brings all of them back to where they were. Anything else done takes the
    card's place, and they stay done.
  - What cannot be taken back is said on the same card, without Undo and for six seconds; a failure has a red mark. This is
    also how export, import, restore and a wrong folder are answered, in a short line and one under it; Android's own bubble
    is used only when no screen of the app is there. A failure
    never takes a way back away: it is said once that has gone. Under a sheet its time runs only once the sheet is shut.
  - **One exception, the owner's wish (27 December 2026): taking something out of Recent on Search has no card and no Undo.**
- **There is always a picture:** where there is no cover, or it has not come yet, the sign of the kind stands in its place: a
  note for a song, a microphone for an episode, a disc for an album, the list's sign for a playlist. While an episode plays, a small microphone stands after the folder's name and in the player before "From …", with no word
  beside it. A screen reader says "podcast".
- An episode may be a video (MKV, MP4, WebM, MOV). Its picture plays in the cover's place in the player, as wide as the screen and in
  its own shape, and the screen stays on while it plays. In landscape, the picture takes the safe area in its own shape, with black
  around it and the bars away. Tap to show or hide the episode's name, its progress and times, play or pause, previous, next and the
  way out. They sit directly over the picture without a background or moving it, even when paused. Back leaves the player as before.
  On other pages, and with the screen off, its sound goes on. Music files that are videos are not taken into the music.
- While a video episode plays, the portrait player has "Audio only" with headphones, in words, under the episode's names. On, it has the line under it, the
  picture is not even decoded, the microphone stands in the cover's place and the sound goes on from where it was. It stays so for
  later videos until switched off. Songs and sound-only episodes have no such button.
- **No shape shows under a finger:** no circle or colour behind what is pressed, only the answer of a page's row — what is
  pressed dims a little, and nothing else changes. A song that is carried has a band.
- **A tap on a song plays it and the page stays,** in every list. The player opens only when it is asked for.
- **A song is its name with the artist right below it,** wherever one appears. The one that plays has three bars over its cover, or in
  the place of its number, and its name in the page's colour. The bars move while it sounds and come to rest when it pauses.
  An album's numbers stand 4 from the edge in a column of 16, the names at 30; three figures widen it. Mirrored in the left hand.
- **The line of progress** moves by itself with the song, at the player's speed, and stands while it is paused or waits. Frames are
  asked for no more than 30 a second for it and the bars, only as often as the line moves where it moves alone, and none when
  neither is seen.
- **An artist's name opens the artist's page wherever it stands:** in the player, on what plays, in the lists, on albums and under
  their covers. Back returns. Where there are several, a sheet offers them. In a list the rest of the row still plays the song.
  Where the page has to be looked for at a source and he goes on to something else meanwhile, it does not open over that.
- Each song has three dots beside it (48 dp wide, as tall as its row; "Options for" and its title to a screen reader), except
  what plays on top of Up next when it leads nowhere and what stands in Recent, where there is a cross instead. The dots bring up
  its sheet: to the artist, to the album, out of this playlist or the queue, Save, Add to list, Play next. Where more than one
  source is known to have the song, the sheet names them under it ("From this phone · YouTube Music") and has a "Play from …" for
  each of the others, for this once; a file of the phone takes the song's place in the queue. Holding a song opens
  nothing: it is for carrying it within a playlist or the queue. In the queue, and in a playlist while Order is on, each song also has
  a handle (two lines) at its end, which carries it at once.
- One sign, one meaning, one word: Save and Saved (a plus, a tick), Play next, Add to list, Shuffle, Repeat, Artist, Search, Library,
  Settings, Playlists, Remove (a minus), Rename (a pen), Delete (a bin), Lyrics, Up next.
- A wheel and a dial were tried and set aside (`build/design/thumb2/`), and so was the look of thin red lines the app had to 0.6.
- Back has a button of its own within reach on every page gone into, beside Android's swipe.
- A setting says which hand holds the phone (Settings, This phone); everything pressed mirrors then.
- Every sign has a spoken name for screen readers.
- Files are opened from Android's own file app; there is no page for them.

## App icon
A note whose head is a drop of blood, on Bloodypipe's water with its reflection.

## 1 Home
What was started last stands lowest, right over what plays, in a grid of eight cards, two across: a square picture flush at the
card's edge (a circle for an artist) and the name beside it, on two lines where it needs them. The second line begins with the
small sign of its kind, as in Search (album, artist, playlist, and the phone for what is on it), and goes on with the rest of a
long name, else the kind's word. Newest top left. A tap opens, a hold opens its sheet, with **Remove from
Home** among what can be done (the owner, 27 December). What is removed leaves Home only, stays where it was in Library's order, and stands on Home
again once he starts it; the card of Undo takes it back. Over the one that plays stand bars, and its name has the cover's colour, also after the app was closed or
Android made the screen anew; only while one of the songs it was started with plays. The eight before them are under
**Earlier**, folded, over the grid; the grid does not fold, and while it is in view it stays where it is, whatever comes or
opens over it. Scrolled further up, what is read stays where it is. A screen made anew finds the grid at the end again. Over
Earlier stand the catalogs of the addons that are on, one part each in the addons' order, with the addon's name beside the catalog's,
folded until they are opened.
- **Started** is what he began himself and then sounded: an album (from its page, with Play, Shuffle or a song), a playlist, an
  artist. A single song from Search or Tracks starts nothing. Podcasts never stand on Home. What 0.7 beta 3 and before wrote
  (every song's album and artist) loads and stands as started.
- **Nothing reorders while Home is looked at;** what was started meanwhile stands first when it is come to again.
- **Play or Shuffle** from the sheet of a card, a cover or a row plays an album or a playlist, an artist his songs on the phone, else his top songs. A source's album is fetched
  whole, also where some of its songs are saved. What has to be fetched first leaves what plays alone until it comes, with Search's
  pulsing line at the foot of that cover; choosing another song meanwhile takes it back. If it does not come, "Could not play …"
  and nothing else starts.
- **A catalog** is asked when Home is shown, two of them at a time, and kept until the app closes. Albums, artists and playlists are a
  sideways row, three across; songs are a list, five and then Show more, and a tap plays on into the rest of that catalog only. It gives 100 at a
  time; the next are asked at the row's end. One with nothing in it is not there. One that did not come says "not reached", and in it
  Try again.
- Before anything was played it says so, with a button for the music folder, where none is chosen, and one for Search.

## 2 Search
**What is one thing stands once** (here, in Library and on Home; an artist spelled two ways is one, under the phone's
spelling), the phone's copy where there is one: the same recording, record (not its deluxe edition, its
single, a live or remixed take) or artist, from whatever source; two of one name at one source stay two, and each keeps its
row beside a third of the name. Where in doubt, two: two numbers of one record; songs under 90 s unless their lengths are within
2 s; a song without a length where songs of its name have different lengths; anything by "Unknown Artist" or "Various Artists";
names of nothing but signs that differ. A saved album of the name of one on the phone stands for it where every file of that
record is on its page, in its track's place, with Saved there to take it out. It has the phone sign in Library, Home, Search
and Recent; held, it plays and queues only those files, even if other songs from the album were saved online. Where a file
would not be there, both stand. On an artist's page two records of one name stay separate where their years differ or only one is dated.
Tracks, Saved songs and Recent show one row for it too. It reads Saved while any copy is saved, and taking it out takes every
saved copy, which one Undo returns. An album's own page keeps every file. An artist's page has each popular song and each album once; a deluxe edition is its
own album. A record there is the phone's only where the titles are the same edition.
Searches one's own music and online at once. The field stands at the bottom, right above the keyboard, and what was found
stands on it in **one list**, read from the field up: no parts, no headings, nothing folds, no sideways row, nothing large.
- **Every kind has the same row:** a small cover (a circle for an artist), the name, and under it a small sign of the kind
  (artist, album, song, playlist), the phone sign where it is on the phone, and whose it is, or the kind's word where that is not
  known. A song has its dots; the others nothing at the end.
- **A tap** plays a song alone and opens the rest. **Held,** an album, an artist or a playlist has its sheet; played from
  there it stands first in Recent.
- **The best is nearest the thumb,** whatever its kind: the names that fit best first, one's own before others where they fit as
  well, and then each kind's best in turn. The best of each kind is among the eight rows nearest the field.
- **All that was found is there.** Scrolled to its far end, the sources are asked once for further songs; they come beyond what
  stands, not in between.
- **Nothing jumps under a finger:** an answer that comes while it is down waits until it is up, and where the rows nearest the
  field then moved, they take no press for a moment.
- One's own is there at once; a line under the field pulses while the rest is fetched. With the keyboard up only the field is left
  of the foot. When no source answered, that is said over the best of one's own.
- **Recent** (the owner's decision of 27 December 2026, with Spotify as the guide): before anything is typed, under the small word
  "Recent", the albums, artists and playlists opened from search and the songs played from its results, in the same rows. The
  newest is nearest the thumb, right over the field. A tap opens one, a song plays alone; held, the others have their sheet. Opened or played
  again it moves to the front, never standing twice. It does not fold.
  - **A cross** at the thumb's end of each row (48 dp; "Remove NAME from Recent") takes it out at once, for good: no card, no
    Undo, no question. The keyboard stays as it was. For a moment after the rows moved they take no press, so that a second quick
    one does not hit the neighbour.
  - Eight are kept, or as many as stand over the keyboard without scrolling where that is more, twelve at the most.
  - A song that nothing on can play or whose file is gone, and a phone's album whose files are gone, is not shown; it comes back
    with its source or file.
However the keyboard is put away (Back, Android's own slide, Enter, the first scroll, a tap on anything but the field and the
crosses of Recent), one stays on Search, with words typed or without: the field stays over what plays and the places, with its
hint or the words and Clear. Over it
stand the page's name and what was found, the best match right above the field; before anything is typed, Recent.
A tap on the field, or on Search below, brings the keyboard; Back with it put away leaves Search.

## 3 Artist
The photo from edge to edge with the name on its end and how many records there are, and under it **one part at a time**, chosen in the
row over the page's actions: Yours, Popular, Albums (newest first, with their years), Singles (smaller), Similar (as circles). A part he
has nothing for is not there. It begins with Popular.
- Similar are asked of Deezer for one's own artists too, once it is sure which one of the name he is. When they could not be fetched the
  part stays and says so, with a button to try again.
- **Everything of the artist, not only one's own:** Popular are his top songs, one's own copy in the place of the same one, marked.
  Yours are all songs one has, eight of them until the rest is asked for, and under them the albums one has. A record one has songs
  of opens from one's own tile.
- Play, Shuffle, Play next and Add to list are for the popular songs, and wait until these are there; but on Yours for those.
- A tap or hold on an artist whose name is all that is known can find an exact name at an enabled addon that searches and
  opens artists. An answer with no match does not stop another source from answering.
- **What nothing that is on can play is not offered** (27 December 2026). A song from a catalogue (Deezer) is played by YouTube
  Music, TorBox, or an addon that finds a song by its ISRC or names. With none of these on, its songs and records are not there,
  here, on albums and in a catalog on Home; those like him stay only where one has songs of theirs; an artist with nothing left
  says so. A song already in a playlist or saved stays.
- While the rest is fetched its places breathe. When it could not be had only Yours is there, and under it that is said, with a button
  to try again.

## 4 Album
The cover, under it the title and the artist, and in one line what it is, its year, how many songs and how long ("Album · 2008 ·
10 songs · 43 min"). Then the parts: Songs, with number, phone sign and length (a tap plays from there); About, folded: the day it came
out, genre, label, and a few words about it with who wrote them; and More by its artist, folded, what is known of him already. What is
not known is left out, never shown as empty; the page never waits or jumps for it.
- **The whole album, wherever it is opened from:** all its tracks in their order, with numbers and artists. One's own copy takes
  its track's place and keeps the phone sign; the others play, queue and go into playlists like a search result. The line
  under the title counts the whole album, and Play next and Add to list take all that is shown.
- One's own songs are there at once, a pulsing row under them while the rest is fetched; the song at the top of the screen
  stays where it is. Without a connection, or when no album by that artist and of that title has all of them, only one's own
  show: never another artist's or edition's songs as theirs. What was fetched is kept until the app closes.

## Podcasts
From a folder of their own, chosen in Settings or on the page itself; the music never shows them. Podcasts is a filter of Library, there before
a folder is chosen too. The page is the folder as it is ordered on the phone: a directory's directories, then its files, by name. Each
directory is a part that opens in its place, further in than the one it is in; folded until it is opened. The number beside it is of
all episodes below it. Empty directories stay, with 0; hidden ones are not shown. A tap plays that one episode from where it was left; at its end it stops, and no other starts. Under each name what is left, with
a thin line; "Heard" at the end. The place is kept all the time, also when the phone kills the app.
A bin stands where songs have their dots, on what plays and in the player: one press deletes the file from the phone, once the card of
Undo is gone: after its ten seconds, or ten seconds from the press where it was closed before. Deleting the one that plays stops it, and nothing else starts. Nothing is ever deleted by itself, and directories never.

## 5 Library
**One list** of everything: the playlists, albums, artists, the podcasts' top folders and the chosen folder's own episodes, one row
each, with a small cover (a circle for an artist), the name, and under it what it is and by whom ("Album · Massive Attack",
"Playlist · 9 songs", "Podcast · 4 episodes"; the phone sign before what is on the phone). A playlist saved at a source stands with
one's own, its row saying by whom. **The saved songs stand first;** a tap opens them as a page.
Over the one that plays stand bars, in the list as in the covers, an episode too. A tap opens, a hold brings up its sheet;
Play on a folder of episodes plays the one last heard part of, else the first not heard, of all below it.
- **Filters** lie on the foot: Playlists, Albums, Artists, Podcasts, Tracks, Downloads. Each chip hugs its word, taller than
  a button and tightly padded, and the rows are cut where the next chip would not fit: one row where they all have room,
  two tight ones on a narrow screen, one spacing over the first row, between the two and under the last. One shows only its kind and the cross that takes
  it out; tapped again, or Back, it lets go. Under Podcasts the folder stands
  as it is on the phone, its folders opening in place. Downloads lives only in these filters, not above the list or covers.
- **One button** at the thumb's end of the filter strip brings up a sheet: Lately played (what was started last first, then what was added
  last), Lately added, By name; as a list or as covers, three across; and, lowest, New playlist. It stands only over the lists it
  can order. The order and the way of showing
  are kept, and the one chosen is ticked. **Nothing reorders while Library is looked at;** what was started meanwhile stands first
  when it is come to again. A saved album or artist is added the day it is saved; what was saved before that was written down
  stands after what the last month added, the last saved first; a playlist without a date too. By name, Ё is Е.
- **A podcast's top folder** counts as started when an episode in it sounds, and rises in Lately played. It is added on the
  date of its newest file, as an episode of its own list is on its file's; without a date they stand where other undated
  things do.
- Where there is nothing, the page says why, with a button to choose the folder and one for a new playlist.
The **Tracks** filter shows songs in parts by when they came: Saved, Added this week, Earlier this month, Before that. What was
saved last comes first, the phone's songs go by name. Where all came at one time there are no parts.

## 6 One playlist
Like an album: four of its covers with name, number of songs and length, then the songs with covers. Saved songs and a
download have the same head.
A song's own sheet also has Remove; held and moved, it changes place, and Order behind More gives all of them handles for it.
- Add to list, anywhere, brings up one's playlists in a sheet, the newest nearest the thumb and New playlist under it; a tap adds.
  Where the list has the song already from another source, its row says "Already there · press again to add", and a second tap
  adds it.
- A song that is no longer to be found stays in its playlist, faint, and is passed over.
- More on a playlist has Export M3U. Android asks where to save the selected playlist as an extended UTF-8 M3U file.
  It includes track names and known lengths; it does not copy audio or expose private stream addresses.
- **Asked by itself** for an online song: TorBox (with a key), then the song's own source. YouTube by the song's names, addons
  that find it, and another source's copy are asked only at a press. A song from a catalogue (Deezer) has no source of its own:
  there the first that has it plays, and the player names it. A TorBox file that will not play gives way to the song's own
  source by itself, as that is the order. A failed or timed-out connection stops playback without passing over TorBox on retry.
- A song that will not play stops there: no other is started or asked for, and the card says "Could not play …". Play tries the
  same song again. Where there is another way to it the card has **Play from** and the source's name, one press, and stands ten
  seconds; if that does not play either, it offers the next.
- A name is typed in a sheet, just above the keyboard, in the search's own flat field.
- What was done stands on the card of Undo for ten seconds. Removing downloaded audio asks first, whether it stays saved or is
  taken out of the saved music as well. The same card of Undo still follows the removal.

### Downloads
- A song's menu and More on an album or playlist offer **Download**. Library → Downloads groups transfers under **Active** (downloading, queued, or waiting for Wi-Fi or a connection), **Needs attention** (failed, paused, or cancelled), and **Downloaded**. Empty sections are left out. Each row shows the kind and a cover when known — the kind's sign before its word, as in every list — plus progress, size, or a short reason and the affected song where known. Tap the row to open the songs even with the source off. Only completed files appear as playable there.
- **There are two states and no third** (28 December): an album, a playlist or a song from elsewhere is saved, or saved and downloaded. **Downloading marks it saved at once**, and what was downloaded before this was written stands saved after an upgrade. A playlist saved at a source stands in Library with one's own, opening its page at the source. **Remove** leaves it saved; the phone sign in Library marks what is downloaded.
- Taking a downloaded one out of the saved music still asks first: **Take out** removes its download too; **Keep saved** changes nothing.
  The same ask stands before deleting one's own playlist that is downloaded. Undo puts back both what was saved and its downloaded files, without fetching again.
- The same status and **Try again** stay under the album or playlist name. The Downloads rows put **Retry**, **Cancel**, and **Remove**
  at the thumb's side when available, mirrored with **Left hand**. **Cancel** stops the queue for that item and keeps what finished.
  **Remove** is available without cancelling first when an item is waiting, paused, or failed. It asks **Remove download** or **Keep download**.
  On removal its detail returns to the list and the standard Undo restores it. When the card expires or is dismissed, only files
  not shared by another download are deleted. Neither Cancel nor Remove takes a song or playlist out of the saved music.
  A downloaded local playlist follows edits to its songs.
- Already-local files are not copied. Downloads use the same source order as playback, but a source or transfer error stops the item rather than trying another source for it. The first complete copy is used without asking a source; an explicit **Play from** still uses the pressed source. Changing source settings stops pending downloads until **Try again** is pressed. After interruption, completed songs stay and an unfinished song starts over; no partial file is played. Space is checked before writing and during transfers.

## 7 Now playing
Over the whole screen, without the foot of the other pages. The cover, the song and artist under it, then where its sound comes from
("From" the folder's name, YouTube Music, TorBox or the addon's name: the one that gave it, not the one it was found at), with Add to
list and Save beside them (Save only where a song can be saved). Then two rows: Lyrics with the line being sung ("show them all" where
the words have no times), and Up next with the song that comes. Each opens where it stands: the cover shrinks and comes to stand small
before the names, the row grows in its place, and nothing else moves. One is open at a time. Below them the song's line, to move in the song, with the times; Shuffle, previous, pause, next, Repeat
(all, then one with its own sign, then off), those that are on white with a short thick line in the cover's colour under them; and last the way
out, Speakers and three dots: to the artist, to the album. An episode has neither the two rows nor
Shuffle and Repeat, and no dots; nor has a song that leads nowhere. On a screen lower than 512 dp the buttons are lower, and where it
is 488 dp wide they stand in one row.
- With **Show track details** on, the expanded player adds one line under the source, for example
  “FLAC · Lossless · 16-bit / 44.1 kHz · Stereo”. It describes the audio being played. Lossless describes its encoding,
  not where the recording came from. Facts that are not known are left out, and if none are known there is no line.
  The usual padding goes below the details line only while it is shown. On a short screen the line gives way before
  the picture, Lyrics or Up next.
  It is not shown in what plays, song lists, open Lyrics or Up next, or the minimal landscape video overlay.
- **Speakers** and **Sleep timer** open the same sliding sheet as the other choices. Each uses the standard inset Close key.
  **Choose audio output** in Speakers hands off to Android's device picker.
- **Sleep timer** stands beside Speakers for songs and episodes, with time left or “At end” in the row while it is on.
  Tap it for one list: 5, 10, 15, 30, 45 or 60 minutes, End of current item, or cancel. The list scrolls on a short screen.
  Minutes keep counting while paused and across songs. The end choice stays through a pause or seek within the item and goes away if it is skipped
  or replaced. When the timer fires it pauses without clearing the queue. Landscape video keeps its own controls.
- The player comes up from the bottom edge and goes back down, over the page it was opened from, in a third of a second,
  however it is opened or shut. A slide up on what plays brings it with the finger, and a slide down on the cover, the names
  or the rows takes it; let go, it goes on or back. The cover goes with the finger sideways, to the song before or after.
- **The queue stays** when the app ends or the phone restarts (27 December 2026): the songs, the one that plays and where in it,
  their mixed order and repeat. It stands paused there, in the player and in Android's media controls, and never starts to
  sound by itself. Play on a headset, a car or in the controls goes on from there, also with the app not running; only Android's
  own "Force stop" keeps it silent until the app is opened. A song from a source is asked for only when Play is pressed, of the
  sources that are on by then. Songs that have gone from the phone meanwhile leave the queue, the rest stays.
- On Android 13 and later, Bloodbeat asks once for notifications. Saying no does not stop playback. Removing Bloodbeat
  from Recents does not cut short Android's media controls during the pause window. After that, Android decides where
  to show the saved controls; they are not pinned to the lock screen.
- Previous goes to the start of the song, or to the song before within its first three seconds. A slide always changes song.
- Shuffle mixes what comes after the song that plays. With Repeat All every other song comes again, so it mixes all of them,
  the played ones too (27 December 2026): the one playing goes to the top of Up next and all that come are under it. Repeat All
  switched on while shuffled puts the played ones, mixed, after what was coming; switched off, nothing moves.
- Shuffle off puts the queue back in its order, the same song playing.
- Nothing jumps to its place: shuffled, the songs of Up next glide there, and a carried song stays under the finger while
  the others make room for it, in Up next and in a playlist.
- **Up next** has Continue, Add to list (all of it) and Clear (keeps what plays), then what plays and what comes, from the top. A tap
  plays from there. A song's sheet also has Remove, and Play next moves it to the front; by its handle, or held and moved, it changes
  place. The row again, the small cover or back returns to the cover.
- After the last song the music stops, and next is faint there. That is the default. With Continue on (its own sign, a
  lying eight) similar songs are added after the last one and it plays on; next is not faint. Repeat goes before Continue.
  Continue and the row in Settings are one setting.

## 8 Settings
One page of rows in two parts, This phone folded; each with its sign, no pages behind it; a tap anywhere on a row changes it.
- Music from: Music folder, YouTube Music, TorBox (asks for its key), then addons, each on or off; Add an addon takes an
  address. A held one can be removed, with Undo. The separate Podcast folder needs write access for episode deletion.
- The TorBox key and addon settings are encrypted on this device. If they cannot be opened, the app says so; the library
  and queue still load. Going back to 0.7 after migration means entering the key and addon addresses again.
- **The app never looks for music on the phone.** It has none until a folder is chosen, in Android's own list of folders,
  and sees nothing outside it. A part of the library with nothing in it has a button for it.
- **A folder that is gone or cannot be read says so** (27 December 2026): Library and its Tracks filter say "Cannot read …" with "Choose
  it again" over what was read last, Podcasts in place of its episodes, Settings in the folder's row. Nothing kept is thrown
  away, and it all works again once the folder can be read. A folder that is only slow is not gone.
- This phone: Similar songs after the queue (off by default: the music stops; the same setting as Continue in the queue), Lyrics
  for all songs (off by default), Download on Wi-Fi only (on by default), Show track details (off by default, changes
  the full player at once), and Left hand (off: the right hand). Not built:
  Computer (when the library last synced; a tap syncs).
- Below This phone, Export backup and Restore backup use Android's file picker. The JSON file holds local and saved source
  playlists, saved songs, albums and artists, Recent and listening history, and portable settings. It leaves out cover and
  stream addresses, the playing queue, offline downloads and their Wi-Fi setting, keys, addon addresses and folder permissions.
  Earlier Bloodbeat backups still restore, with Show track details off if not included. A backup with Show track details on
  needs a version that recognises that preference. Music that was downloaded on the old device comes back saved, without its audio.
  Downloads and their saved items already on this phone stay, as do keys, addons and grants. On a new device, download music
  again and set up sources and folders. Restore checks the file before asking to replace the backed-up parts of the library and settings.
- Import M3U below the backup actions also uses Android's file picker. Each file becomes a new playlist named after the file.
  It matches only known tracks, without asking sources or reading any of the paths listed in the file. Unmatched entries stay
  in order, marked Unmatched, and do not play. Undo removes the imported playlist.
- Under Similar songs after the queue the line says what is so: that similar songs go on, or that the music stops.
- **Left hand** mirrors the screen at once, for every page, and stays so: the page's actions, what plays, the places and More, the
  player's buttons, the sheets, the dots, crosses of Recent and handles with covers on the other side of the names, settings' switches (their signs stay before the words), and the card
  of Undo, which then comes from the left edge and is flicked off over it. Words stay left-aligned. What means a way keeps it:
  previous and next, the song's line and how far a song or episode is, the slide that changes the song, the player's cover going
  with it, Earlier and Later, rows of covers that go sideways (and the covers in a grid, newest first).

## 9 Lyrics
Lyrics are neither asked for nor shown unless enabled. The switch at the thumb's end of the player's Lyrics row is for this
song only: it resets when the song changes or the screen is made anew. The saved **Lyrics for all songs** switch in Settings
enables them for the current song at once and replaces the player's switch until it is turned off. Episodes never have lyrics.
The player's row Lyrics opens all of them, large, the line being sung in the cover's colour and kept in the same place as the song
goes. The row again, the small cover or back returns to the cover.
- A tap on a line plays from there, a paused song too. Scrolling by hand stops the following; it goes on four seconds after
  the last touch, or when the song plays again.
- Earlier and Later over them move the words half a second against the song, remembered for that song. They do not change sides with
  the hand.
- From lrclib.net (free, no account; it is told the song and artist), the version nearest in length, line by line, kept
  with the song. Words without times are shown to read; for a song without words the row says so.
- The screen stays on while they are open.
