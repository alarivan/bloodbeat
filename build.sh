#!/bin/sh
# Builds the app; `./build.sh run` also installs and opens it on the connected phone or emulator.
# `./build.sh fake [run]` builds the app for testing without YouTube instead (see README).
set -eu
cd "$(dirname "$0")"
kind=release Kind=Release id=app.bloodbeat
if [ "${1:-}" = fake ]; then
    kind=fake Kind=Fake id=app.bloodbeat.fake
    shift
fi
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
# Gradle 8.14 needs JDK 21, not the newer default.
export JAVA_HOME="${JAVA_21_HOME:-$HOME/.local/share/mise/installs/java/21}"
mkdir -p app/build/blood/arm64-v8a
blood build bloodbeat.android --emit cdylib --target android-arm64 -o app/build/blood/arm64-v8a/libbloodbeat.so
./gradlew --quiet ":app:assemble$Kind"
if [ "${1:-}" = run ]; then
    adb=adb
    if command -v android-dev >/dev/null; then adb="android-dev adb"; fi
    $adb install -r "app/build/outputs/apk/$kind/app-$kind.apk"
    if [ "$kind" = fake ]; then $adb reverse tcp:18780 tcp:18780; fi
    $adb shell am start -W -n "$id/app.bloodbeat.MainActivity"
fi
