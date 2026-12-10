# First build, on Linux

Android builds on Linux; no Mac and no Android Studio are needed. These steps are for **Ubuntu 24.04** and were run
end to end on 2026-12-10 for P0.1. The previous version of this file described the 2026-09-20 slice (AGP 8.7.2,
Gradle 8.10.2, minSdk 26) and is in git history.

## What the build files demand

| requirement | value | comes from |
|---|---|---|
| JDK | **17** to compile, **21** to run the unit tests | `jvmToolchain(17)`; Robolectric's Android 36 sandbox refuses Java < 21 |
| Gradle | **9.9.4** | the wrapper (`gradle-wrapper.properties`, with its sha256); no system Gradle needed |
| Android Gradle plugin | **9.5.3** | `gradle/libs.versions.toml`; AGP 9 compiles Kotlin itself, so there is no `kotlin-android` plugin |
| SDK Platform | **android-37.2** | `compileSdk`: current stable AndroidX requires API 37 to compile against |
| target | **API 36** | `targetSdk`, Google Play's floor for updates (`agrent.playTargetSdkFloor`) |
| oldest device | **API 29** (Android 10) | `minSdk`, decision 12 |

`compileSdk` and `targetSdk` differ on purpose: compileSdk only decides which APIs the code may reference, while
targetSdk opts the app into runtime behaviour.

## 1. JDKs

```bash
sudo apt-get install -y openjdk-17-jdk-headless openjdk-21-jdk-headless
```

Gradle finds both under `/usr/lib/jvm` through toolchain detection; nothing else to set.

## 2. Android SDK (command-line tools)

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
mkdir -p "$ANDROID_HOME/cmdline-tools"
# The "Command line tools only" Linux zip from https://developer.android.com/studio#command-tools
unzip commandlinetools-linux-*_latest.zip -d /tmp/ct
mv /tmp/ct/cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"   # sdkmanager REQUIRES this exact layout
yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "platform-tools" "platforms;android-37.2" "build-tools;37.0.0"
```

Put the `export ANDROID_HOME=…` line in `~/.bashrc`, or write `sdk.dir=…` to `local.properties` (gitignored). A
missing value produces `SDK location not found`, which reads like a project fault rather than a shell one.

## 3. Build and test

```bash
./gradlew --no-daemon assembleDebug testDebugUnitTest lintDebug :core:test
```

The first run downloads Gradle, the dependencies and Robolectric's Android images (several hundred MB). Maven
Central sometimes answers `429 Too Many Requests` on a cold cache; wait a minute and run it again, with
`--max-workers=1` if it repeats. The APK lands at `app/build/outputs/apk/debug/app-debug.apk`.

## 4. Run it on a phone

```bash
# Developer options → USB debugging, then:
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The P0.1 app shows «Agrent» and «Версия 0.1.0». Sign-in arrives in P4.
