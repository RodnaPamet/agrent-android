export const meta = {
  name: 'android-roadmap-detail',
  description: 'Write each Android phase in full (subphases, tests, agent prompts, hardening), review with three critics, revise, then write the ROADMAP.md index',
  phases: [
    { title: 'Write', detail: 'one writer per phase → docs/roadmap/phases/P*.md' },
    { title: 'Review', detail: 'coverage, test rigour, prompt executability' },
    { title: 'Revise', detail: 'per-phase fixes from the critics' },
    { title: 'Index', detail: 'ROADMAP.md' },
  ],
}

const R = '/home/user/agrent-android/docs/roadmap'
const PHASES = args

const CONTEXT = `CONTEXT. You are writing part of the roadmap for a native ANDROID app (Kotlin + Jetpack Compose, repo /home/user/agrent-android) that must MIRROR the Agrent iOS app (/home/user/agrent-ios — read its CLAUDE.md, which is also in your context, for house rules). Server/API: agri-saas (/home/user/agri-saas). Inputs, all under ${R}:
- DECISIONS.md — the OWNER'S DECISIONS. They override everything else. Note in particular: full iOS parity; package id bg.agrent.app; minSdk 29; MapLibre; Sentry EU; Material 3 with Agrent tokens; adaptive single-pane; organisation Play account still to be created; open testing after P10; report-and-block on Android first; NO Sign in with Apple; password-only accounts get a link-out to the web; server weather endpoint; one owner phone + Firebase Test Lab; the iOS «Ключове за достъп» are invitation codes, NOT passkeys.
- research/skeleton.json — the agreed phase skeleton (phases, subphases, scope, inventoryFeatures, serverDeps, exit criteria, device milestones, crossPhaseRules, risks, coverage matrix, serverWork).
- research/digest.md and research/inventory/<slug>.json — the full iOS/web/server inventory (features with iOS files, endpoints, rules and iOS test files; traps; the iOS test/CI/guard catalogue in tests-ci.json; owner rulings in docs.json; server readiness in server-android.json; PWA lessons in web-pwa.json).
Read code in agrent-ios / agri-saas when you need precision; never guess an endpoint, a rule or a file path. Execution model: AI coding agents run ONE subphase per session from the prompt you write; one human owner answers questions, holds the only phone and the store accounts. Write in plain, precise English; Bulgarian UI strings verbatim.`

const FORMAT = `PHASE FILE FORMAT (Markdown):
# <Pn> — <title>
Header table: goal · depends on · device milestone · owner decisions applied (by number from DECISIONS.md) · size total.
## Why this phase, why now  (short)
## Subphases  — for EACH subphase (keep the skeleton's ids; you may split an XL into a/b slices or add one if coverage demands it, say why):
### <Pn.m> — <title>  [size]
- **Goal** (1–3 sentences)
- **Mirrors** — the iOS files/types (repo-relative paths) and the iOS tests that hold the behaviour; inventory feature names covered
- **Server dependencies** — agri-saas items that must be LIVE first (or "none")
- **Deliverables** — Android modules/packages/files to create or change
- **Rules carried over** — the non-obvious iOS/web rules and traps this subphase must honour (cite the inventory/iOS source)
- **Tests** — a table: test class · kind (JVM unit / Robolectric / Compose UI / screenshot / source guard / contract / instrumented) · what it asserts · positive control or mutation that proves it can fail. Name fixtures (synthetic only — public repo).
- **Exit criteria** — checkable statements
- **Agent prompt** — a fenced \`\`\`text block, SELF-CONTAINED: what to read first (exact paths), what to build, the tests to write, the commands to run (./gradlew check etc.), the branch/PR routine (branch → PR → CI green → squash-merge → Play internal upload, once those exist), bookkeeping (PARITY.md row, issues for deferred scope, never a closing keyword for partial work), what NOT to do, and when to stop and ask the owner.
The LAST subphase is the HARDENING subphase. It must contain: a checklist of what is re-verified (contract drift, guards' positive controls, error/empty/offline states, accessibility with TalkBack and font scale, sunlight theme, low-memory process death, sign-out reset, Sentry, Test Lab smoke), the iOS hardening lessons that apply (from docs.json iosPhaseHistory), issues to file, and a NUMBERED OWNER DEVICE SCRIPT (steps on the owner's one phone with the expected result for each) that the agent prepares and the owner runs.
## Phase exit criteria
## Open questions for the owner  (only what is genuinely unresolved, each with a recommended default)`

const SUMMARY_SCHEMA = {
  type: 'object',
  properties: {
    phase: { type: 'string' }, file: { type: 'string' },
    subphases: { type: 'array', items: { type: 'string' } },
    testCount: { type: 'number' }, promptCount: { type: 'number' },
    openQuestions: { type: 'array', items: { type: 'string' } },
    deviations: { type: 'array', items: { type: 'string' } },
  },
  required: ['phase', 'file', 'subphases', 'testCount', 'promptCount', 'openQuestions', 'deviations'],
}

const fileFor = p => `${R}/phases/${p.id}.md`

phase('Write')
const written = await pipeline(PHASES, p => agent(
  `${CONTEXT}\n\nYOUR PHASE: ${p.id} — ${p.title}. Read its entry in research/skeleton.json (and the crossPhaseRules, risks and serverWork that touch it), every inventory feature it covers (look them up in the inventory JSON for iOS files, endpoints, rules and iOS tests), DECISIONS.md, and the relevant iOS code. Then write the phase file to ${fileFor(p)} (mkdir -p ${R}/phases). Be exhaustive within the phase: every covered inventory feature must appear in some subphase's Mirrors line; every iOS test file named for those features must map to an Android test. Do not touch any other file.\n\n${FORMAT}\n\nReturn a summary: deviations = every place you departed from the skeleton (split, merged, moved, added) and why.`,
  { label: 'write:' + p.id, phase: 'Write', schema: SUMMARY_SCHEMA }))

const ok = written.filter(Boolean)
log(`${ok.length}/${PHASES.length} phase files written`)

const FINDINGS_SCHEMA = {
  type: 'object',
  properties: {
    findings: { type: 'array', items: { type: 'object', properties: {
      phase: { type: 'string' }, subphase: { type: 'string' }, severity: { type: 'string', enum: ['blocker', 'major', 'minor'] },
      problem: { type: 'string' }, fix: { type: 'string' } }, required: ['phase', 'subphase', 'severity', 'problem', 'fix'] } },
    crossPhase: { type: 'array', items: { type: 'string' } },
  },
  required: ['findings', 'crossPhase'],
}

const CRITICS = [
  { key: 'coverage', brief: `COVERAGE AND CONSISTENCY. Check against research/skeleton.json coverage (all 219 features) and the inventory: every inventory feature placed in-scope appears in exactly one subphase's Mirrors line; every serverWork item appears in P1 and as a dependency where it blocks; DECISIONS.md is applied everywhere (flag any Sign in with Apple, any passkey treatment of access keys, minSdk other than 29, package id other than bg.agrent.app, Google Maps, Crashlytics, portrait lock); dependencies between phases are acyclic and ordered; ids are consistent; no feature is built twice.` },
  { key: 'tests', brief: `TEST RIGOUR. For every subphase: are the tests specific (named classes, concrete assertions), do source guards carry positive controls / mutation proofs, are wire types tested against recorded synthetic fixtures, is the route-contract test extended when a path is added, is every iOS test file for the covered features mirrored (check inventory iosTests), are offline/error/empty states and accessibility tested, does every hardening subphase include a numbered owner device script with expected results and a Test Lab smoke. Flag vague tests ("test the screen") as major.` },
  { key: 'prompts', brief: `PROMPT EXECUTABILITY. Read every agent prompt as the agent that will run it in a fresh session with no other context: is it self-contained (exact paths to read, what to build, tests, commands, branch/PR/store-upload routine, bookkeeping, stop-and-ask conditions)? Is it sized for one session (flag anything that is really L/XL without slicing)? Does it reference artefacts that do not exist yet at that point in the sequence? Does it respect the house rules (ClientHeader stamping, no disk HTTP cache, synthetic fixtures, outward-facing writes ship unfired, Bulgarian copy via UserMessage, SessionReset registration, never a closing keyword for partial work)?` },
]

phase('Review')
const reviews = await parallel(CRITICS.map(c => () => agent(
  `${CONTEXT}\n\nYou are a critic. Read EVERY file in ${R}/phases/ (P0.md … P19.md). Lens: ${c.brief}\nReport concrete findings with the exact fix; do not edit any file.`,
  { label: 'review:' + c.key, phase: 'Review', schema: FINDINGS_SCHEMA })))

const allFindings = reviews.filter(Boolean).flatMap(r => r.findings)
const crossPhase = reviews.filter(Boolean).flatMap(r => r.crossPhase)
log(`${allFindings.length} findings (${allFindings.filter(f => f.severity === 'blocker').length} blockers), ${crossPhase.length} cross-phase notes`)

phase('Revise')
const byPhase = PHASES.map(p => ({ p, fs: allFindings.filter(f => f.phase === p.id || f.phase.startsWith(p.id + '.')) })).filter(x => x.fs.length)
const revised = await pipeline(byPhase, x => agent(
  `${CONTEXT}\n\n${FORMAT}\n\nRevise ${fileFor(x.p)} (phase ${x.p.id} — ${x.p.title}) to resolve these critic findings. Verify each finding against the sources before applying it; if a finding is wrong, leave the text and say why. Edit only this file.\n\nFINDINGS:\n${JSON.stringify(x.fs, null, 1)}\n\nCROSS-PHASE NOTES (apply only what concerns this phase):\n${JSON.stringify(crossPhase, null, 1)}`,
  { label: 'revise:' + x.p.id, phase: 'Revise', schema: { type: 'object', properties: { applied: { type: 'number' }, rejected: { type: 'array', items: { type: 'string' } } }, required: ['applied', 'rejected'] } }))

phase('Index')
const index = await agent(
  `${CONTEXT}\n\nWrite ${R}/../../ROADMAP.md (that is /home/user/agrent-android/ROADMAP.md) — the INDEX of the Android roadmap. Read DECISIONS.md, research/skeleton.json and every phases/P*.md. Contents: one-paragraph purpose (mirror iOS; full parity; decisions link); how to use it (one subphase = one agent session; copy the subphase's prompt; hardening closes each phase; owner device scripts); a phase table (id, title, goal, depends on, device milestone, size, link to phases/Pn.md); the critical path and what can run in parallel (P1 server track); the release milestones (internal track from P0, open testing after P10, production at P18); the agri-saas dependency table (change, blocks, size); cross-phase rules (from skeleton crossPhaseRules, updated to the decisions); top risks; a consolidated "Open questions for the owner" list gathered from every phase file and DECISIONS.md, de-duplicated, each with the recommended default and the phase it blocks. Also replace /home/user/agrent-android/README.md's opening so it points to ROADMAP.md and states that the README's 2026-09-20 plan is superseded (keep the rest of the README below a "Historical: the 2026-09-20 plan" heading). Return the consolidated open questions.`,
  { label: 'index', phase: 'Index', schema: { type: 'object', properties: { openQuestions: { type: 'array', items: { type: 'object', properties: { question: { type: 'string' }, recommended: { type: 'string' }, blocks: { type: 'string' } }, required: ['question', 'recommended', 'blocks'] } } }, required: ['openQuestions'] } })

return {
  written: ok.map(w => `${w.phase}: ${w.subphases.length} subphases, ${w.testCount} tests, ${w.promptCount} prompts; deviations ${w.deviations.length}`),
  missing: PHASES.filter((p, i) => !written[i]).map(p => p.id),
  findings: { total: allFindings.length, blockers: allFindings.filter(f => f.severity === 'blocker').length, major: allFindings.filter(f => f.severity === 'major').length },
  revised: revised.map((r, i) => r ? `${byPhase[i].p.id}: applied ${r.applied}, rejected ${r.rejected.length}` : `${byPhase[i].p.id}: FAILED`),
  openQuestions: index ? index.openQuestions : null,
}
