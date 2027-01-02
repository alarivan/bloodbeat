# Bloodbeat

A calm music player for Android, held in one hand. No account and no ads.

- The music in a folder you choose: playlists, albums, artists and songs. The app sees nothing else on your phone
- Music from YouTube Music and [Eclipse addons](https://eclipsemusic.app/docs), searched together with your own
- Songs, albums and artists from elsewhere can be saved, and put in playlists beside the phone's
- [TorBox](https://torbox.app), if you have it, is asked before YouTube Music
- The same song, album or artist from several places appears once. Another source can be chosen from a song's menu or when it fails to play
- It always says where a song's sound comes from, and can show the codec, bit depth and sample rate when they are known
- Songs, albums and playlists can be downloaded to play offline, on Wi-Fi only unless you say otherwise
- The queue survives restarts: see it, move and remove songs, shuffle, repeat, and add similar songs at its end if you want them
- Lyrics that follow the song, line by line, off until you switch them on
- A sleep timer that stops after a set time or at the end of the current song or episode
- Podcasts from a folder of their own, in the order you keep them on the phone. Each goes on where you left it, and one press deletes it when you are done. Podcast videos fill the screen in landscape
- Everything to press is within the thumb's reach. The places at the bottom slide away and come back
- The colours are those of the cover that plays; an album's, artist's or playlist's page takes the colours of its own picture
- Plays on with the screen off, with the lock screen's controls
- Most removals can be undone. Removing downloaded audio asks first and can still be undone
- A backup file keeps your playlists, saved music and settings (not keys, folder access or downloaded audio), and playlists can be exchanged with other apps as M3U files
- The TorBox key and addon addresses are stored encrypted on the phone

What the app knows, decides and draws is written in [Blood](https://blood-lang.org) (`core/`, and `sources/` for where music comes from). A thin layer of Java (`app/`) plays it on Android. How each page is meant is in [design/PAGES.md](design/PAGES.md).

## Install

You need Android 11 or newer on a 64-bit ARM phone.

1. On the phone, download the APK from the [latest release](https://github.com/alarivan/bloodbeat/releases/latest).
2. Open it. Android asks once whether your browser may install apps.

Bloodbeat 0.8 installs over the previous release or beta and keeps your library and playlists.

Test versions stand among the releases as pre-releases. [Obtainium](https://github.com/ImranR98/Obtainium) installs and updates them from this repository's address with 'Include prereleases' on.

## Build it

You need [Blood](https://github.com/anomalyco/blood) 0.0.22, the Android SDK with platform 36 and the NDK, and JDK 21.

```sh
./build.sh        # builds app/build/outputs/apk/release/app-release.apk
./build.sh run    # builds it, installs it on the connected phone and opens it
blood test --engine vm
```

An APK you built is signed with your own key, so the released app has to be uninstalled first, which deletes its data.

### Try it without YouTube

`./build.sh fake run` installs a second app, "Bloodbeat fake", beside the real one. It asks a fake YouTube on your computer (`127.0.0.1:18780`, brought to the phone or emulator by `adb reverse`) and nothing else: every other address goes to the fake too, which refuses it. The released app has none of this.

The fake is not part of this repository. It lives in `~/.local/share/mock-youtube` on the author's computer; start it there with `blood run --release`, and see its README for the made-up songs and for making it refuse, stall or drop requests.

## Licence

[MIT](LICENSE). `android/native/` and `app/java/org/bloodlang/` are copied from Blood, with a few lines of our own marked there, also [MIT](android/native/LICENSE). The font, Schibsted Grotesk, is under the [SIL Open Font License](app/assets/fonts/OFL.txt).
