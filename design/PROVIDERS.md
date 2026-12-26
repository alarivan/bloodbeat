# Where the music comes from

One contract for all: a source gives `Track`s (`core/library.blood`), whose ids name the source (`phone:12`), with the ISRC
where it is known, so that the same song is found at another source. Playlists keep the ISRC, title, artist, album and
length beside the id. A cover is an address, on the phone or the web.

## Done
- The phone's own music (MediaStore).

## To come
- **Eclipse addons**, all of the protocol (eclipsemusic.app/docs): manifest, search, stream, album, artist, playlist,
  resolve-isrc and catalog. An addon is added by its address in Settings.
- **YouTube Music**: streams, and search.
- **TorBox**: streams, from what it has cached. Needs the owner's key and a paid plan.
- **Deezer**: artists, albums and ISRCs; **MusicBrainz** when Deezer has none.
- **LRCLIB**: lyrics, line by line.
- The library on the computer, with its command line, and the phone keeping in step with it.
