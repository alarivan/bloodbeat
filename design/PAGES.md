# Bloodbeat, page by page

Decided with the owner. `prototype.html` is every page to try in a browser; it needs the covers in `build/design/covers/`
(so it is served from `build/design/fold/`), which are real ones and not kept here.

## Everywhere
- Bloodypipe's look: near-black `#0A0A0A`, thin red lines `#E8304F`, light type.
- Icons, drawn as thin lines (`core/icons.blood`). In the menu behind the arrow each has a small label under it, as in
  Bloodypipe; the buttons at the foot have none. No other words but names of music.
- **Every button is within the thumb's reach, on every page:** in the lowest third of the screen, nothing to press at the
  top. A page that does not fill the screen stands on the foot, not under the status bar. Each target is at least 48 dp.
- Shape says the kind: a square is an album, a circle an artist, a stack a playlist.
- **The foot is Bloodypipe's,** the same on every page (tried in `build/design/fold/`): a thin line for the song, under it
  the song and artist (while it is open: the times) with a small arrow between them, then back, pause, next, and the cover
  of what plays, which opens it. The arrow, tapped or pulled, folds the rest up from behind the line as one piece (320 ms
  up, 220 ms down): the page's parts, then what can be done with it, then home, search, library, settings.
- What is chosen in the menu (a part of the library, a section of an artist) or switched on (Shuffle, Repeat, Continue) has
  a short red line under it. Its word keeps the colour of the others: red words are for the song that plays.
- **A tap on a song plays it and the page stays,** in every list. The player opens only when it is asked for, by the cover
  at the foot.
- Each song has three dots beside it (48 dp wide, as tall as its row; "Options for" and its title to a screen reader). They
  dim the others and fold up what can be done with it: keep, play next, add to a playlist, download, go to the artist. Other
  dots change to their song, the same ones shut it. Holding a song opens nothing: it is for carrying it within a playlist.
- One sign, one meaning, one word: Save and Saved (a plus, a tick), Play next, Add to list (a stack with a plus), Download,
  Shuffle, Repeat, Artist, Queue (lines), Home, Search, Library, Settings, Playlists (a stack), Remove (a minus), Rename, Delete (a bin); an artist's Songs, Albums, Singles,
  Similar.
- A wheel and a dial were tried and set aside (`build/design/thumb2/`).
- Back has a button of its own within reach, beside Android's swipe.
- A setting says which hand holds the phone; everything mirrors.
- Every icon has a spoken name for screen readers.
- The queue is part of Now playing. Files are opened from Android's own file app; there is no page for them.

## App icon
A note whose head is a drop of blood, on Bloodypipe's water with its reflection.

## 1 Home
What was played last, newest first: a row of albums, a row of artists, and lowest a row of playlists,
each scrolling sideways.
Names under the covers. A tap opens, a hold plays at once.

## 2 Search
Searches one's own music and online at once. The field stands at the bottom, right above the keyboard, and the results
grow upwards from it: the best match nearest the thumb (an artist, large, with play), then a row of albums, then songs.
A small phone sign marks songs stored on the phone.
One's own is there at once; the field's line pulses while the rest is fetched. With the keyboard up the foot steps aside.
Before anything is typed: what was opened from search lately, as covers.
A tap on a song plays it alone; play by the artist plays the songs found. A song's menu comes up under the field, which
rises: the keyboard stays, and the page moves only if the song would be covered.

## 3 Artist
The photo and name, then songs, albums newest first, singles smaller, and similar artists as circles.

## 4 Album
The cover across the top with the title, artist and year on it, then the songs with number, phone sign and length; the
one playing is red. A tap plays from there. Behind the arrow: Save, Play next, Add to list, Download, Artist.

## 5 Library
Four parts: Playlists, Albums, Artists, Songs, the first when it opens. Here the menu's first row always stands out above
the line, so a part is one tap. Covers in threes, standing on the foot, the latest nearest the thumb; New is an empty
stack in the thumb's corner. A phone sign by the name: the whole playlist is on the phone.

## 6 One playlist
Like an album: four of its covers across the top with name, number of songs and length, then the songs with covers.
Behind the arrow: Shuffle, Play next, Download, Rename, Delete. A song's own menu also has Remove; held and moved, it
changes place.
- Add to list, anywhere, turns the menu into one's playlists, as the library has them but smaller; a tap adds.
- A song that is no longer to be found stays in its playlist, faint, and is passed over.
- A name is typed in the menu's place, just above the keyboard.
- Nothing asks "are you sure": what was done stands where the song's name is for six seconds, with Undo.

## 7 Now playing
The cover from edge to edge, the song and artist under it, then where its sound comes from ("From" the folder's name,
YouTube Music, TorBox or the addon's name: the one that gave it, not the one it was found at), and the line being sung with
the next one. At the foot: back, previous, pause, next, queue. Previous and
next stand on the same sides for both hands, on every page.
- The cover goes with the finger sideways, to the song before or after.
- Previous goes to the start of the song, or to the song before within its first three seconds. A swipe always changes song.
- Behind the arrow: Save, Add to list, Download, Artist, Shuffle, Repeat (all, then one, then off). Shuffle off puts the
  queue back in its order.
- The queue is the same page further down: Queue or a pull upwards brings it, Queue or back leaves it. What plays is on
  top in red, then what comes; few songs stand on the foot. A tap plays from there. A song's menu also has Remove, and
  Play next moves it to the front; held and moved, it changes place.
- With the queue open the arrow is about the queue: Shuffle, Repeat, Continue, Add to list (all of it), Clear (keeps what
  plays).
- After the last song the music stops, and next is faint there. That is the default. With Continue on (its own sign, a
  lying eight) similar songs are added after the last one and it plays on; next is not faint. Repeat goes before Continue.
  Continue and the row in Settings are one setting.

## 8 Settings
One page of rows standing on the foot, no pages behind it; a tap anywhere on a row changes it.
- Music from: Music folder, YouTube Music, TorBox (asks for its key), then addons, each on or off; Add an addon takes an
  address. A held one can be removed, with Undo.
- **The app never looks for music on the phone.** It has none until a folder is chosen, in Android's own list of folders,
  and sees nothing outside it. A part of the library with nothing in it says "Choose your music folder"; a tap opens the list.
- This phone: Computer (when the library last synced; a tap syncs), Download on Wi-Fi only (on), Similar songs after the
  queue (off by default: the music stops; the same setting as Continue in the queue), Left hand (mirrors at once).

## 9 Lyrics
A tap on the line being sung in the player opens all of them, large, the line being sung in red and kept in the same place
as the song goes. The song on top, or back, returns to the player.
- A tap on a line plays from there. Scrolling by hand stops the following; it goes on four seconds after the last touch.
- Behind the arrow: Earlier and Later move the words half a second against the song, remembered for that song. They do not
  change sides with the hand.
- From lrclib.net (free, no account; it is told the song and artist), the version nearest in length, line by line, kept
  with the song. Words without times are shown to read; a song without words shows nothing.
- The screen stays on while they are open.
