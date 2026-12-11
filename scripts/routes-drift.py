#!/usr/bin/env python3
"""Is the vendored route snapshot still what agri-saas serves?

    scripts/routes-drift.py NEW_SNAPSHOT     # compare with contract/agri-saas-routes.txt
    scripts/routes-drift.py --self-test

`.github/workflows/agri-saas-routes.yml` regenerates the snapshot into the runner's temp
directory and calls this. It is the comparison step of the agrent-ios job of the same name,
moved into a file so it can carry a self-test.

It fails on ANY difference in the routes, including the routine additive kind, because a red
run is the prompt to refresh the snapshot (run scripts/refresh-agri-saas-routes.sh, commit, open
a PR). A stamp that moved with no route changing is NOT a difference: agri-saas commits about
daily, so failing on the SHA alone would redden every weekly run for nothing. That is the iOS
job's behaviour ("only the stamped SHA may differ"), and P0.2b's test table said otherwise; the
iOS reading wins and the PR records the deviation.

The urgent part, an app path the server no longer serves, needs contract/app-routes.txt, which
P2.5 creates. Until it exists there are no app paths to check, and the job says so.
"""
import os
import re
import sys
import tempfile

SNAPSHOT = 'contract/agri-saas-routes.txt'
APP_ROUTES = 'contract/app-routes.txt'


def load(path):
    sha, routes = None, {}
    for line in open(path, encoding='utf-8'):
        line = line.rstrip('\n')
        if line.startswith('# sha '):
            sha = line[6:]
        if not line or line.startswith('#'):
            continue
        status, doc, rest = line.split(None, 2)
        p, _, reason = rest.partition(' ')
        routes[p] = (status, doc, reason)
    return sha, routes


def shape(p):
    """`{id}` and `{listingId}` are the same segment to a router."""
    return re.sub(r'/\{[^/}]*\}(?=/|$)', '/{}', p)


def compare(old_path, new_path, app_path, say):
    """Prints the differences through `say`; returns True when the snapshot is stale."""
    old_sha, old = load(old_path)
    new_sha, new = load(new_path)
    say('vendored snapshot: agri-saas %s' % old_sha)
    say('agri-saas now:     %s' % new_sha)

    broken = []
    if os.path.exists(app_path):
        app = [l.strip() for l in open(app_path, encoding='utf-8') if l.strip() and not l.startswith('#')]
        # Live wins over retired: a renamed PARAMETER is one shape, and the app is fine.
        by_shape = {}
        for p, v in sorted(new.items(), key=lambda kv: kv[1][0] == 'live'):
            by_shape[shape(p)] = (p, v)
        for p in app:
            hit = by_shape.get(shape(p))
            if hit is None:
                broken.append('ABSENT  %s — the app builds it; agri-saas serves no route of this shape' % p)
            elif hit[1][0] != 'live':
                broken.append('RETIRED %s (server: %s) — %s' % (p, hit[0], hit[1][2] or 'no reason given'))
    else:
        say('::notice::%s does not exist yet (P2.5 creates it): no app paths were checked' % app_path)
    for b in broken:
        say('::error::App path no longer served: %s' % b)

    added = sorted(set(new) - set(old))
    removed = sorted(set(old) - set(new))
    changed = sorted(p for p in set(old) & set(new) if old[p] != new[p])
    for title, paths, fmt in (
        ('Added', added, lambda p: '%s %s %s' % (new[p][0], new[p][1], p)),
        ('Removed from the inventory (it is append-only; this should not happen)', removed, lambda p: p),
        ('Changed status', changed, lambda p: '%s: %s/%s -> %s/%s %s' % (
            p, old[p][0], old[p][1], new[p][0], new[p][1], new[p][2])),
    ):
        if paths:
            say('')
            say('%s (%d):' % (title, len(paths)))
            for p in paths:
                say('  ' + fmt(p))
    return bool(broken or added or removed or changed)


def main(new_path):
    out = []

    def say(s=''):
        print(s)
        out.append(s)

    stale = compare(SNAPSHOT, new_path, APP_ROUTES, say)
    summary = os.environ.get('GITHUB_STEP_SUMMARY')
    if summary:
        with open(summary, 'a', encoding='utf-8') as f:
            f.write('```\n' + '\n'.join(out) + '\n```\n')
    if stale:
        print('::error::%s is stale. Refresh it with scripts/refresh-agri-saas-routes.sh and open a PR.' % SNAPSHOT)
        return 1
    print('Snapshot matches agri-saas (only the stamped SHA may differ).')
    return 0


def self_test():
    head = '# agri-saas route inventory.\n# sha %s\n# from x at main: 2 live, 0 retired\n'
    base = ('live    documented   /api/a\n'
            'live    undocumented /api/t/{tenantSlug}/b/{id}\n')
    cases = [
        ('identical snapshots pass', base, base, None, False, None),
        ('a moved stamp alone passes', base, base, None, False, 'f' * 40),
        ('an added route fails and is listed', base, base + 'live    documented   /api/c\n', None, True, '/api/c'),
        ('a removed route fails', base, 'live    documented   /api/a\n', None, True, '/api/t/{tenantSlug}/b/{id}'),
        ('a status change fails', base,
         'retired documented   /api/a gone\nlive    undocumented /api/t/{tenantSlug}/b/{id}\n', None, True, 'gone'),
        ('an app path matches by shape', base, base, '/api/t/{tenantSlug}/b/{bId}\n', False, None),
        ('an absent app path fails', base, base, '/api/t/{tenantSlug}/nope\n', True, 'ABSENT'),
    ]
    failed = 0
    with tempfile.TemporaryDirectory() as d:
        for name, old, new, app, want_stale, want_text in cases:
            paths = {}
            for key, body, sha in (('old', old, 'a' * 40), ('new', new, want_text if want_text == 'f' * 40 else 'a' * 40)):
                paths[key] = os.path.join(d, key)
                with open(paths[key], 'w', encoding='utf-8') as f:
                    f.write(head % sha + body)
            app_path = os.path.join(d, 'app')
            if os.path.exists(app_path):
                os.remove(app_path)
            if app is not None:
                with open(app_path, 'w', encoding='utf-8') as f:
                    f.write(app)
            out = []
            stale = compare(paths['old'], paths['new'], app_path, out.append)
            ok = stale == want_stale and (want_text is None or want_text == 'f' * 40 or any(want_text in l for l in out))
            print('%s  %s' % ('ok  ' if ok else 'FAIL', name))
            failed += 0 if ok else 1
    print('routes-drift self-test: %d/%d ok' % (len(cases) - failed, len(cases)))
    return 1 if failed else 0


if __name__ == '__main__':
    if sys.argv[1:] == ['--self-test']:
        sys.exit(self_test())
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    sys.exit(main(sys.argv[1]))
