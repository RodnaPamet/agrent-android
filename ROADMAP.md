# Agrent Android — roadmap

**Purpose.** This roadmap builds a native Android app for Agrent (Kotlin, Jetpack Compose, Material 3 on the Agrent
tokens) that **mirrors the Agrent iOS app** (`RodnaPamet/agrent-ios`) and talks to the same agri-saas API
(`https://app.agrent.bg`). The target is **full iOS parity** (owner decision 1): every iOS feature in the inventory
(219 features), with the same Bulgarian copy, the same server contract and the same hard-won rules. Only the
platform-farm consoles stay web-only. The owner's decisions of 2026-12-10 are in
[docs/roadmap/DECISIONS.md](docs/roadmap/DECISIONS.md). They override everything else in this roadmap, including the
research files and any recommendation below. Where a phase file and DECISIONS.md disagree, DECISIONS.md wins, and the
phase file is corrected in the same PR that notices it.

Written 2026-12-10 from `docs/roadmap/research/skeleton.json` (the agreed phase skeleton), the inventory under
`docs/roadmap/research/` and the twenty phase files under `docs/roadmap/phases/`. The 2026-09-20 plan in
[README.md](README.md) is superseded.

---

## How to use this roadmap

- **One subphase = one agent session.** Each phase file (`docs/roadmap/phases/Pn.md`) lists its subphases in a
  recommended order. Every subphase has a goal, the iOS files and inventory features it mirrors, its server
  dependencies, deliverables, a test plan with positive controls, exit criteria and an **Agent prompt** (a fenced
  `text` block). To run a subphase, start a fresh session in `agrent-android` and paste that prompt verbatim. Do not
  combine subphases in one session, and do not start a subphase whose dependencies are not merged.
- **Every prompt opens with a GATE.** The agent first checks that the files earlier subphases produce exist, and stops
  and tells the owner which one is missing instead of creating it. A gate failure means the order was wrong; it is
  never fixed inside the wrong session.
- **Branch → PR → every CI check reads `pass` → squash-merge.** "No failures yet" is not green. Each merge that
  touches the app uploads to the Play internal track by itself (dormant until P0.3b makes it live), and the session
  checks that the upload run went green.
- **Hardening closes each phase.** The last subphase of every phase (P0.5, P1.10, P2.7, …, P18.4a–c, P19.4) re-proves
  every guard's positive control, files every finding as a GitHub issue, and hands the owner a **numbered owner device
  script**. A phase closes only when the script passes, or each failing step is a dated deviation in `PARITY.md`.
- **Owner device scripts.** There is one owner phone (decision 15). Device work is batched into the one script per
  phase so the owner is asked once, not per subphase. Firebase Test Lab (API 29/33/35) covers the device matrix in CI.
  The agent fills in the real build number, posts the script as a PR comment, ends the session, and the owner reports
  each step.
- **Outward-facing acts are the owner's.** The first real listing, message, post, report, block, lead, invitation,
  flag flip and Play promotion is made by the owner, never by an agent, CI or a screenshot run.
- **Server work is its own track (P1).** agri-saas changes go through agri-saas's own process and are verified live in
  production before the Android subphase that calls them.
- **Bookkeeping.** `PARITY.md` (created in P0.4) maps each Android subphase to the iOS work it mirrors, with status and
  deviations. The **Status** section at the end of this file records progress, Play dates, server-ledger states and
  release decisions. Sessions update the Status section only; they do not rewrite the index above it.
- **Open questions.** Each phase file ends with "Open questions for the owner". They are consolidated and
  de-duplicated [below](#open-questions-for-the-owner). Every question has a recommended default. A subphase that
  meets an unanswered question uses the default only where its prompt says so; otherwise it stops and asks.

---

## Phases

Sizes count subphases (XS < S < M < L; one subphase is one session). 191 subphases in all; 180 in P0–P18. P19 is
conditional on the owner's answers.

| Phase | Title | Goal | Depends on | Device milestone | Size | Detail |
|---|---|---|---|---|---|---|
| **P0** | Toolchain, repository reset and Play distribution | Turn the 2026-09-20 slice into a building, guarded, signed app (`bg.agrent.app`, minSdk 29) that reaches the owner's phone from the Play internal track after every app-touching merge. | Nothing. Owner track: D-U-N-S number and the organisation Play account (decision 3), started on day one. | The owner installs build N from the internal track, then receives N+1 automatically after the next merge; the version line names the GitHub run. | 8: 4 M, 4 S | [P0](docs/roadmap/phases/P0.md) |
| **P1** | Server and web track (agri-saas, in parallel) | Land every agri-saas change Android needs, each live and verified in production before the subphase that calls it. | Nothing for most of it. P1.2a and P1.8 after P0.1; P1.4c after P0.3a; P1.2b after P0.3b; P1.9 only on a trigger. | The production worker sends an FCM notification to a token a debug build produced; tapping it records the root-relative link. | 14: 1 L, 8 M, 4 S, 1 XS | [P1](docs/roadmap/phases/P1.md) |
| **P2** | Network core and wire types | One OkHttp transport that stamps every request, never caches to disk, maps every failure to Bulgarian copy, builds every URL from a route catalogue checked against the server, and decodes tolerantly. | P0.2c, P0.3a, P0.4. Parallel with P1 and P3. | From the Play internal build, a diagnostics line shows whether `/api/livez` answered as agri-saas and the two headers sent; offline it reads «Няма интернет връзка.». | 7: 4 M, 3 S | [P2](docs/roadmap/phases/P2.md) |
| **P3** | Design system, Bulgarian text and test seams | Tokens, Palette and four themes incl. «Слънце», type scale, Bulgarian text primitives, state views, forms, undo bar, charts; the debug-only fixture seam, screenshot harness and component gallery. | P0 (except P0.3b); agri-saas P1.1; P2.3 for P3.3; P2.1–P2.2 for P3.5. | The owner browses the component gallery from a Play internal build with TalkBack on and in «Слънце». | 10: 9 M, 1 S | [P3](docs/roadmap/phases/P3.md) |
| **P4** | Identity, session and multi-farm, with a real-data journal | Browser sign-in (Google, Entra), Keystore vault, single-flight refresh, `/me`, flags, farms, every account gate, password-only link-out, encrypted cache, sign-out reset; the read-only Земеделски дневник on production data. | P2, P3; P1.2a before P4.1b's device step; P1.8 before P4.5. | Sign in with Google and Entra (account chooser each time), switch farms, read the real journal offline after a kill; a web-revoked session returns to sign-in; after Изход the cache is empty. | 12: 10 M, 2 S | [P4](docs/roadmap/phases/P4.md) |
| **P5** | App shell and navigation | iOS launch order, router with per-tab back stacks and predictive back, bottom bar synced with the web, menu, «Предстои» placeholders, Sentry EU, usage events, «Диагностика». | P4. | The owner reorders tabs on the web and the phone follows on next foreground; every tab and menu row opens a real screen or «Предстои». | 6: 5 M, 1 S | [P5](docs/roadmap/phases/P5.md) |
| **P6** | Offline writes, uploads and live updates | Write outcomes and idempotent retry, the durable outbox with iOS's stop rules, WorkManager drain, OutboxBanner, the undo host, uploads, the SSE stream and prefetch. | P4, P5. Parallel with P7. | Offline overnight, queued writes against a local agri-saas drain exactly once after reboot and reconnect; a 429 burst pauses and resumes by itself. | 9: 1 L, 7 M, 1 S | [P6](docs/roadmap/phases/P6.md) |
| **P7** | Geometry and the map platform («Карта») | Pure parcel geometry in `:core`, one MapLibre wrapper, the «Карта» tab with blocks, parcels, tap targeting and «Намирате се в …». | P4, P5; P6.5 for P7.5. Parallel with P6. | The owner stands in a field and the phone names the parcel they stand in. | 8: 6 M, 2 S | [P7](docs/roadmap/phases/P7.md) |
| **P8** | Field core I: journal and treatments | The full Земеделски дневник and «Ново мероприятие» (fields, place, check, saved), offline keep, finish/abandon, corrections, treatment map and ДНЕВНИК PDFs. | P6, P7. | A real treatment recorded with no signal waits under «Още не са на сървъра» and appears once on the web after reconnecting. | 10: 3 L, 7 M | [P8](docs/roadmap/phases/P8.md) |
| **P9** | Field core II: tasks, line marks and the mechanisator | Tasks end to end, field-operation line marks under `If-Match` with conflicts, and the МЕХАНИЗАТОР home «Моите задачи». | P8 (and P6, P7). | A mechanisator account sees only «Моите задачи», marks every line «Готово» offline, and the web shows them done once after reconnecting. | 9: 3 L, 6 M | [P9](docs/roadmap/phases/P9.md) |
| **P10** | Push notifications and the first wider release | FCM registration and tap routing, «Известия», in-app updates, listing, Data safety and App content; **Play open testing** (decision 2). | P1 (P1.3–P1.6 deployed), P9. | Assigned a task on the web by a second account, the locked phone shows the notification; tapping opens the task. | 5: 5 M | [P10](docs/roadmap/phases/P10.md) |
| **P11** | Map depth: parcels, cadastre and imagery | Parcel screen and archive, observations, comments and notes, cadastre search and owners, vegetation index, orthophoto and physical blocks, boundary import. | P7, P8, P9. Parallel with P10. | The owner finds an имот by cadastral number and sees its owners and vegetation index. | 12: 10 M, 2 S | [P11](docs/roadmap/phases/P11.md) |
| **P12** | «Начало» and agronomy | The home dashboard blocks, server weather, МЗХ documents, satellite briefing, parcel risk, calendars, benchmarks, thresholds and soil. | P8, P11; P1.7 (weather) and P1.8 deployed. | In the morning the owner reads weather, risk and prices for their own farm on «Начало». | 11: 1 L, 9 M, 1 S | [P12](docs/roadmap/phases/P12.md) |
| **P13** | Calculator, costs and market information | Calculator, costs with exact euro totals, cost entry, invoice scan, trends, news, promotions and insurance. | P6, P12. | The owner scans a real invoice and the cost appears on the web to the cent. | 10: 9 M, 1 S | [P13](docs/roadmap/phases/P13.md) |
| **P14** | Exchange, shared chat engine and safety | «Борса» board and listings, `/f/` App Links, `:chatkit`, exchange messaging, and **report-and-block** (Android first, decision 9). | P10, P13; P1.2b for the App Link half of P14.3. | Two of the owner's accounts message each other about a listing, and a shared `/f/` link opens the app. | 10: 1 L, 9 M | [P14](docs/roadmap/phases/P14.md) |
| **P15** | Direct messages and channels | DMs merged into «Съобщения», «Канали» with feed, threads, composer, media, «За Вас», search, permalinks, digest; report and block on DMs and posts. | P14, P10; P1.4b deployed. | A mention posted from the web reaches the phone and opens the exact post. | 12: 11 M, 1 S | [P15](docs/roadmap/phases/P15.md) |
| **P16** | Assistant, documents and library | The streaming assistant with its actions and memory, «Документи» with Drive, and «Вдъхновение». | P12, P13, P14; P1.8 deployed (Drive return). Parallel with P15. | The owner asks the assistant on the phone and turns its answer into a journal entry. | 8: 8 M | [P16](docs/roadmap/phases/P16.md) |
| **P17** | Account, administration and machines | «Профил» with picture and deletion, farm creation, «Админ», members, farm and public profiles, «Машини». | P10, P11, P14, P15.5b, P16.3; P1.5 and P1.8b deployed; agri-saas #2948 for P17.4c only. | The owner opens a machine's route for today from an alert notification. | 9: 8 M, 1 S | [P17](docs/roadmap/phases/P17.md) |
| **P18** | Play production release | Final listing and policies, report on an AI answer, release audits (R8, size, startup, accessibility), the PWA handover, 1.0.0 and a staged rollout with a rehearsed halt. | P17 and its hardening (P18.1b and P18.3b are agri-saas sessions inside the phase). | A farmer who is not the owner installs Agrent from Google Play and signs in. | 10: 6 M, 4 S | [P18](docs/roadmap/phases/P18.md) |
| **P19** | Later and beyond iOS | Platform consoles proven absent (web-only); map weather overlays from a server grid; Android-only improvements the owner chooses. | P18 live; P1.7; the owner's dated yes per slice. | The owner sees wind overlays on the block map (only on a yes to map weather overlays). | 11: 1 L, 7 M, 3 S (conditional) | [P19](docs/roadmap/phases/P19.md) |

---

## Critical path and parallel work

```text
Android (a phase starts when every phase with a line into it is merged):

P0 ─┬─► P2 ─┬─► P4 ─► P5 ─┬─► P6 ─┬─► P8 ─► P9 ─┬─► P11 ─► P12 ─► P13 ─┬─► P14 ─┬─► P15 ─┬─► P17 ─► P18 ─► P19
    └─► P3 ─┘             └─► P7 ─┘             └─► P10 ───────────────┘        └─► P16 ─┘

Owner track:  D-U-N-S ─► organisation Play account verified ─► P0.3b (internal track live; every device script
              from P3.7 onward installs from Play)

Server (P1, from day one):  P1.1 ─► P3.1 · P1.3–P1.4c ─► P10.1 · P1.5 ─► P10.3 · P1.7 ─► P12.3 ·
                            P1.2b ─► P14.3 and P18 · P1.8 ─► P4.5, P12.7, P16.5 · P1.8b ─► P17.1b
```

- **Critical path:** P0 → P2 → P4 → P5 → P6 → P8 → P9 → P11 → P12 → P13 → P14 → P15 → P17 → P18. P17 needs
  both P15.5b and P16.3, so P15 and P16 meet there.
- **Calendar critical path outside the code:** the organisation Play account (decision 3). It blocks only P0.3b, but
  P0.3b is what puts builds on the owner's phone, so every device script from P3.7 onward waits for it. Start the
  D-U-N-S request on day one.
- **Run in parallel when more than one agent session is available:**
  - **P1 (agri-saas) from day one**, alongside P0. Recommended order P1.1 → P1.3 → P1.4a → P1.4b → P1.5 → P1.6 → P1.7
    → P1.8b, then P1.2a (after P0.1), P1.4c (after P0.3a), P1.8, P1.10; P1.2b when Play App Signing exists. FCM (P1.3,
    P1.4a–c) is the longest server item and must be live before P10.1; the weather endpoint (P1.7) before P12.3;
    `assetlinks.json` (P1.2b) before P14.3's App Link half and before production.
  - **P2 ‖ P3** once P0.2c, P0.3a and P0.4 are merged (P3.3 waits for P2.3; P3.5 for P2.1–P2.2).
  - **P6 ‖ P7** after P5 (P7.5 waits for P6.5).
  - **P10 ‖ P11** after P9. P10 is off the critical path but is the first wider release; do not let it slip behind
    P11.
  - **P15 ‖ P16** after P14.
  - Server sessions inside later phases: P18.1b and P18.3b (agri-saas), P19.2a (agri-saas, conditional).

---

## Release milestones

| Milestone | When | What it takes | Who decides |
|---|---|---|---|
| **Internal track** | From P0.3b, then every app-touching merge | Organisation account verified, app created, Play App Signing enrolled, the first bundle uploaded by hand, `play-internal.yml` live. Testers: the owner only until P10.3. Version `0.1.0`, `0.x` through testing. | Owner (console session P0.3b) |
| **Play open testing** | P10.3 (decision 2) | P1.5 live (web deletion and Android privacy copy), FLEXIBLE in-app updates, Bulgarian listing, Data safety matching the privacy notice, App content answers, a reviewer account. Promotion through `play-promote.yml` (environment `play-open`, `beta` track only); the decision is recorded under Status. Later builds are promoted at the owner's discretion. **Social surfaces reach open testing only after report-and-block is merged** (P14.7 for exchange messaging, P15.6 for DMs and channels; decision 9). | Owner approves each promotion |
| **Production** | P18.4a–c, after full parity (decision 2) | P17 hardened; P18.1a–c (listing, policies, report on an AI answer), P18.2a–b audits green, P18.3a–b (production path, PWA handover), `assetlinks.json`, `/delete-account` and `/privacy` read correct by script. Version `1.0.0`. Staged 20% → 50% → 100%, Bulgaria, at least 48 h per step, gated on crash-free sessions ≥ 99.5%, with a rehearsed halt. Sessions hand off through the `ladder:` line under Status. | Owner approves each stage |
| **After production** | P19 | Only the slices the owner says yes to, each dated in DECISIONS.md first. Nothing in P19 may delay production. | Owner |

---

## agri-saas dependencies

The server ledger is P1 ("Server work owned outside P1" in [P1](docs/roadmap/phases/P1.md) is the authoritative list;
P1.10 records each row's state under Status).

| Change (agri-saas) | Built in | Blocks (Android) | Size |
|---|---|---|---|
| Kotlin emitter `design/Tokens.kt` in `scripts/generate-tokens.mjs` («Слънце» inherits from LIGHT); `tests/guards/android-mirrored-copy.json`; `docs/api-compatibility.md` rewritten for two native clients | P1.1 | P3.1, P3.2 (pins); wanted by P2.3 and P2.6 | M |
| Verify `NATIVE_AUTH_REDIRECT_ALLOWLIST` accepts `bg.agrent.android://auth/callback` and `…://integrations/google` (container recreate only if one is refused) | P1.2a | P4.1b device step, P1.8 | XS |
| `/.well-known/assetlinks.json` for `bg.agrent.app` with the upload and Play App Signing fingerprints, Edge-reachable, middleware-crossing test | P1.2b | P14.3 (App Link half), P18 go-live | S |
| FCM schema: `PushPlatform.ANDROID`, registration arm `{platform:'ANDROID', fcmToken}`, token handover; operator `push-subscriptions` if ruled (Q27) | P1.3 | P10.1a | M |
| FCM HTTP v1 transport `src/lib/notifications/fcm.ts`, `capabilities.push.fcm` on `/api/readyz` | P1.4a | P10.1 | M |
| Every push producer (incl. `person-push-send`) reaches ANDROID rows | P1.4b | P10.1b, P15 | M |
| FCM credential on the VM (container recreate), Firebase project, first delivery to a debug token | P1.4c | P10.1 | M |
| Play compliance on the web: `/delete-account` anonymous, export, privacy notice naming Android and the FCM token | P1.5 | P10.3, P17.1b, P18.1a | M |
| PWA coexistence: pin manifest `id`, Android PWA baseline measurements, blind-spot issues | P1.6 | P6.2 (issues), P10.4, P18.3 | M |
| Server weather endpoint `/api/t/{slug}/weather/{latE2}/{lonE2}` (+ `/daily`, `/rain-since`), `OPEN_METEO_API_KEY` support | P1.7 | P12.3, P19.2a | L |
| Google Drive return for `client=android`; soil-guide MECHANISATOR answer measured and ruled; password link-out destination | P1.8 | P16.5, P12.7, P4.5 | S |
| `POST /api/me/farms` resolves the owner's email for bearer sessions | P1.8b | P17.1b (success path) | S |
| Triggered: A `prompt=select_account` (P4.1 device result); B per-platform minimum version (kill-switch ruling, Q32); C https App Link auth return (P4.1 result + owner) | P1.9 | P4.1b (A, C), P18.3 (B) | S |
| P1 hardening: live re-verification, owner script, ledger states recorded here | P1.10 | P10 (FCM live) | M |
| `push_unavailable` usage event (if Q36 is yes) | P10.3 (separate agri-saas PR) | P10.4 measurement | XS |
| Report kind `ASSISTANT_TURN` with its snapshot and the `done` event's turn id | P18.1b | P18.1c | S |
| Manifest `related_applications` (`prefer_related_applications: false`) and PWA self-unsubscribe from web push for native users (decision 10) | P18.3b | P18.4 go-live | M |
| Wind/weather grid route for map overlays (only on a yes, Q117) | P19.2a | P19.2b | M |
| Tracker register routes `machines/trackers` (agri-saas #2948, owned by the agri-saas roadmap; not live at `c001ef6`) | agri-saas roadmap | P17.4c only | — |
| Issues only (block nothing): `USAGE_SURFACES` lacks `/offers` (P5.4); media posts accept `tenantSlug` (P15, Q98); `/weather/` for the operator (P12, Q83); a web page for calendar overrides (P19.1, Q119) | issues | — | — |

---

## Cross-phase rules

From `skeleton.json` `crossPhaseRules`, updated to DECISIONS.md. Every subphase prompt restates the rules it touches.

**Process**

1. **One subphase per agent session**: branch, PR, every CI check `pass`, squash-merge. Each app-touching merge uploads
   to the Play internal track by itself and the session checks the run went green. Every prompt starts with its GATE.
2. **Every phase ends with its hardening**: a numbered owner device script on the one owner phone, guard positive
   controls re-proven red then green, every finding filed as an issue. A phase closes only when the script passes or
   each deviation is dated in `PARITY.md`.
3. **Latest dated owner ruling wins over iOS code**, and DECISIONS.md wins over the research. The 2026-09-21 iOS scope
   ruling does not bind Android (decision 1). Android never reproduces an iOS defect iOS later fixed. `PARITY.md`
   records the iOS phase and PR range, the Android subphase, the status and any deviation; a weekly iOS re-diff
   (`ios-rediff.yml`) turns new iOS work into issues.
4. **Server changes go through agri-saas's own process** (`npm run verify:changed`, `npm run pr:gate`, a rollback
   inverse for a destructive migration, a container **recreate** for a new env var, no closing keyword beside an issue
   left open, no quoted skip-ci marker) and are verified live, with a negative twin, before the Android subphase that
   needs them. An Android subphase never ships a call to a route that is not live in production.
5. **Outward-facing writes ship unfired**: listings, messages, threads, posts, reports, blocks, invitations,
   promotion and insurance leads are exercised only through the debug fixture seam in development, CI and
   screenshots. The owner makes the first real send (recorded in `PARITY.md`), flips feature flags, creates reviewer
   accounts and approves every Play promotion.
6. **Every subphase plans its tests**: wire-decode tests on recorded synthetic fixtures (and server-authored examples
   for Android-only shapes), the route-contract test, source-reading guards with positive controls, JVM/Robolectric
   behaviour tests, Compose UI tests through the fixture seam, and Roborazzi screenshots in four themes at two font
   scales.

**Contract and transport**

7. **Server contract from the spec**: agri-saas `src/generated/openapi.json` plus route code where the spec is thin.
   Models are hand-written and lenient (unknown enum values decode to `UNKNOWN`), never generated. Peer sessions
   describe intent; spec and code are what shipped.
8. **One transport, every request stamped** with `X-Agrent-Client: android/<major>.<minor>` and
   `x-agrent-client-version`; a test fails on any unstamped request. Android's contract number moves independently of
   iOS's and rises only when a decode test proves every shape of that version, MultiPolygon included.
9. **Every built path exists on the server**: `RouteContractTest` against the vendored route inventory.
10. **No HTTP disk cache anywhere.** The only on-disk cache is `ResponseCache`, keyed by user and farm, encrypted with
    an AndroidKeyStore AES-GCM key, behind an allowlist that excludes messaging, admin, `/leases` and
    `/reports/rent-roll`. No offline map tile cache (P7).
11. **Token refresh in exactly one process behind one mutex**; no component declares `android:process`; only a 401
    from refresh signs the user out.
12. **Money is exact**: `WireDecimal`/`BigDecimal`, EUR only, never `Double`; the client never states a price the
    server did not compute; the cost key is a nonce plus a hash and is never retried.

**Identity and platform (decisions 3, 4, 6, 8, 12, 15)**

13. `applicationId` is **`bg.agrent.app`**, permanent. The auth return scheme stays `bg.agrent.android://` (already
    allowlisted). minSdk **29**, targetSdk at Play's floor (36). Bulgarian only, backup off, one process.
14. **Sign-in is Google and Microsoft Entra in the system browser** (ephemeral, PKCE S256). No native password field;
    password-only accounts get a link-out to the web. **No Sign in with Apple.** «Ключове за достъп» are invitation
    codes (the access-key gate), not passkeys.
15. **Google Play only.** The app degrades gracefully without Play services (no push, no crash, no dead switch).
    Firebase is confined to the push module.
16. **Device testing**: one owner phone plus Firebase Test Lab smoke on API 29/33/35 in CI.

**Design and UI (decisions 13, 14)**

17. **Material 3 on the Agrent tokens**: iOS colours, type scale, «Слънце», Android-native controls and navigation.
    **Adaptive single pane**, no orientation lock, content width capped on tablets.
18. **Bulgarian UI only**: error text through `UserMessage` (Cyrillic, ending with a full stop); TalkBack and Voice
    Access names through `A11y.Spoken`, Cyrillic first; colours from `Palette`, dates through `BgDate`, commodity
    names through `CommodityName`, the interpunct through `MetaSeparator`, each held by a guard with a positive control.
19. **Destructive actions use the shared undo bar** (5 s; 20 s with TalkBack or Switch Access on), except cost reset
    and account deletion, which confirm explicitly. Further confirmations proposed by the phases (abandoning a
    treatment, fulfil/withdraw/retract/block, forget-all, revoking a session, unpublishing) are named exceptions
    awaiting the owner (Q63, Q94, Q106, Q110, Q122).
20. **In-app updates are FLEXIBLE only** and never offered or completed while the outbox holds rows, a form holds input
    or a save is in flight — except that under the 426 latch the download is offered (never the restart) (Q39).

**Data, privacy and safety (decisions 7, 9, 10, 11)**

21. **Synthetic fixtures**: no real names, geometry, conversations, national ids or emails; no token- or JWT-shaped
    strings anywhere (guarded). The fixture seam lives only in the debug source set; a check on the release APK fails
    if any release class references it.
22. **Sign-out resets all per-user state** through `SessionReset.resetUserState()`; a test enumerates every singleton
    holding user state. Outbox, cache, flags and the push token are reset or handed over.
23. **Location never leaves the phone.** Weather comes only from the agri-saas endpoint for a rounded cell; the phone
    never calls Open-Meteo. Usage events use a fixed vocabulary. Crash reports go to **Sentry EU**, scrubbed, from
    release builds only.
24. **MapLibre** is the one map engine, imported by exactly one wrapper (`SatelliteParcelMap`).
25. **Report-and-block ships on Android first**: no surface showing another person's content reaches open testing
    without «Сигнализирай» (and blocking where it applies); an AI answer gets «Сигнализирай» before production.
26. **Platform-farm consoles are web-only** (decision 1); P19.1 proves their absence.
27. **The PWA lists the app and does not force it** (decision 10): manifest `id` pinned, `related_applications` with
    `prefer_related_applications: false`, PWA push off for native users.
28. **No deprecated APIs and no warnings**: Kotlin warnings are errors, the lint baseline stays empty, nothing above
    minSdk without a version check.

---

## Top risks

| Risk | Mitigation | Phase |
|---|---|---|
| The organisation Play account (D-U-N-S, organisation verification) takes weeks and blocks every Play build on the owner's phone. | Start on day one; P0.1–P0.4 and P1–P3 proceed meanwhile; P0.3b is the only blocked subphase; Test Lab is enabled without Play. (Decision 3 removed the personal account's 12-tester closed test.) | P0 |
| FCM is the largest server item and sits on the push path; it needs a secret on the VM and a container recreate. | P1.3–P1.4c run from day one, verified with the names-only env probe and a negative twin; P10.1 waits only on them. | P1 |
| Play-required URLs do not work yet (measured 2026-12-10: `/delete-account` 307 to `/login`, `/privacy` names only iOS, `assetlinks.json` 404). | P1.5 and P1.2b deliver them; P10.3 and P18 refuse to promote until a script reads all three correct. | P1, P10, P18 |
| Token refresh racing between the UI and the WorkManager drain revokes the refresh family and signs the user out. | One in-process mutex, no `android:process`, a 20-concurrent-401 test, process-death tests. | P4, P6 |
| The system browser keeps the previous Google account, so a shared farm phone signs into the wrong person (iOS #379). | Ephemeral Auth Tab / Custom Tab; P1.9-A `prompt=select_account` only if the device script shows a remembered account. | P4 |
| Process death or reboot mid-drain duplicates or loses field writes. | Idempotency keys persisted per write, parking instead of deleting, the treatment completeness rule, overnight-offline device scripts. | P6, P8, P9 |
| Hand-written models drift from a changing 11 MB spec, or a route is renamed under the app. | Decode fixtures per route, `RouteContractTest` on a refreshed inventory, server-authored examples, the weekly iOS re-diff. | P2 |
| iOS keeps shipping, so the target moves. | `PARITY.md` with iOS PR ranges, the weekly re-diff into issues, build only the latest ruling. | P0 |
| Imagery licences are unresolved: satellite source for MapLibre, the МЗХ orthophoto, Open-Meteo's free tier being non-commercial. | Code ships without them (flat ground, flag-gated orthophoto, `OPEN_METEO_API_KEY` support); the listing claims nothing unlicensed; the owner decides before open testing (weather) and production (imagery). | P1, P7, P11, P18 |
| Map rendering is slow on low-end phones with real farm geometry. | One engine wrapper, frame times measured on the slowest API 29 Test Lab device with synthetic large blocks. | P7, P11 |
| An agent fires a real write (listing, message, lead, report) from CI or screenshots. | Fixture seam only, network denied in screenshot runs, an unfired-write checklist in each hardening, the owner's first send recorded. | P13–P17 |
| Play rejects a release with user-generated or AI content and no in-app reporting. | P14.7 and P15.6 before social surfaces reach open testing; P18.1b/c for AI answers before production. | P14, P15, P18 |
| Phones without Play services get no push. | Degrade gracefully, SSE refresh in the foreground, measure the share (`push_unavailable`, Q36) and revisit decision 6. | P10 |
| Data safety or the privacy notice disagrees with what the app does. | Data safety derived from the merged manifest, release SDKs and the usage vocabulary, checked against the live notice and the Console export. | P10, P18 |
| The owner is the single bottleneck for the phone, consoles, flags and first sends. | One numbered script per phase, Test Lab for the matrix, every subphase shippable without owner action, sessions end instead of waiting. | all |
| Production cannot be rolled back (Play never serves a lower version code). | A rehearsed halt on the beta track (and optionally at 20%), a staged ladder with crash-free gates. | P18 |
| Decrypted personal data cached on a lost or sold phone. | Encrypted `ResponseCache`, the exclusion allowlist, backup off, wipe on sign-out, recents cover on farm-profile screens. | P4, P17 |
| Server work Android needs is owned elsewhere (tracker routes #2948). | P17 exits without P17.4c; it is the one row allowed to stay "held for the server" at P18's gate, with a dated owner ruling. | P17, P18 |

---

## Open questions for the owner

Gathered from every phase file and from DECISIONS.md "Still open", de-duplicated. "Source" names the phase files
that ask it (Pn Qk = phase n, question k). Items marked **DECISIONS** are on DECISIONS.md's still-open list. Once
answered, record the answer with its date in DECISIONS.md and correct the phase file in the same PR.

### A. Store, signing, release

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q1 | Which legal entity publishes on Play (owns the D-U-N-S and the organisation account)? | The same legal entity that sells the iOS app; request the D-U-N-S today. | P0.3b | P0 Q1 |
| Q2 | How does the first manual upload get a signed bundle? | One-off dispatch keeping the signed AAB as a workflow artifact for at most one day. | P0.3b | P0 Q2 |
| Q3 | Which Firebase/Google Cloud project for Test Lab and FCM, on which plan? | One dedicated project (e.g. `agrent-mobile`) owned by the organisation, not inside `hazel-design-419410`, on Blaze with a budget alert; the Play upload service account lives there too. | P0.2c owner step, P1.4c | P0 Q3, P1 Q2 |
| Q4 | Add API 36 to Test Lab? | Keep 29/33/35; add 36 once Test Lab has a stable image. | nothing (P0.2c) | P0 Q4 |
| Q5 | Version numbers? | `0.1.0` now, `0.x` through testing, `1.0.0` at production, independent of iOS. | P0.3a | P0 Q5 |
| Q6 | Upload-key custody? | Owner generates it locally (`scripts/make-upload-key.sh`), keeps it in a password manager; no agent holds it. | P0.3b | P0 Q6 |
| Q7 | Play's pre-launch report? | On, never given credentials. | P0.3b | P0 Q7 |
| Q8 | Internal testers? | Only the owner until P10.3. | P0.3b | P0 Q8 |
| Q9 | Where does the release Firebase config live? | One secret `FIREBASE_ANDROID_CONFIG` in the `play` environment, written to a gitignored file at build time. | P10.1a, P10.3 | P10 Q9 |
| Q10 | Reviewer account for Play review (and for the user-content review)? | Owner creates a dedicated Google account on a synthetic demo farm; credentials only in Play Console → App access; messaging reachable from P14; rotated after review. | P10.3, P14.8 | P10 Q6, P14 Q6 |
| Q11 | Open-testing countries and size? | Bulgaria only, no cap. | P10.3 | P10 Q8 |
| Q12 | Open testing while «Начало» still shows «Предстои»? | Yes; the listing describes only what works. | P10.3 | P10 Q7 |
| Q13 | Promote P14 to open testing before `assetlinks.json` is live? | Allow it; P14.8 re-checks. | P14.8 | P14 Q5 |
| Q14 | The staged-rollout ladder? | 20% → 50% → 100%, ≥ 48 h each, Bulgaria, gated on Sentry crash-free ≥ 99.5%, Play vitals < 1.09% crashes / 0.47% ANRs, no new crash cluster. | P18.4a–c | P18 Q1 |
| Q15 | If Play refuses a staged first production release? | 100% of Bulgaria only after the beta rehearsal and P18.2 audits are green; the next release is the first staged one. | P18.4a | P18 Q5 |
| Q16 | A halt-and-fix rehearsal in production? | Yes, at 20%, with 1.0.1 carrying only a release-notes change. | P18.4b | P18 Q15 |
| Q17 | The contact email on the listing? | A working role address you control (the `DSA_CONTACT_EMAIL` one is fine), typed only into the Console. | P18.1a | P18 Q6 |
| Q18 | An English listing? | Bulgarian only. | P18.1a | P18 Q7 |
| Q19 | The short description? | «Дневник за растителна защита, задачи и карта на стопанството.» | P18.1a | P18 Q11 |
| Q20 | Insurance enquiry under "financial features"? | Declare none (a lead form; the app sells, lends or holds nothing). | P18.1a | P18 Q10 |
| Q21 | "News app" in App content? | No. | P18.1a | P18 Q12 |
| Q22 | The assistant and its AI provider in Data safety? | "Other user-generated content", collected, processed to answer; provider as a service provider if the contract says so, otherwise shared. | P16 (Data safety), P18.1a | P16 Q3, P18 Q9 |
| Q23 | Test Lab cost at the release gate? | `release-audit.yml` once per release candidate, never per PR. | P18.2a–b | P18 Q13 |
| Q24 | The separate sign-in copy (web and app sessions are separate)? | The three sentences proposed in P18.3a. | P18.3a | P18 Q14 |
| Q25 | Keep the component gallery in release and production builds? | Yes, under Админ → Диагностика, administrators only. | P5.4, P18 | P3 Q6, P18 Q16 |
| Q26 | Ship the diagnostics line in the release build? | Yes on the placeholder until P4, then a small section in «Профил». | P2.6, P5 | P2 Q5 |

### B. Server, push and platform policy

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q27 | May a MECHANISATOR register a phone for push and read «Известия»? | Allow `POST`/`DELETE` on `push-subscriptions` only (P1.3, with a test that every other refused subtree stays refused); keep «Известия» off for the operator until agri-saas #2510. | P1.3, P10.1a (operator branch) | P1 Q1, P10 Q1 |
| Q28 | How is the FCM sender authenticated? | A service-account JSON key as three env vars in `/opt/agrent/.env`, rotated yearly (container recreate). | P1.4c | P1 Q3 |
| Q29 | Open-Meteo licence (free tier is non-commercial)? | The endpoint supports `OPEN_METEO_API_KEY` from day one; decide the commercial plan before P10.3 brings outside users; P19.2a follows the same answer. | P10.3, P19.2a | P1 Q4, P19 Q11 |
| Q30 | Weather alerts (iOS has WeatherKit alerts)? | None on Android (`alertsSupported: false`), recorded in PARITY.md; МЕТЕОАЛАРМ later and separately. | P1.7, P12.3 | P1 Q5 |
| Q31 | Web push (VAPID)? | Keep it off; revisit after production if web-only users ask. | P1.6, P18.3b | P1 Q6, P18 Q8 |
| Q32 | A per-platform kill switch or minimum version? **DECISIONS** | No. Halt the staged rollout and rely on the contract floor (426); build P1.9-B only after an incident shows the halt is not enough; no per-feature flags for it either. | P18.3 | P1 Q7, P2 Q4, P18 Q2, P19 Q10 |
| Q33 | An https App Link for the auth return? | No, unless P4.1 measures Chrome's gesture rule breaking the custom scheme (then P1.9-C). | P4.1b | P1 Q8 |
| Q34 | Fresh account choice: ephemeral browser alone, or also `prompt=select_account`? | The ephemeral browser alone; P1.9-A only if the device script shows a remembered account. | P4.1b | P4 Q2 |
| Q35 | Real passkeys (Credential Manager / WebAuthn), beyond iOS? **DECISIONS** | Do not build; file an issue recording the decision. | P19 | P4 Q5, P19 Q7 |
| Q36 | Measure the share of phones without Play services with a `push_unavailable` usage event (decision 6 revisit)? | Yes: an XS agri-saas change; record the reading under Status. | P10.3, P10.4 | P10 Q5 |
| Q37 | Should Android's contract number move independently of iOS's? | Yes, its own `CONTRACT_VERSION` from 3, raised only when `ContractVersionTest` passes. | P2.6 | P2 Q3 |
| Q38 | On a 426, a notice or a blocking screen? | A non-blocking notice «Тази версия на приложението е твърде стара. Обновете я.» with «Обнови»; queue and cached screens stay readable. | P2.6 | P2 Q1 |
| Q39 | Offer the in-app update while the outbox holds rows when the server refused this version (426)? | Yes, offer the download under the latch; never restart while a save is in flight or a form holds input. | P10.3 | P10 Q4 |
| Q40 | Hilt for dependency injection? | Hilt with KSP; a hand-written `AppGraph` if Hilt cannot build warning-free. | P2.1 (P4.6b relies on it) | P2 Q2 |

### C. Identity, session, shell and design

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q41 | Feature flags on an offline cold launch (iOS #145)? **DECISIONS** | As iOS: off on a cold offline start, last fresh value kept for the process; revisit together with iOS #145. | P4.3a | P4 Q1 |
| Q42 | ResponseCache encryption beyond file-based encryption? **DECISIONS** | Encrypt every entry with an AndroidKeyStore AES-GCM key. | P4.6a | P4 Q3 |
| Q43 | Password-only link-out wording and destination? | P4.5's copy («Влизате с имейл и парола?», «Отвори Agrent в браузъра») and P1.8's URL; wait for a ruling if the web does not link a Google/Microsoft sign-in to a password-only account. | P4.5 | P4 Q4 |
| Q44 | The journal's empty state before «Нов запис» exists? | «Няма записи» alone until P8, then the iOS text verbatim. | P4.7 | P4 Q6 |
| Q45 | An interim account sheet before «Профил»? | A small sheet from the top bar (name, email, «Стопанства», Изход), replaced in P5. | P4.3b | P4 Q7 |
| Q46 | What a МЕХАНИЗАТОР sees in P4? | «Това не е достъпно за механизатори.» with Изход, no journal call, until P9.5. | P4.4a | P4 Q8 |
| Q47 | How should the menu open? | A side drawer from the top-left «Меню» button, button only (no edge swipe), four groups collapsed. | P5.3 | P5 Q1 |
| Q48 | May a notification tap close a screen with unsaved input, and is the wait announced? | Never close it; the tap waits silently until the form is gone (no banner), as iOS #714. | P5.1b, P10.1b | P5 Q2, P10 Q3 |
| Q49 | A first save on the phone may drop the web's fifth tab. | Mirror iOS's merge exactly; change both clients together if wanted. | P5.2 | P5 Q3 |
| Q50 | Sentry project for Android? | A separate `agrent-android` project in the same EU organisation; owner adds the secrets. | P5.4 (release reporting) | P5 Q4 |
| Q51 | A «Изпрати пробен доклад» row under «Диагностика»? | Yes, administrators only. | P5.4, P5.5 | P5 Q5 |
| Q52 | Back on the first screen of a tab other than «Начало»? | Back selects «Начало»; back on «Начало» leaves the app. | P5.1b | P5 Q6 |
| Q53 | May readers rearrange their own bottom bar? | Mirror iOS (admins only); revisit in P17.2. | P5.3 | P5 Q7 |
| Q54 | Draw iOS's lower-left back disc on Android? | Yes on pushed screens and sheets, no top-left arrow; system and predictive back always work. | P3.3, P5.1 | P3 Q1 |
| Q55 | «Слънце» on Android 10–13 (no system contrast setting)? | Automatic only, as iOS; no fourth theme choice. | P3.1 | P3 Q2 |
| Q56 | Show how old a list is? | Match iOS: keep the age in the data, show nothing. | P3.3 | P3 Q3 |
| Q57 | English voice-command names? | Bulgarian only on Android, recorded as a platform difference. | P3.2b | P3 Q4 |
| Q58 | Bundle a typeface if a phone shows Russian letter shapes? | Only if the test shows them: bundle an OFL Roboto/Noto build with Bulgarian forms. | P3.2b, P3.7 (conditional) | P3 Q5 |
| Q59 | Clear Agrent's notifications from the tray at Изход? | Yes, also when a session ends on its own; file the same change for iOS. | P10.1b | P10 Q2 |

### D. Offline and field work

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q60 | Background drain by WorkManager (iOS has none)? | Keep it, recorded in PARITY as an Android addition. | P6.3a | P6 Q1 |
| Q61 | How does the phone reach a local agri-saas for device tests? | Debug build to the laptop's LAN address over plain HTTP, debug-only network config, browser sign-in as a seeded synthetic user; no `adb reverse`, no injected token. | P6.3a, P6.6 | P6 Q2 |
| Q62 | A refused outbox row (iOS keeps it forever)? | Mirror iOS; file an agrent-ios issue for a per-row discard in both apps. | P6.2b, P6.3b | P6 Q3 |
| Q63 | «Прекрати мероприятието» by confirmation, not the undo bar? | Mirror iOS; a named exemption (the confirmation carries the parcel count). | P8.4a | P8 Q1 |
| Q64 | How is a PDF shown? | In-app `PdfRenderer` viewer with «Сподели». | P8.5 | P8 Q2 |
| Q65 | Closing a task with no signal? | Mirror iOS: online only; the line marks carry the offline work. | P9.3a | P9 Q1 |
| Q66 | What a МЕХАНИЗАТОР's menu offers? | The admin hub only (profile, theme, sign-out). | P9.5 | P9 Q2 |
| Q67 | A parcel tap on «Моите задачи» before P11.1? | Keep the tap and the «Предстои» placeholder. | P9.5 | P9 Q3 |
| Q68 | Warm an operator's tasks for offline use? | Yes (`OperatorWarm`, at most 20, only with a connection), an Android addition with an iOS issue. | P9.5 | P9 Q4 |
| Q69 | Count title/description limits in UTF-16 units? | Yes, as the server does; file an iOS issue. | P9.2 | P9 Q5 |
| Q70 | The bulk confirmation's window sentence under assistive technology? | Keep iOS's sentence; file an issue on both apps for «До 20 секунди…» wording. | P9.3b | P9 Q6 |

### E. Map, imagery and parcels

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q71 | Satellite imagery source and licence for MapLibre, with or without labels? **DECISIONS** | MapTiler satellite raster with its attribution, a separate key restricted to `bg.agrent.app` (`MAPTILER_KEY`), no road or place names; production ships only a source with a written licence, and the listing does not claim imagery otherwise. | P7.2a (imagery only), P18.1a | P7 Q1, P18 Q3 |
| Q72 | Keep public imagery on the phone for offline use? | No, as iOS; outlines on the flat ground offline. | P7.2a | P7 Q2 |
| Q73 | What does "approximate location only" do? | Draw the approximate circle, never name a parcel from it; hint «Местоположението е само приблизително. Натиснете, за да разрешите точно.» | P7.4 | P7 Q3 |
| Q74 | Which oldest phone must run the map smoothly? | If none named: the slowest API 29 Test Lab device with a synthetic largest block. | P7.6 | P7 Q4 |
| Q75 | Open the vegetation-index explainer iOS built but cannot open? | Yes, as a bottom sheet; an issue asks iOS to attach its sheet. | P11.4 | P11 Q1 |
| Q76 | The orthophoto licence rule: is the `agro.orthophoto` flag (owner's farm and named testers) the whole gate during open testing, and in the listing? **DECISIONS** | Yes, the flag is the gate as on iOS; no listing claim until the МЗХ licence is written and the flag is on in production. | P11.5, P11.7, P18.1a | P11 Q2, P18 Q4 |
| Q77 | Draw the web's cadastre boundaries overlay? | Not in P11; no in P19 for now. | P19.3f | P11 Q3, P19 Q4 |
| Q78 | Run a «ФБ» number search when the orthophoto is off for the person? | Yes, as iOS. | P11.3b | P11 Q4 |
| Q79 | Show a lessor's name and ЕИК from the farm's own lease in the owners sheet? | Yes, while the sheet is open; never stored, logged or sent to crash reports. | P11.3c | P11 Q5 |
| Q80 | Device script: create a real block «Тест импорт» (then delete it), and provide an account outside the orthophoto cohort? | Yes to both; add a READER test member if no second account exists. | P11.7 | P11 Q6 |
| Q81 | Send an `Idempotency-Key` on the weed-observation create (iOS does not)? | Yes; an issue asks iOS to match. | P11.2a | P11 Q7 |

### F. «Начало», agronomy and weather

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q82 | The weather attribution under a parcel's trend (the server answers for a ~5 km cell)? | «Данни: Open-Meteo, за района на парцела (около 5 км).» | P12.3, P12.5b | P12 Q1 |
| Q83 | Weather for the MECHANISATOR (the server refuses `/weather/` for the role)? | Ask agri-saas to allow the read-only gridded routes for the operator; hide those pieces until then. | P12.3, P12.5a | P12 Q2 |
| Q84 | Scrubbing on the cost-by-type chart (iOS exempts it)? | No exemption (owner ruling 2026-12-03: every chart scrubs). | P12.2b | P12 Q3 |
| Q85 | «Почва» for the MECHANISATOR? | Hide the menu row, as P1.8 recommends. | P12.7 | P12 Q4 |
| Q86 | Gate calendars on `agro.calendar`? | Ungated, as iOS; change both apps together if wanted. | P12.6a | P12 Q5 |
| Q87 | When to ask for location? | When «Начало» first shows a weather block; approximate only; fall back silently to the farm's centre. | P12.3 | P12 Q6 |
| Q88 | Bulgarian words for WMO weather conditions? | The P12.3 list («ясно», «предимно ясно», «облачно», «мъгла», «ръмеж», «дъжд», «сняг», «превалявания», «снеговалеж», «гръмотевици»). | P12.3 | P12 Q7 |
| Q89 | A start-to-first-block budget for «Начало»? | API 29 Test Lab: 2 s warm, 5 s cold; above that an issue, not a block. | P12.8 | P12 Q8 |

### G. Money and market

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q90 | Clear the calculator's crop choice at sign-out (iOS keeps it)? | Clear it with the rest of the per-user state. | P13.1 | P13 Q1 |
| Q91 | The insurance premium preview? | Keep iOS's «Прогноза» estimate from the server's tariff, hidden when the catalogue's engine version is unknown. | P13.6a | P13 Q2 |
| Q92 | The first real promotion lead and insurance enquiry from Android? | No real send in P13.7 unless you choose to; an issue stays open until you do. | P13.7 | P13 Q3 |

### H. Exchange, social and safety

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q93 | The listing form's region: picker or free text? | The oblast picker (server accepts only the 28 codes); an iOS issue to match. | P14.4a | P14 Q1 |
| Q94 | Fulfil, withdraw, retract and block: confirmation or undo bar? | Keep iOS's confirmation for all, as named exceptions (they notify others and cannot be reversed). | P14.4b, P14.6b, P14.7 | P14 Q2 |
| Q95 | Who flips `social.person-blocks`, `social.direct-messages`, `social.farm-registration` and `social.public-profile` for the device scripts? | The owner, from the flag console, for the test accounts' cohort only (person-blocks before P14.8); agents never touch the flag table. | P14.8, P15.7, P17.5 | P14 Q3, P15 Q8, P17 Q10 |
| Q96 | «Моите сигнали» status words and subject names? | «Получен», «В преглед», «С решение», «Отхвърлен»; empty «Нямате изпратени сигнали.»; new kinds «Лично съобщение», «Публикация в канал». | P14.7, P15.6 | P14 Q4, P15 Q5 |
| Q97 | Does sign-out clear the «Не сега» name-prompt skip? | No, keep it per user id, as iOS. | P15.3b | P15 Q1 |
| Q98 | Sign channel media posts with the farm? | Ship as iOS (no farm); agri-saas issue to accept `tenantSlug` on the media route. | P15.4a | P15 Q2 |
| Q99 | May an operator-only person see «Канали» and direct messages? | Hide them (the server's `operator_scope` rule); file the iOS fix. | P15.1a, P15.2a | P15 Q3 |
| Q100 | Direct-message photos and reactions (server has them, iOS does not)? | Mirror iOS (none); one issue for both apps later. | P15.1b | P15 Q4 |
| Q101 | The channel directory's empty text? | «Още няма канали.» | P15.2a | P15 Q6 |
| Q102 | The microphone-denied sentence? | «Нямате разрешение за микрофона. Разрешете го от настройките на приложението.» with «Отвори настройките». | P15.4b | P15 Q7 |

### I. Assistant and documents

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q103 | Assistant keep-alive: is an app-scoped turn enough? **DECISIONS** | No foreground service; if the stream is cut, «Връзката прекъсна, преди отговорът да пристигне. Задайте въпроса отново.»; reconsider only if it happens often (device step 4 measures it). | P16.2 | P16 Q1 |
| Q104 | Reporting an assistant answer in the app (Play AI-content policy)? | Already planned: not in P16; agri-saas P18.1b and «Сигнализирай» on an answer in P18.1c, before production. Confirm. | P18.1b–c | P16 Q2 |
| Q105 | The assistant button on the operator's screen (server refuses the role)? | Hide it; file the iOS issue. | P16.1b | P16 Q4 |
| Q106 | «Изтрий всичко запомнено» and «Изтрий всички разговори»: confirmation or undo? | Keep iOS's question, as named exceptions. | P16.3 | P16 Q5 |
| Q107 | Documents that are neither PDFs nor pictures? | Hand them to another app through the system chooser; no in-app viewer. | P16.4a | P16 Q6 |

### J. Account, administration and machines

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q108 | When will the tracker register ship on the server (agri-saas #2948)? | P17 exits without P17.4c (pure code may merge with no entry point); P17.4c runs the week the routes are live; a dated owner ruling lets it stay "held for the server" at P18's gate. | P17.4c, P18 gate | P17 Q1 |
| Q109 | Farm creation from the phone and the server's email rule? | Resolved by P1.8b (`POST /api/me/farms` resolves the email for bearer sessions); confirm. | P17.1b | P17 Q2 |
| Q110 | Use the undo bar where iOS acts at once or asks (picture removal, member deactivation, unlinking a task machine, removing a tracker)? | Undo bar for all four with the proposed texts; unpublishing keeps iOS's confirmation. | P17.1a, P17.2, P17.4b, P17.4c | P17 Q3 |
| Q111 | The recents cover on API 29–32? | `setRecentsScreenshotEnabled(false)` on 33+; `FLAG_SECURE` on 29–32 only while a farm-profile screen is resumed. | P17.3a | P17 Q4 |
| Q112 | The «picture could not be loaded» sentence? | «Снимката не може да бъде заредена. Проверете връзката и опитайте отново.» | P17.1a | P17 Q5 |
| Q113 | Stop an administrator deactivating themselves? | Mirror iOS (no client guard). | P17.2 | P17 Q6 |
| Q114 | One idempotency key per submission for machine links, new machines and trackers? | Yes; file the iOS issue. | P17.4a–c | P17 Q7 |
| Q115 | How is the device milestone's machine alert produced? | The owner uses the simulated position source on a test farm (or a real tracked machine); agents never trigger it. | P17.5 | P17 Q8 |
| Q116 | Brand media on the public profile? | Mirror iOS (none); one issue for both apps. | P17.3b | P17 Q9 |

### K. Later and beyond iOS (P19)

| # | Question | Recommended default | Blocks | Source |
|---|---|---|---|---|
| Q117 | Build map weather overlays (wind, isobars, clouds, rain) from a server grid? **DECISIONS** | Yes, after production, unless the licence (Q29) or the grid's quota rules it out; record the dated answer in DECISIONS.md first. | P19.2a–c | P19 Q12 |
| Q118 | Should a MECHANISATOR see the wind on the block map? | Keep it refused for now (consistent with Q83). | P19.2a, P19.2c | P19 Q1 |
| Q119 | Calendar overrides have no web page. | File the agri-saas issue; use the iPhone until it ships; nothing on Android. | P19.1 | P19 Q2 |
| Q120 | A row in «Админ» linking to the web consoles on the platform farm? | No row. | P19.1 | P19 Q3 |
| Q121 | Which Android-only candidates to build? | «Моите устройства» yes; web export link yes; more App Links yes; home-screen widget only if you would use it; offline basemap pack no; cadastre overlay no for now. | P19.3a–f | P19 Q4 |
| Q122 | Revoking a session: confirmation or undo bar? | Confirmation, as a named exception (cannot be restored). | P19.3a | P19 Q5 |
| Q123 | Name the phone in «Моите устройства»? | Send the user agent `Agrent/<version> (Android <release>)`, no device identifier. | P19.3a | P19 Q6 |
| Q124 | Wording when the wind forecast is up to 3 h old? | Reuse P12.3's stale wording if it has one; otherwise nothing. | P19.2b | P19 Q8 |
| Q125 | What the widget shows? | Up to three of today's tasks (title and block), the pending-sync count, the "as of" time, «Данните са от {weekdayDay}. Отворете приложението, за да се обновят.» when older than a day; the operator's queue for an operator. | P19.3d | P19 Q9 |

---

## Status

Sessions maintain this section only. One row per merged subphase; dates in UTC.

**Current:** roadmap written 2026-12-10; no subphase started. Owner track: D-U-N-S request and organisation Play
account not yet started.

### Play account and tracks

| Item | Date | Evidence |
|---|---|---|
| D-U-N-S requested | — | |
| Organisation account verified | — | |
| App `bg.agrent.app` created | — | |
| First internal release | — | |
| Open testing (P10.3) | — | |
| Production 1.0.0 (P18.4) | — | |

`ladder: not started`

### Subphases merged

| Subphase | PR | Merged | Notes |
|---|---|---|---|
| — | | | |

### Server ledger (recorded by P1 sessions and P1.10)

| Item | State | Date read | Evidence |
|---|---|---|---|
| P1.1–P1.8b | planned | — | |
| P1.9 A / B / C | not triggered | — | |
| P18.1b, P18.3b, P19.2a | planned | — | |
| agri-saas #2948 tracker routes | not live at `c001ef6` | 2026-12-10 | `src/generated/route-inventory.json` |

### Release decisions

| Decision | Date | Notes |
|---|---|---|
| P10 open-testing promotion (version code, track, non-GMS reading) | — | |
