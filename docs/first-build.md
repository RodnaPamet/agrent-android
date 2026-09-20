# First build, on Linux

Android builds on Linux — unlike the iOS slice, this needs no Mac. These steps
are written for **Ubuntu 24.04** (what the dev box runs). Nothing below has
been executed end to end yet; versions were chosen against the build files in
this repo rather than from habit.

## What the build files demand

Read these off `app/build.gradle.kts` before installing anything, because a
mismatch here is the single most common first-build failure:

| requirement | value | comes from |
|---|---|---|
| JDK | **17** | AGP 8.7.2 (AGP 8.x refuses JDK 11; 21 also works but 17 is the tested pair) |
| Gradle | **8.9+** | AGP 8.7.2's minimum |
| SDK Platform | **android-35** | `compileSdk = 35` |
| Build-Tools | **35.0.0** | matches compileSdk |
| min device | **API 26** | `minSdk = 26` |

## 1. JDK 17

```bash
sudo apt-get update && sudo apt-get install -y openjdk-17-jdk
java -version          # expect: openjdk version "17.x"
```

If another JDK is already default, pin it for this shell rather than switching
system-wide:

```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
```

## 2. Android SDK (command-line tools — no Android Studio needed)

Studio is optional. The command-line tools are enough to compile and install.

```bash
mkdir -p ~/Android/Sdk/cmdline-tools
cd ~/Android/Sdk/cmdline-tools
# Grab the current "Command line tools only" Linux zip from
# https://developer.android.com/studio#command-tools
unzip ~/Downloads/commandlinetools-linux-*.zip
mv cmdline-tools latest          # the tools REQUIRE this exact layout:
                                 # cmdline-tools/latest/bin/sdkmanager
```

That `latest` rename is not cosmetic — `sdkmanager` fails with an unhelpful
`Could not determine SDK root` if the directory is named anything else.

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

**`sdkmanager --licenses` is obsolete** on current tools (1.0.16261425+): it
answers `The --licenses option is no longer needed.` and does nothing. Licences
are accepted as part of the install. Older guides still tell you to run it.

Put the two `export` lines in `~/.bashrc` — Gradle reads `ANDROID_HOME`, and a
missing value produces `SDK location not found`, which reads like a project
fault rather than a shell one.

## 3. Gradle wrapper — now committed

This section is kept for the reasoning; the wrapper itself is in the repo as of
2026-09-20, so you can skip to step 4.

```bash
# Ubuntu's apt gradle is far too old for AGP 8.7. Fetch a compatible one —
# NOT the latest. Gradle's "current" is 9.x, and AGP 8.7.2 targets the 8.x
# line; 8.9 is its minimum and 8.10.2 is what this repo's wrapper pins.
cd /tmp && curl -LO https://services.gradle.org/distributions/gradle-8.10.2-bin.zip
unzip -q gradle-8.10.2-bin.zip
cd /home/iveaghlow/agrent-android
/tmp/gradle-8.10.2/bin/gradle wrapper --gradle-version 8.10.2
```

**Already done — the wrapper is committed.** `./gradlew` now pins 8.10.2 for
everyone and no system Gradle is needed.

You also need `local.properties` pointing at your SDK (gitignored, because it
is machine-specific):

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
```

After this the system Gradle is no longer needed — `./gradlew` pins the version
for everyone.

Android Studio will also offer to create the wrapper on first import, if you
would rather use the GUI.

## 4. Build

```bash
cd /home/iveaghlow/agrent-android
./gradlew assembleDebug
```

First run downloads Gradle and the dependencies — several minutes and a few
hundred MB. The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## 5. Run it

**On a physical phone** (the realistic target — these are field operators):

```bash
# Developer options -> USB debugging, then:
adb devices              # authorise the prompt on the phone
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat | grep -i agrent
```

**On an emulator**, if no phone is to hand:

```bash
sdkmanager "system-images;android-35;google_apis;x86_64"
avdmanager create avd -n agrent -k "system-images;android-35;google_apis;x86_64"
emulator -avd agrent &
```

A caveat that will cost time otherwise: the emulator reaches
`https://app.agrent.bg` normally, but a **custom-scheme redirect back into the
app** is the part worth testing on real hardware — Custom Tabs behaviour
differs between a bare emulator image and a device with Chrome installed. Use
`google_apis` images, not the plain ones.

## What to expect on the first compile

This code was **written on Linux and never compiled**. Expect a handful of
errors of the boring kind — an import Compose moved, a Material 3 API that is
still experimental, a serialization annotation in the wrong place. The logic
and the wire contract are the parts that were checked; the syntax is not.

Two that are likely, named so they are recognisable rather than mysterious:

- `ListItem`, `ModalBottomSheet` and `TopAppBar` are Material 3 experimental
  APIs. If the opt-in annotation is missing anywhere the compiler says so
  precisely — add `@OptIn(ExperimentalMaterial3Api::class)`.
- `LogEntryType.entries` is the Kotlin 1.9+ enum accessor. On an older Kotlin
  it would be `values().toList()`; this project pins Kotlin 2.0.21, so
  `entries` is correct.

## First thing to verify once it runs

Sign-in end to end, because that is the piece with three moving parts that must
agree — the scheme in `Config.kt`, the `<data android:scheme>` intent-filter,
and the server allowlist. The server half is already confirmed:

```
bg.agrent.android://auth/callback  -> 307   allowed
bg.evil.attacker://auth/callback   -> 400   refused
```

So if sign-in fails with `redirect_uri_not_allowed`, the fault is in the app's
two, not the server's one.
