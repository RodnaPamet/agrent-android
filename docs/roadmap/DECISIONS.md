# Owner decisions — Android roadmap

Answered 2026-12-10 against the P0–P19 skeleton (`research/skeleton.json`).
These override any recommendation in the research files.

| # | Topic | Decision | Roadmap effect |
|---|---|---|---|
| 1 | Scope | **Full iOS parity.** The 2026-09-21 iOS scope ruling does not bind Android. Platform-farm consoles stay web-only. | P0–P18 as drafted; P19.1 consoles → web-only |
| 2 | Release cadence | **Play open testing after P10** (field core + push); production after full parity (P18). | P10.3 = open-test release |
| 3 | Play account | **Organisation account, still to be created** (D-U-N-S + verification). | P0 blocker with lead time — start immediately; no 12-tester rule once verified |
| 4 | Package ID | **`bg.agrent.app`** (same as iOS). Permanent. | P0.1 changes `applicationId`; assetlinks, Sentry and FCM use it |
| 5 | Map engine | **MapLibre** (no Play-services dependency; same engine as the web). Satellite imagery source/licence still to choose. | P7.2 |
| 6 | Devices without Google Play services | **Play only; app degrades gracefully** (no push). Revisit after the P1.6 measurement. | No AppGallery/HMS phase |
| 7 | Weather | **Server endpoint** in agri-saas, one source for both apps. | Server track (P1.7) becomes required, blocks P12.3 |
| 8 | Sign-in | Google + Microsoft (browser) and a **link-out to the web for password-only accounts**. No native password field. **Sign in with Apple is out of the Android roadmap** (owner, 2026-12-10, revising the earlier answer). Passkeys: see the correction below. | P4.1; P4.5 is now the password link-out; no server `apple` provider change |
| 9 | UGC safety | **Report-and-block ships on Android first** (iOS follows). | P14.7 required before social features reach open testing |
| 10 | PWA handover | **List the app, don't force it**: manifest `related_applications` with `prefer_related_applications: false` (pin manifest `id`), PWA push turned off for native users. | P1.6, P18.3 |
| 11 | Crash reporting | **Sentry EU**, same organisation as iOS and web. | P5.4 |
| 12 | minSdk | **API 29 (Android 10).** | P0.1; simpler storage/permissions |
| 13 | Design | **Agrent tokens on Material 3**: iOS colours, type scale, sunlight theme and Bulgarian copy, Android-native controls and navigation. | P3 |
| 14 | Layout | **Adaptive single-pane**, rotates, capped content width on tablets. | P3, P5 |
| 15 | Device testing | **One owner phone + Firebase Test Lab** smoke on API 29/33/35 in CI. | P0.2 CI lane; hardening scripts target the one phone |

## Correction to decision 8 — access keys are not passkeys

The question offered "Access keys (passkeys)". That label was wrong: iOS's «Ключове за достъп» are
**invitation codes** a new account must enter (the access-key gate, already in P4.4), not WebAuthn passkeys.
The access-key gate is mirrored regardless. Whether Android should ALSO offer real passkeys (Credential
Manager — new server WebAuthn work, beyond iOS) is an open question.

## Second round — answered 2026-12-10 against the phase detail

Question numbers are ROADMAP.md's "Open questions for the owner". An answer here overrides the phase files; where a
phase file still carries the old default, this table wins and the next session touching that file corrects it.

| # | Topic (ROADMAP Q) | Decision | Roadmap effect |
|---|---|---|---|
| 16 | Play publisher (Q1) | **The same legal entity that publishes the iOS app.** Request its D-U-N-S now. Entity details live only in the Play Console, never in this public repo. | P0.3b |
| 17 | Cloud project (Q3) | **A new dedicated project, `agrent-android`** (created 2026-12-10, Firebase added; APIs on: Firebase, FCM, Play Developer, Test Lab, Tool Results). Not `hazel-design-419410`. The owner's Google account has no Cloud organisation, so the project sits under that account rather than an organisation. **No billing for now** (owner, 2026-12-10): the project stays on the free plan; billing is linked, with a €20/month alert, only if Test Lab refuses or its free allowance runs out. | P0.2c, P1.4c, P10 |
| 18 | Weather licence (Q29) | **The paid Open-Meteo plan is required before production (P18), not before open testing.** The endpoint supports `OPEN_METEO_API_KEY` from day one; open testing (P10.3) runs on the free host. | P1.7; the P10.3 gate drops it; P18.1 gains it; P19.2 follows it |
| 19 | Kill switch / minimum version (Q32) | **Build both**: P1.9-B (per-platform minimum client version) and P1.9-D (a per-platform kill switch). Both are ruled, not triggered, and must be live before P18. | P1.9-B, new P1.9-D, P2.6 client half, P18.3 |
| 20 | Response cache (Q42) | **Encrypt every entry** with an AndroidKeyStore AES-GCM key, on top of file-based encryption. | P4.6a |
| 21 | Satellite imagery (Q71) | **MapTiler satellite raster, no labels**, with its attribution and a separate key restricted to `bg.agrent.app`. Production ships it only with a written licence. | P7.2a, P18.1a |
| 22 | Orthophoto (Q76) | **The `agro.orthophoto` flag is the whole gate** (owner's farm and named testers), as on iOS. No listing claim until the МЗХ licence is in writing and the flag is on in production. | P11.5, P11.7, P18.1a |
| 23 | Operator push (Q27) | **A МЕХАНИЗАТОР may register and unregister a phone for push** (`POST`/`DELETE` `push-subscriptions` only, with a test that every other refused subtree stays refused). «Известия» stays off for the operator. | P1.3, P10.1a |
| 24 | Assistant keep-alive (Q103) | **No foreground service.** A cut stream shows «Връзката прекъсна, преди отговорът да пристигне. Задайте въпроса отново.» Reconsider only if the device test shows it often. | P16.2 |
| 25 | Background sync (Q60) | **Keep the WorkManager drain** as an Android addition, recorded in PARITY.md. | P6.3a |
| 26 | Android-only improvements (Q62, Q68, Q69, Q75, Q81, Q93, Q114 and every "file an agrent-ios issue" step) | **Allowed. The owner relays them to the iOS app**, so no Android or agri-saas session files an agrent-ios issue. A session records each divergence as a row in PARITY.md under **"For iOS (owner relays)"**: what Android does, what iOS does, the evidence, and the date. Where a phase file says "file an agrent-ios issue", read it as "add a For-iOS row". agri-saas issues are still filed as written. | Every phase |
| 27 | Feature flags on an offline cold launch (Q41) | **Mirror iOS**: off on an offline cold start; the last fresh value is kept for the process. Revisit together with iOS #145. | P4.3a |
| 28 | Android-only extras after production (Q121) | **Build all four**: «Моите устройства» (P19.3a), the home-screen widget (P19.3d), map weather overlays (P19.2a–c, subject to decision 18's licence), and **the offline basemap pack (P19.3e), which reverses the earlier default of no.** The web export link and more App Links keep their default (yes); the cadastre overlay keeps its default (no). | P19 |
| 29 | Staged rollout (Q14) | **20% → 50% → 100%**, at least 48 h per step, Bulgaria only. Each step needs Sentry crash-free ≥ 99.5%, Play vitals below 1.09% crashes / 0.47% ANRs, and no new crash cluster. | P18.4a–c |
| 30 | Store listing (Q18) | **Bulgarian and English.** The English listing translates the Bulgarian one, makes no claim the app does not keep (the app itself stays Bulgarian), and gets its own screenshots only if the owner wants them; otherwise it reuses the Bulgarian ones. | P18.1a |
| 31 | Open testing (Q12) | **Yes**: open testing (Bulgaria, no cap) at P10.3 while later screens still show «Предстои»; the listing describes only what works. | P10.3 |

Every other question in ROADMAP.md keeps its recommended default until the owner answers it. A session that meets
one uses the default only where its prompt says so; otherwise it stops and asks (ROADMAP.md, "How to use this
roadmap").

Still open from the first round: **real passkeys beyond iOS** (Q35; default: do not build).
