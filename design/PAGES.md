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
- **The bar of Undo:** what can be taken back is said in a band of its own over the foot, filled and bordered in the accent: what
  was done and to what ("Deleted …", "Plays next: …"), a large Undo, and an X (Dismiss). It stands for ten seconds on every page
  that has the foot, and on Search over the keyboard. It takes its own room, so it covers nothing and nothing below it moves.
  Dismiss only puts it away: what was done stays done. What cannot be taken back is said beside the arrow, without a bar.
- **The foot,** from its top: the bar of Undo when there is one; the arrow, with the held song beside it; the card of what plays, and
  right under it a thin line for how far it is, without times; back (or search), pause, next, and the queue in the corner. The
  player, the queue and the lyrics have the song's line on top instead, to move in the song, and the times beside the arrow. On
  the bottom row, Playlists, Albums, Artists, Songs and Podcasts when available, are one tap away, with the line under the
  open part only in the library. Pause
  stands in the same place everywhere. In the player, the queue and the lyrics there is no card.
- **The player and the library's parts are two areas:** a grey border from edge to edge between them, never in the accent, so that
  it is not taken for the song's line, with room on both sides. The parts stand clear of Android's bar, and the line under the
  open one is as far from its word as the word from its sign. The queue's line is right under its button, above the border. On
  a screen lower than 512 dp only the Library has the parts.
- **The card,** as Spotify's: the cover, the song's name, below it the artist and where the sound comes from, and at the right
  Add to list and the speakers (Android's own choice of them). The cover and title open the player; the artist's name opens the artist.
- **There is always a picture:** where a song has no cover, or it has not come yet, a grey note stands in its place, a
  microphone for an episode.
- While an episode plays, a small soft-grey microphone stands on the card after the folder's name and in the full player before
  "From …", with no word beside it, cover or none. A screen reader says "podcast". A song has none.
- An episode may be a video (MKV, MP4, WebM, MOV). Its picture plays in the cover's place on the full player, whole and in
  its own shape, and the screen stays on while it plays. It steps aside for the menu; on other pages, and with the screen
  off, its sound goes on. Music files that are videos are not taken into the music.
- While a video episode plays, the full player has "Audio only" with headphones, in words, under the episode's names. On, it
  has the short line under it, the picture is not even decoded, the microphone stands in the cover's place and the sound goes
  on from where it was. It stays so for later videos until switched off. Songs and sound-only episodes have no such button.
- The arrow, tapped or pulled, folds the menu up from above the card as one piece (320 ms up, 220 ms down), as Bloodypipe's:
  what can be done with the page, then search and settings.
- What is chosen in the menu (a part of the library, a section of an artist) or switched on (Shuffle, Repeat, Continue) has
  a short red line under it. Its word keeps the colour of the others: red words are for the song that plays.
- One colour beside the greys, blood red until the owner chooses another in Settings: Amber, Green, Blue, Violet, Pink. Signs,
  lines, switches, what plays and the words being sung are in it (`core/colour.blood`); where these pages say red, it is meant.
  The app's icon stays as it is.
- **Nothing shows under a finger:** no circle, shape or colour behind an arrow, a button or a row while it is pressed or
  after. Only the song whose menu is open, or that is carried, has a dark band.
- **A tap on a song plays it and the page stays,** in every list. The player opens only when it is asked for, by the cover
  at the foot.
- **A song is its name with the artist right below it,** wherever one appears: the lists, albums, the queue, the card.
- **An artist's name opens the artist's page wherever it stands:** in the player, on the card, in the lists, on albums and under
  their covers. Back returns. Where there are several, the menu's place offers them as circles, as it offers playlists for Add
  to list. In a list the rest of the row still plays the song.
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
Putting the keyboard away closes Search too. The keyboard's Enter only makes room for the results; so does coming back from one.
A tap on a song plays it alone; play by the artist plays the songs found. A song's menu comes up under the field, which
rises: the keyboard stays, and the page moves only if the song would be covered.

## 3 Artist
The photo and name, then songs, albums newest first, singles smaller, and similar artists as circles.
- **Everything of the artist, not only one's own:** one's own songs first, marked, then the top songs; then all the albums,
  and all singles and EPs. A record one has songs of opens from one's own tile.
- One's own are there at once and do not move; the rest comes under them.

## 4 Album
The cover across the top with the title and artist on it, and in one line under them what it is, its year, how many songs and how
long ("Album · 2008 · 10 songs · 43 min"). Then the songs with number, phone sign and length; the one playing is in the accent. A
tap plays from there. Below the last song, what else is known: the day it came out, genre, label, and a few words about it with
who wrote them. What is not known is left out, never shown as empty; the page never waits or jumps for it.
- **The whole album, wherever it is opened from:** all its tracks in their order, with numbers and artists. One's own copy takes
  its track's place and keeps the phone sign; the others play, queue and go into playlists like a search result. The line
  under the title counts the whole album, and Play next and Add to list take all that is shown.
- One's own songs are there at once, a pulsing row under them while the rest is fetched; the song at the top of the screen
  stays where it is. Without a connection, or when no album by that artist and of that title has all of them, only one's own
  show: never another artist's or edition's songs as theirs. What was fetched is kept until the app closes.

Behind the arrow: Save, Play next, Add to list, Download, Artist.

## Podcasts
From a folder of their own, chosen in Settings; the music never shows them. Once it holds an episode or a directory, Podcasts
stands with the library's parts at the bottom. The page is the folder as it is ordered on the phone: a directory's directories,
then its files, by name. Empty directories stay, as "0 episodes"; hidden ones are not shown. A tap plays that one episode from where it was left; at its end it stops, and no other starts. Under each name what is left, with
a thin line; "Heard" at the end. The place is kept all the time, also when the phone kills the app.
A bin stands where songs have their dots, and on the card: one press deletes the file from the phone, once the ten seconds of Undo
are over (Dismiss does not save it). Deleting the one that plays stops it, and nothing else starts. Nothing is ever deleted by itself, and directories never.

## 5 Library
Four parts: Playlists, Albums, Artists, Songs, the first when it opens; they stand at the bottom of every page. Covers in
threes, standing on the foot, the latest nearest the thumb; New is an empty
stack in the thumb's corner. A phone sign by the name: the whole playlist is on the phone.

## 6 One playlist
Like an album: four of its covers across the top with name, number of songs and length, then the songs with covers.
Behind the arrow: Shuffle, Play next, Download, Rename, Delete. A song's own menu also has Remove; held and moved, it
changes place.
- Add to list, anywhere, turns the menu into one's playlists, as the library has them but smaller; a tap adds.
- A song that is no longer to be found stays in its playlist, faint, and is passed over.
- A song that will not play stops there: no other is started or asked for, and the bar says "Could not play …", with only its
  close. Play tries the same song again.
- A name is typed in the menu's place, just above the keyboard.
- Nothing asks "are you sure": what was done stands in the bar of Undo for ten seconds.

## 7 Now playing
The cover from edge to edge, the song and artist under it, then where its sound comes from ("From" the folder's name,
YouTube Music, TorBox or the addon's name: the one that gave it, not the one it was found at), and the line being sung with
the next one. Right over the foot, Shuffle on the left and Repeat on the right (all, then one with its own sign, then off), each
with the short line under it while on; an episode has neither. At the foot: back, previous, pause, next, queue. Previous and
next stand on the same sides for both hands, on every page.
- The cover goes with the finger sideways, to the song before or after.
- Previous goes to the start of the song, or to the song before within its first three seconds. A swipe always changes song.
- Behind the arrow: Save, Add to list, Download, Artist. Shuffle off puts the queue back in its order.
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
  address. A held one can be removed, with Undo. The separate Podcast folder needs write access for episode deletion.
- **The app never looks for music on the phone.** It has none until a folder is chosen, in Android's own list of folders,
  and sees nothing outside it. A part of the library with nothing in it says "Choose your music folder"; a tap opens the list.
- This phone: Computer (when the library last synced; a tap syncs), Download on Wi-Fi only (on), Similar songs after the
  queue (off by default: the music stops; the same setting as Continue in the queue), Left hand (mirrors at once), Colour (six
  dots, each 48 dp to tap; the chosen one has a ring and a tick, and it changes at once).

## 9 Lyrics
A tap on the line being sung in the player opens all of them, large, the line being sung in red and kept in the same place
as the song goes. The song on top, or back, returns to the player.
- A tap on a line plays from there, a paused song too. Scrolling by hand stops the following; it goes on four seconds after
  the last touch, or when the song plays again.
- Behind the arrow: Earlier and Later move the words half a second against the song, remembered for that song. They do not
  change sides with the hand.
- From lrclib.net (free, no account; it is told the song and artist), the version nearest in length, line by line, kept
  with the song. Words without times are shown to read; a song without words shows nothing.
- The screen stays on while they are open.
