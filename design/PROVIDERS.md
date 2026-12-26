# Where the music comes from

One contract for all: a source gives `Track`s (`core/library.blood`), whose ids name the source (`phone:12`), with the ISRC
where it is known, so that the same song is found at another source. Playlists keep the ISRC, title, artist, album and
length beside the id. A cover is an address, on the phone or the web.

## In the app
- The phone's own music (MediaStore).

## Built and tested by themselves (`sources/`), not yet joined to the app
- **Eclipse addons** (`eclipse.blood`), all of the protocol: manifest, search, stream, album, artist, playlist, resolve-isrc,
  resolve and catalog. An addon is added by its address in Settings. Playlist, resolve-isrc, resolve and catalog were only
  seen in the documentation, the rest at a real addon.
- **YouTube Music** (`youtube.blood`): search, albums, artists, playlists, streams, and finding a song known from elsewhere.
- **Deezer** (`deezer.blood`): artists, albums and ISRCs; **MusicBrainz** (`musicbrainz.blood`) when Deezer has none.
- **LRCLIB** (`lrclib.blood`): lyrics, line by line.
- **TorBox** (`torbox.blood`): plays what is in the owner's account. It has no search any more, so it finds nothing new by
  itself; where torrents would come from is not decided. Never tried live: no key yet.

## Joining them asks of the phone
- Sending a `Request` as it is, `HEAD` too, and giving the `Reply`; the stream's headers when playing; covers from the web.
- Never writing a TorBox address to a log: its key is in it.
- One request a second to MusicBrainz, and `Retry-After` for LRCLIB, whose `User-Agent` also wants an address to write to.
- Eclipse stream addresses are asked for anew each time.

## To come
- The library on the computer, with its command line, and the phone keeping in step with it.
