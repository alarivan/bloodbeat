# Where the music comes from

One contract for all: a source gives `Track`s (`core/library.blood`), whose ids name the source (`phone:12`), with the ISRC
where it is known, so that the same song is found at another source. Playlists keep the ISRC, title, artist, album and
length beside the id. A cover is an address, on the phone or the web.

## In the app
- The music in the one folder the owner chose (`Music.java`, by Android's folder access; not MediaStore, which has every sound
  on the phone). What the files say of themselves is kept, so that only a changed file is opened again.
- **YouTube Music** (`youtube.blood`): search, albums, artists, playlists, streams, and finding a song known from elsewhere.
  It is asked as its website: a request with Android's own name gets a page without the songs' lengths. Also songs like one song
  (its radio), for the queue's end, and the few words an album's page has about it.
- **Eclipse addons** (`eclipse.blood`), all of the protocol: manifest, search, stream, album, artist, playlist, resolve-isrc,
  resolve and catalog. An addon is added by its address in Settings. Playlists play in the app from a practice addon written
  after the documentation; resolve-isrc, resolve and catalog were only seen in the documentation, the rest at a real addon.
  Home shows the catalogs; no real addon with one was seen. HLS and DASH streams do not play.
- **TorBox** (`torbox.blood`): plays what is in the owner's account. It has no search any more, so it finds nothing new by
  itself; where torrents would come from is not decided. Only the refusal of a wrong key was seen live: no key yet. It is
  asked first for every online song, for at most six seconds; its list of files is remembered for five minutes.
- **LRCLIB** (`lrclib.blood`): lyrics, line by line, off by default. Only enabled songs are asked for, while the player or lyrics
  are open, or when Lyrics for all songs is switched on for the song playing. Answers are kept for 30 days for offline use,
  but are not shown while lyrics are off.
- **Deezer** (`deezer.blood`): for an album's page its genre and label; **MusicBrainz** (`musicbrainz.blood`) checks when it
  first came out, since Deezer can give a reissue's date. Both are told the album's title and artist, including albums from the phone.
  Deezer also gives the whole track list of an album one has songs of, and an artist's top songs, albums, singles and EPs:
  it is told the album's title and artist, or the artist's name, when the page opens. Which songs one has is compared on the
  phone and not sent. It has no sound for us: its songs are played by the sources that find one by its ISRC or names:
  TorBox, then YouTube Music, then each addon that is on and has resolve, or resolve-isrc with stream.
  An album saved from YouTube Music or an addon is asked for there, by its id.

`desk.blood` takes each question to its source.

## Built and tested by themselves (`sources/`), not yet joined to the app
- MusicBrainz's artists and albums, for when Deezer has none, and finding a song's ISRC.

## What they ask of the phone
- Sending a `Request` as it is, `HEAD` too, and giving the `Reply`; the stream's headers when playing; covers from the web.
- Never writing a TorBox address to a log: its key is in it.
- One request a second to MusicBrainz, and `Retry-After` for LRCLIB, whose `User-Agent` also wants an address to write to.
- Eclipse stream addresses are asked for anew each time.

## To come
- The library on the computer, with its command line, and the phone keeping in step with it.
