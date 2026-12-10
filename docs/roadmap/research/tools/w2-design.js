export const meta = {
  name: 'android-roadmap-skeleton',
  description: 'Three competing Android phase orderings, judged, then synthesized into one skeleton with a coverage matrix',
  phases: [
    { title: 'Propose', detail: 'foundations-first, field-value-first, iOS-replay' },
    { title: 'Judge', detail: 'two independent judges score all three' },
    { title: 'Synthesize', detail: 'winner + grafts, every inventory feature mapped' },
  ],
}

const S = '/home/user/agrent-android/docs/roadmap/research'

const CONTEXT = `CONTEXT. You are planning a native ANDROID app (Kotlin + Jetpack Compose, repo /home/user/agrent-android — today a 718-line auth+journal skeleton from 2026-09-20, never run on a device) that must MIRROR the Agrent iOS app (/home/user/agrent-ios, SwiftUI, ~95k lines, 216 test files, shipping to TestFlight after every merge). Server/API: agri-saas (/home/user/agri-saas). A full read-only inventory has been made. READ ${S}/digest.md IN FULL FIRST (it is the compact catalogue: every iOS feature with size, platform APIs, Android approach and dependencies; cross-cutting concerns; traps already paid for; the iOS test/CI/guard system; the iOS decision record with owner rulings and the iOS P-phase history; server readiness for Android; the web page list mapped to iOS; what the installed PWA already does on Android). Full detail per area is in ${S}/inventory/<slug>.json (slugs: api-core, locations, field-work, shell-design, identity-admin, market, social-ai-content, agronomy, tests-ci, docs, server-android, web-pages, web-pwa) — grep them when the digest is not enough. Do not modify any repository.

THE ROADMAP MUST: be organised as phases → subphases; give EVERY phase a final HARDENING subphase (iOS learned this the hard way — see its phase history); plan test coverage per subphase (the Android counterparts of iOS's wire-decode-against-recorded-fixtures tests, route-contract test, source-reading guard tests with positive controls, behavioural tests, UI tests via a debug-only fixture seam, accessibility screenshots); respect the house rules the iOS CLAUDE.md states (server contract from the spec, ClientHeader on every request, no disk HTTP cache except a user+farm-keyed response cache, every built path exists on the server, outward-facing writes ship unfired, synthetic fixtures only — public repo, sign-out resets per-user state, Bulgarian UI with UserMessage copy, branch → PR → CI → merge, a store upload after each merge); and assume execution by AI coding agents working one subphase per session, with a human owner who answers questions and holds the only physical devices and store accounts. Sizes: S <1 day, M 1-3 days, L ~1 week, XL >1 week (agent-assisted).`

const PHASE_SCHEMA = {
  type: 'object',
  properties: {
    angle: { type: 'string' },
    thesis: { type: 'string' },
    phases: { type: 'array', items: { type: 'object', properties: {
      id: { type: 'string' }, title: { type: 'string' }, goal: { type: 'string' }, whyNow: { type: 'string' },
      subphases: { type: 'array', items: { type: 'object', properties: {
        id: { type: 'string' }, title: { type: 'string' }, scope: { type: 'string' },
        inventoryFeatures: { type: 'array', items: { type: 'string' } },
        serverDeps: { type: 'array', items: { type: 'string' } },
        size: { type: 'string' } }, required: ['id', 'title', 'scope', 'inventoryFeatures', 'serverDeps', 'size'] } },
      hardening: { type: 'object', properties: { id: { type: 'string' }, focus: { type: 'array', items: { type: 'string' } } }, required: ['id', 'focus'] },
      exitCriteria: { type: 'array', items: { type: 'string' } },
      deviceMilestone: { type: 'string' },
      dependsOn: { type: 'array', items: { type: 'string' } } },
      required: ['id', 'title', 'goal', 'whyNow', 'subphases', 'hardening', 'exitCriteria', 'deviceMilestone', 'dependsOn'] } },
    crossPhaseRules: { type: 'array', items: { type: 'string' } },
    risks: { type: 'array', items: { type: 'object', properties: { risk: { type: 'string' }, mitigation: { type: 'string' }, phase: { type: 'string' } }, required: ['risk', 'mitigation', 'phase'] } },
    openQuestions: { type: 'array', items: { type: 'object', properties: {
      question: { type: 'string' }, why: { type: 'string' }, options: { type: 'array', items: { type: 'string' } }, recommended: { type: 'string' },
      blocks: { type: 'array', items: { type: 'string' } }, scopeShaping: { type: 'boolean' } },
      required: ['question', 'why', 'options', 'recommended', 'blocks', 'scopeShaping'] } },
  },
  required: ['angle', 'thesis', 'phases', 'crossPhaseRules', 'risks', 'openQuestions'],
}

const ANGLES = [
  { key: 'A', name: 'foundations-first (risk retirement)', brief: 'Retire the expensive-to-change risks first: package id, signing, Play account/testing track, CI with the Android guard suite, contract tests, ClientHeader, auth/session/multi-farm, offline outbox and response cache, design tokens, the fixture seam — so every later feature phase is cheap and uniform. Features come after the platform is provably right.' },
  { key: 'B', name: 'field-value-first (a real phone early)', brief: 'Get a signed build onto a real Android phone in the owner\'s hands in the first phase, then deliver what a farmer in a field needs most, in order (journal/treatments with offline, map of parcels, tasks, dashboard), building infrastructure just-in-time inside the phase that first needs it. Social, assistant, admin and market come later.' },
  { key: 'C', name: 'iOS-replay (follow the path iOS walked)', brief: 'Follow the order and P-phase structure iOS actually shipped in (from its decision record), compressing it because the contract and lessons are already known, so that Android parity can be tracked phase-for-phase against iOS and every iOS hardening lesson is applied at the same point it was learned.' },
]

phase('Propose')
const proposals = await parallel(ANGLES.map(a => () => agent(
  `${CONTEXT}\n\nYOUR ANGLE: ${a.name}. ${a.brief}\n\nPropose a complete phase skeleton from this angle (do not hedge toward the other angles — the judges need a clean contrast). Cover EVERY iOS feature in the digest (or explicitly place it in a final "later / beyond" bucket with a reason), plus the server-side dependencies (as subphases or serverDeps — e.g. push transport, assetlinks.json, client header acceptance) and the store/distribution work. Use ids P0, P1, … and subphase ids P0.1, …; the last subphase of every phase is its hardening subphase (put its id in hardening.id and ALSO list it in subphases). For each phase give a deviceMilestone (what the owner can do on a real phone at the end). List open questions the owner must answer, marking scopeShaping=true for any whose answer would add, remove or reorder phases.`,
  { label: 'propose:' + a.key, phase: 'Propose', schema: PHASE_SCHEMA })))

const JUDGE_SCHEMA = {
  type: 'object',
  properties: {
    scores: { type: 'array', items: { type: 'object', properties: {
      proposal: { type: 'string' }, coverage: { type: 'number' }, riskOrder: { type: 'number' }, earlyDeviceValue: { type: 'number' },
      testability: { type: 'number' }, agentExecutability: { type: 'number' }, processFit: { type: 'number' }, total: { type: 'number' },
      strengths: { type: 'array', items: { type: 'string' } }, weaknesses: { type: 'array', items: { type: 'string' } } },
      required: ['proposal', 'coverage', 'riskOrder', 'earlyDeviceValue', 'testability', 'agentExecutability', 'processFit', 'total', 'strengths', 'weaknesses'] } },
    winner: { type: 'string' },
    grafts: { type: 'array', items: { type: 'string' } },
    missingFromAll: { type: 'array', items: { type: 'string' } },
  },
  required: ['scores', 'winner', 'grafts', 'missingFromAll'],
}

const named = proposals.map((p, i) => p ? { key: ANGLES[i].key, ...p } : null).filter(Boolean)
log(`${named.length}/3 proposals returned`)
const proposalsText = JSON.stringify(named, null, 1)

phase('Judge')
const LENSES = [
  'You are a skeptical Android tech lead who has shipped offline-first field apps. Weight riskOrder, testability and agentExecutability most.',
  'You are the product owner\'s advocate: a Bulgarian farm operator must get value on a real phone early, the iOS parity ledger must stay legible, and nothing iOS learned may be relearned. Weight earlyDeviceValue, coverage and processFit most.',
]
const judgments = await parallel(LENSES.map((lens, i) => () => agent(
  `${CONTEXT}\n\n${lens}\n\nScore each of the three proposals below 0-10 on coverage (every inventory feature placed; check against the digest), riskOrder (expensive-to-reverse decisions and unknowns retired early: package id, signing, push transport, map SDK, outbox correctness, contract drift), earlyDeviceValue, testability (does each subphase have a clear, automatable proof?), agentExecutability (subphases sized and bounded so one agent session can finish one), processFit (iOS house rules, store upload after merge, parity bookkeeping). total = sum. Name the winner, the specific grafts worth taking from the runners-up, and anything missing from all three (check the digest's traps, server changes, PWA coexistence and test-system sections).\n\nPROPOSALS:\n${proposalsText}`,
  { label: 'judge:' + (i + 1), phase: 'Judge', schema: JUDGE_SCHEMA })))

const SYNTH_SCHEMA = {
  type: 'object',
  properties: {
    ...PHASE_SCHEMA.properties,
    coverage: { type: 'array', items: { type: 'object', properties: {
      slug: { type: 'string' }, feature: { type: 'string' }, placement: { type: 'string' }, note: { type: 'string' } },
      required: ['slug', 'feature', 'placement', 'note'] } },
    serverWork: { type: 'array', items: { type: 'object', properties: {
      change: { type: 'string' }, repo: { type: 'string' }, blocksSubphase: { type: 'string' }, size: { type: 'string' } },
      required: ['change', 'repo', 'blocksSubphase', 'size'] } },
    rationale: { type: 'string' },
  },
  required: [...PHASE_SCHEMA.required, 'coverage', 'serverWork', 'rationale'],
}

phase('Synthesize')
const synth = await agent(
  `${CONTEXT}\n\nYou are the synthesizer. Below are three proposals and two judges' scores. Produce the FINAL phase skeleton: start from the judges' winner, apply the grafts both judges endorse (and any single-judge graft you agree with, saying why in rationale), and fix everything listed as missing. Then build the coverage matrix: for EVERY feature in EVERY area of the digest (api-core, locations, field-work, shell-design, identity-admin, market, social-ai-content, agronomy) emit {slug, feature (exact digest name), placement (a subphase id, or "beyond-ios" / "web-only" / "out-of-scope"), note}. Do it by reading the inventory JSON feature lists, not from memory — a feature missing from the matrix is a defect. serverWork lists every agri-saas (or other repo) change Android needs with the subphase it blocks. Keep ids P0.. and P0.1..; every phase's last subphase is its hardening subphase. Merge and de-duplicate the open questions from all proposals, keep scopeShaping flags, and order them most-blocking first.\n\nPROPOSALS:\n${proposalsText}\n\nJUDGMENTS:\n${JSON.stringify(judgments.filter(Boolean), null, 1)}\n\nWhen done, ALSO write the full result as pretty JSON to ${S}/skeleton.json, then return it.`,
  { label: 'synthesize', phase: 'Synthesize', schema: SYNTH_SCHEMA })

return {
  judges: judgments.filter(Boolean).map(j => ({ winner: j.winner, totals: j.scores.map(s => `${s.proposal}:${s.total}`), grafts: j.grafts, missingFromAll: j.missingFromAll })),
  phases: synth ? synth.phases.map(p => ({ id: p.id, title: p.title, goal: p.goal, subphases: p.subphases.map(s => `${s.id} ${s.title} [${s.size}]`), deviceMilestone: p.deviceMilestone })) : null,
  coverageCount: synth ? synth.coverage.length : 0,
  placements: synth ? synth.coverage.reduce((m, c) => { const k = /^P\d/.test(c.placement) ? 'phased' : c.placement; m[k] = (m[k] || 0) + 1; return m }, {}) : null,
  serverWork: synth ? synth.serverWork.map(s => `${s.repo}: ${s.change} → ${s.blocksSubphase} [${s.size}]`) : null,
  openQuestions: synth ? synth.openQuestions.map(q => `${q.scopeShaping ? '[SCOPE] ' : ''}${q.question} (rec: ${q.recommended}; blocks ${q.blocks.join(',')})`) : null,
}
