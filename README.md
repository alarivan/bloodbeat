# Bloodbeat

A calm music player for Android, held in one hand. No account and no ads.

- The phone's own music: playlists, albums, artists and songs
- Music from YouTube Music and [Eclipse addons](https://eclipsemusic.app/docs), searched together with your own
- Songs, albums and artists from elsewhere can be saved, and put in playlists beside the phone's
- Everything to press is within the thumb's reach; what can be done with a thing folds up from behind the song's line
- Plays on with the screen off, with the lock screen's controls
- Nothing asks "are you sure": what was done can be undone

Being built: the queue, and lyrics to sing along to.

What the app knows, decides and draws is written in [Blood](https://blood-lang.org) (`core/`, and `sources/` for where music comes from). A thin layer of Java (`app/`) plays it on Android. How each page is meant is in [design/PAGES.md](design/PAGES.md).

## Build it

You need Android 11 or newer on a 64-bit ARM phone, and on the computer Blood 0.0.22, the Android SDK with its NDK, and JDK 21.

```sh
./build.sh run    # builds it, installs it on the connected phone and opens it
blood test --engine vm
```

## Licence

[MIT](LICENSE). `android/native/` and `app/java/org/bloodlang/` are copied from Blood, also [MIT](android/native/LICENSE).
