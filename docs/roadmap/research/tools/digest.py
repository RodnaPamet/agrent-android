import json, os, sys, glob
INV = '/tmp/claude-0/s/760406529356/scratchpad/inventory'
out = []
def w(s=''): out.append(s)
def short(s, n=220):
    s = ' '.join(str(s).split())
    return s if len(s) <= n else s[:n-1] + '…'
areas = ['api-core','locations','field-work','shell-design','identity-admin','market','social-ai-content','agronomy']
w('# Inventory digest (generated; full detail in inventory/<slug>.json)')
for slug in areas:
    p = f'{INV}/{slug}.json'
    if not os.path.exists(p): w(f'\n## {slug} — MISSING'); continue
    d = json.load(open(p))
    w(f"\n## {slug}: {d.get('area','')}\n{short(d.get('summary',''), 900)}")
    w('\n### Features (name [size] — platform APIs → android approach; deps; gating; #endpoints/#rules/#tests)')
    for f in d['features']:
        eps = len(f.get('endpoints', [])); rules = len(f.get('rules', [])); tests = len(f.get('iosTests', []))
        w(f"- **{f['name']}** [{f['size']}] — {short(', '.join(f.get('iosPlatformApis', [])) or 'no special APIs', 120)} → {short(f.get('androidApproach',''), 260)}; deps: {short(', '.join(f.get('dependsOn', [])) or '-', 160)}; gating: {short(f.get('roleOrFlagGating','') or '-', 100)}; {eps} endpoints / {rules} rules / {tests} test files")
    w('\n### Cross-cutting')
    for c in d.get('crossCutting', []): w(f'- {short(c, 300)}')
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
p = f'{INV}/tests-ci.json'
if os.path.exists(p):
    d = json.load(open(p))
    w(f"\n## tests-ci\n{short(d['summary'], 900)}\n\n### Test categories")
    for c in d['testCategories']: w(f"- {c['category']} (~{c['approxCount']}): {short(c['description'],200)} → {short(c['androidEquivalent'],200)} [{short(c['androidToolchain'],120)}]")
    w('\n### CI jobs')
    for c in d['ciJobs']: w(f"- {c['name']} ({c['workflowFile']}, {short(c['trigger'],60)}): {short(c['whatItChecks'],200)} → {short(c['androidPort'],200)}")
    w('\n### Guards')
    for g in d['guards']: w(f"- {g['name']}: {short(g['rule'],180)} [{short(g['mechanism'],100)}] → {short(g['androidPort'],180)}")
    w(f"\n### Fixtures & seam\n{short(d['fixturesAndSeam'], 1200)}\n\n### Release pipeline\n{short(d['releasePipeline'], 1500)}")
    w('\n### Test files by area')
    for a in d['testFilesByArea']: w(f"- {a['area']}: {len(a['files'])} files")
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
else: w('\n## tests-ci — MISSING')
p = f'{INV}/docs.json'
if os.path.exists(p):
    d = json.load(open(p))
    w(f"\n## docs (iOS decision record)\n{short(d['summary'], 900)}\n\n### Owner rulings")
    for r in d['ownerRulings']: w(f"- {r['date']}: {short(r['ruling'],220)} — Android: {short(r['androidRelevance'],160)}")
    w('\n### iOS phase history')
    for ph in d['iosPhaseHistory']: w(f"- {ph['phase']} {ph['title']}: {short(ph['summary'],220)} | hardening: {short(ph['hardeningLessons'],220)}")
    w('\n### Known unverified')
    for k in d['knownUnverified']: w(f'- {short(k, 220)}')
    w('\n### Design decisions')
    for dd in d['designDecisions']: w(f"- {short(dd['decision'],160)} — why: {short(dd['why'],140)} — Android: {short(dd['androidImplication'],160)}")
    w('\n### Parity gaps')
    for g in d['parityGaps']: w(f'- {short(g, 200)}')
    w('\n### Process rules')
    for r in d['processRules']: w(f'- {short(r, 220)}')
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
else: w('\n## docs — MISSING')
p = f'{INV}/server-android.json'
if os.path.exists(p):
    d = json.load(open(p))
    w(f"\n## server-android\n{short(d['summary'], 900)}\n\n### Touchpoints")
    for t in d['touchpoints']: w(f"- [{t['status']}] {t['topic']}: {short(t['androidAction'],240)} (ev: {short(t['evidence'],120)})")
    w('\n### Server changes needed')
    for c in d['serverChangesNeeded']: w(f"- [{c['size']}] {short(c['change'],200)} — why: {short(c['why'],160)} — blocks: {short(c['blocksPhase'],80)}")
    sk = d['androidSkeleton']
    for k in ['keep','rewrite','staleVsIos','toolchainNotes']:
        w(f'\n### Skeleton: {k}')
        for x in sk[k]: w(f'- {short(x, 220)}')
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
else: w('\n## server-android — MISSING')
p = f'{INV}/web-pages.json'
if os.path.exists(p):
    d = json.load(open(p))
    w(f"\n## web-pages\n{short(d['summary'], 1200)}\n\n### Pages (route | iosStatus | android rec)")
    for pg in d['pages']: w(f"- {pg['route']} «{short(pg['title'],50)}» | {pg['iosStatus']} | {pg['androidRecommendation']} — {short(pg['notes'],140)}")
    w('\n### iOS beyond web')
    for x in d['iosBeyondWeb']: w(f'- {short(x, 200)}')
    w('\n### Parity ledger drift')
    for x in d['parityLedgerDrift']: w(f'- {short(x, 220)}')
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
p = f'{INV}/web-pwa.json'
if os.path.exists(p):
    d = json.load(open(p))
    w(f"\n## web-pwa\n{short(d['summary'], 1200)}\n\n### Capabilities")
    for c in d['capabilities']: w(f"- {c['capability']}: on Android Chrome today: {short(c['worksOnAndroidChromeToday'],140)} → native: {short(c['androidNativeImplication'],200)}")
    w(f"\n### Push today\n{short(d['pushToday'], 1000)}\n\n### Offline today\n{short(d['offlineToday'], 1000)}\n\n### Coexistence\n{short(d['coexistence'], 1200)}")
    w('\n### Lessons to port')
    for l in d['lessonsToPort']: w(f"- {short(l['lesson'],160)} ⇒ {short(l['androidRule'],220)}")
    w('\n### Traps')
    for t in d.get('traps', []): w(f"- {short(t['trap'], 200)} ⇒ ANDROID: {short(t['androidImplication'], 220)}")
    w('\n### Open questions')
    for q in d.get('openQuestions', []): w(f"- {short(q['question'], 200)} (rec: {short(q['recommended'], 160)})")
open('/tmp/claude-0/s/760406529356/scratchpad/digest.md','w').write('\n'.join(out))
print(len('\n'.join(out)), 'chars,', len(out), 'lines')
