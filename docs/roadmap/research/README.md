# Android roadmap — research and status

Status 2026-12-10:

1. **Inventory — done.** `inventory/*.json` (13 reports, 219 iOS features), condensed in `digest.md` (`tools/digest.py`).
2. **Phase skeleton — done.** `skeleton.json`: P0–P19, coverage matrix for all 219 features, server work list, judges' grafts. Produced by `tools/w2-design.js`.
3. **Owner decisions — done.** `../DECISIONS.md` (15 answers). They override the skeleton where they differ.
4. **Next: per-phase detail** — one writer per phase (subphases, tests with positive controls, agent prompts, hardening + owner device script), then critics for coverage, test rigour and prompt quality, then `ROADMAP.md` + `docs/roadmap/P*.md`.
5. Then a final round of questions on what remains open.
