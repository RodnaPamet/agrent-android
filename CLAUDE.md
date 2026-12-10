# CLAUDE.md — agrent-android

Native Android client for Agrent (Bulgarian farm-operations SaaS), mirroring `RodnaPamet/agrent-ios`; the server is
`RodnaPamet/agri-saas`. This repo is public. **This is the P0.1 stub; P0.4 completes it.**

The plan is [ROADMAP.md](ROADMAP.md). The owner's decisions in [docs/roadmap/DECISIONS.md](docs/roadmap/DECISIONS.md)
override everything else. One subphase per session; each subphase's prompt is in `docs/roadmap/phases/P*.md`.

## Build and test

```sh
export ANDROID_HOME=/opt/android-sdk   # or wherever the SDK is; see docs/first-build.md
scripts/check.sh                       # build + tests + lint + detekt + warnings gate + test count
scripts/check.sh --self-test && python3 scripts/test-count.py --self-test
```

- **Pass = `0 failures` + `source warnings: 0 / 0 allowed` + a non-zero test count per module.** CI's
  "Build and test" job runs exactly `scripts/check.sh`, so the local loop is never narrower than CI.
- **One Gradle invocation at a time** (limited memory; `org.gradle.workers.max=2`).
- **Never add `--warning-mode=all`**: it moves Kotlin's warnings out of the console into Gradle's problems
  report, and the gate would lose its subject (measured; see the header of `scripts/check.sh`).
- On `429 Too Many Requests` from Maven Central, wait and rerun with `--max-workers=1`.
- JDK 17 compiles; the unit-test JVM runs on 21 because Robolectric's Android 36 sandbox needs it.
- detekt runs with the default rules plus `config/detekt/detekt.yml`, no baseline; a finding fails the build.
- CI actions are pinned by full commit SHA with a version comment; Dependabot bumps them monthly.

## Modules

| Module | What | Rule |
|---|---|---|
| `:app` | Android application, Compose UI, `bg.agrent.app` | Robolectric + JUnit 4 tests |
| `:core` | pure Kotlin/JVM logic (versions now; wire types, geometry, BgDate, UserMessage later) | no Android plugin, no AndroidX (`CoreIsPureJvmTest`); JUnit Jupiter |

## Identity — PERMANENT

| Value | Where | Why permanent |
|---|---|---|
| `applicationId` / `namespace` `bg.agrent.app` | `app/build.gradle.kts` | Play, App Links, FCM and Sentry key on it once uploaded (decision 4) |
| auth scheme `bg.agrent.android` | `gradle.properties` `agrent.authScheme` | on the server's live redirect allowlist; changing it needs a server env change and a container recreate |

## Rules so far

- **Warnings are errors** in every module (`allWarningsAsErrors`; lint `warningsAsErrors`, no baseline file).
- **minSdk 29**: nothing above it without a version check.
- **Bulgarian only**: default resources are Bulgarian, `localeFilters += "bg"`, no `values-<language>` folder.
- **Backup off** in every form; **one process** (no `android:process`).
- **Every test names the break that proves it can fail**, and a PR lists each mutation it applied and saw red.
- Tests that read source files rely on `src/main` being a declared test input; keep it declared.
