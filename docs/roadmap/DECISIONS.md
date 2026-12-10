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

Still open (to ask during detail writing): feature flags on an offline cold
launch (iOS #145), ResponseCache encryption beyond file-based encryption,
assistant keep-alive, real passkeys beyond iOS, per-platform kill switch, orthophoto licence rule,
satellite imagery source for MapLibre, map weather overlays.
