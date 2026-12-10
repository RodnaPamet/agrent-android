# Android roadmap — research and status

Status 2026-12-10:

1. **Inventory — done.** `inventory/*.json` (13 reports, 219 iOS features), condensed in `digest.md` (`tools/digest.py`).
2. **Phase skeleton — done.** `skeleton.json`: P0–P19, coverage matrix for all 219 features, server work list, judges' grafts. Produced by `tools/w2-design.js`.
3. **Owner decisions — done.** `../DECISIONS.md` (15 answers). They override the skeleton where they differ.
4. **Done: per-phase detail** — `tools/w3-detail.js`: one writer per phase (subphases, tests with positive controls, agent prompts, hardening + owner device script), three critics (coverage, test rigour, prompt quality: 61 findings, 2 blockers, both fixed), revisers on 13 phases, then `ROADMAP.md` and `docs/roadmap/phases/P0.md`–`P19.md`.
5. **Done: owner answers, second round** (2026-12-10) — 16 decisions recorded as DECISIONS.md 16–31 and applied to ROADMAP.md and the phase files. The other open questions keep their recommended defaults until answered.
5. Then a final round of questions on what remains open.
