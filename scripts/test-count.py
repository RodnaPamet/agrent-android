#!/usr/bin/env python3
"""Count the tests a build actually executed, per module, and fail on a run that executed none.

    python3 scripts/test-count.py               # after a Gradle test run, from the repo root
    python3 scripts/test-count.py --self-test   # prove every branch on synthetic trees

A green run that executed nothing is green for the wrong reason (agrent-ios CI, "Report test count").
A skipped test reads green too, so skips are reported, never folded into "passed". It fails when:
  - zero tests executed in total;
  - a module listed in settings.gradle.kts has a src/test directory but wrote no result file
    (its tests were never collected, which would otherwise look exactly like a pass).

The counts go to $GITHUB_STEP_SUMMARY when it is set.
"""
import os
import re
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path


def modules(root: Path) -> list[str]:
    """Module paths (e.g. "app", "core") from every include(...) in settings.gradle.kts."""
    text = (root / "settings.gradle.kts").read_text(encoding="utf-8")
    found = []
    for call in re.findall(r"include\(([^)]*)\)", text):
        for name in re.findall(r'"(:[^"]+)"', call):
            found.append(name.lstrip(":").replace(":", "/"))
    return found


def count(root: Path):
    """[(module, executed, skipped, failed, result_files)] for each module that has tests."""
    rows = []
    for module in modules(root):
        if not (root / module / "src" / "test").is_dir():
            continue
        files = sorted((root / module / "build" / "test-results").glob("**/*.xml"))
        executed = skipped = failed = 0
        for f in files:
            suite = ET.parse(f).getroot()
            for s in ([suite] if suite.tag == "testsuite" else suite.iter("testsuite")):
                tests, skips = int(s.get("tests", 0)), int(s.get("skipped", 0))
                executed += tests - skips
                skipped += skips
                failed += int(s.get("failures", 0)) + int(s.get("errors", 0))
        rows.append((module, executed, skipped, failed, len(files)))
    return rows


def report(root: Path, summary_path: str | None = None) -> int:
    rows = count(root)
    problems = []
    lines = ["### Tests", "", "| Module | Executed | Skipped | Failed |", "|---|---|---|---|"]
    for module, executed, skipped, failed, nfiles in rows:
        print(f":{module}: executed {executed}, skipped {skipped}, failed {failed}")
        lines.append(f"| :{module} | **{executed}** | {skipped} | {failed} |")
        if nfiles == 0:
            problems.append(f":{module} has a src/test directory but wrote no test results — its tests never ran")
    total = sum(r[1] for r in rows)
    print(f"total: {total} tests executed")
    lines += ["", f"Total executed: **{total}**"]
    if total == 0:
        problems.append("0 tests executed — a suite that collects nothing is green for the wrong reason")
    for p in problems:
        print(f"ERROR: {p}")
        lines.append(f"\n**Error:** {p}")
    summary_path = summary_path if summary_path is not None else os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as fh:
            fh.write("\n".join(lines) + "\n")
    return 1 if problems else 0


def self_test() -> int:
    def tree(results: dict[str, list[tuple[int, int]]], with_tests=("app", "core")) -> Path:
        root = Path(tempfile.mkdtemp())
        (root / "settings.gradle.kts").write_text('rootProject.name = "x"\ninclude(":app", ":core")\n')
        for m in with_tests:
            (root / m / "src" / "test").mkdir(parents=True)
        for m, suites in results.items():
            d = root / m / "build" / "test-results" / "test"
            d.mkdir(parents=True)
            for i, (tests, skipped) in enumerate(suites):
                (d / f"TEST-S{i}.xml").write_text(
                    f'<testsuite name="S{i}" tests="{tests}" skipped="{skipped}" failures="0" errors="0"/>')
        return root

    cases = [
        ("zero executed fails", tree({"app": [(0, 0)], "core": [(0, 0)]}), 1, "0 tests executed"),
        ("a module with tests but no results fails", tree({"app": [(3, 0)]}), 1, ":core has a src/test"),
        ("skipped tests are not counted as executed", tree({"app": [(3, 1)], "core": [(2, 0)]}), 0, ":app: executed 2, skipped 1"),
        ("all present and non-zero passes", tree({"app": [(4, 0)], "core": [(5, 0)]}), 0, "total: 9 tests executed"),
        ("a module without src/test is ignored", tree({"app": [(1, 0)]}, with_tests=("app",)), 0, "total: 1 tests executed"),
    ]
    fails = 0
    import contextlib
    import io
    for name, root, want_exit, want_text in cases:
        buf = io.StringIO()
        with contextlib.redirect_stdout(buf):
            got = report(root, summary_path="")
        ok = got == want_exit and want_text in buf.getvalue()
        print(f"{'ok  ' if ok else 'FAIL'} {name}")
        if not ok:
            print("    exit", got, "output:", buf.getvalue().replace("\n", " | "))
            fails += 1
    print("test-count.py self-test:", "all passed" if not fails else f"{fails} failed")
    return 1 if fails else 0


if __name__ == "__main__":
    if sys.argv[1:] == ["--self-test"]:
        sys.exit(self_test())
    sys.exit(report(Path(__file__).resolve().parent.parent))
