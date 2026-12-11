#!/bin/bash
#
# Build, test, and run CI's warnings gate and test count — locally, before pushing.
#
#     scripts/check.sh              # the full gate, exactly what CI's "Build and test" runs
#     scripts/check.sh --self-test  # prove the warnings extraction on synthetic logs
#
# ── Why this exists (carried over from agrent-ios scripts/check.sh) ──
#
# On iOS a warning reached CI on a branch whose local build had been run three times. It could not
# have been seen: the local loop grepped the build output for `error:` and nothing else, so the
# gate's own subject was filtered out before anyone looked. A local loop narrower than the remote
# one manufactures green. CI runs THIS script, so the two cannot drift apart.
#
# ── What counts as a source warning ──
#
#   Kotlin    `w: file:///…/Foo.kt:L:C …`, and `e: file:///…:L:C …` once -Werror has promoted it;
#             plus the `warnings found and -Werror specified` line when no individual warning was
#             printed (see the trap below), so a promoted warning can never count as zero.
#   javac     `…/Foo.java:L: warning: …`
#   lint      `…:L: Error: … [Id]` and `…:L: Warning: … [Id]`
#   detekt    `/…/Foo.kt:L:C: … [RuleId]`
#
# Gradle's own deprecation notices are "tooling warnings": listed, never counted (as on iOS, where
# build-tool chatter is reported but does not gate).
#
# ── Trap: never add --warning-mode=all ──
#
# Measured 2026-12-10 (Gradle 9.9.4, Kotlin 2.5.0): with --warning-mode=all the Kotlin plugin sends
# compiler diagnostics to Gradle's problems report instead of the console. The `e: file://…` lines
# vanish and only "warnings found and -Werror specified" remains, so a gate reading the console
# would lose its subject. The summary-line rule above is the backstop; leaving the flag off is the fix.
#
# ALLOWED is 0 and stays 0 (agrent-ios: "a warning today is something else — fix it, don't allow it").
#
set -u

cd "$(dirname "${BASH_SOURCE[0]}")/.." || exit 1

ALLOWED=0
# assembleDebugAndroidTest compiles the instrumented tests on every PR (warnings are errors there too):
# they RUN only on Test Lab (test-lab.yml, P0.2c), which never runs on a pull request.
GRADLE_TASKS=(assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug detekt :core:test :guards:test)

# Source warnings in a build log, one per line, de-duplicated.
source_warnings() {
  local log="$1" found werror
  found=$(grep -E \
      -e '^[ew]: (file://)?[^ ]+\.kts?:[0-9]+:[0-9]+ ' \
      -e '^[^ ]+\.java:[0-9]+: warning: ' \
      -e '^[^ ]+:[0-9]+: (Error|Warning): .*\[[A-Za-z0-9]+\]$' \
      -e '^/[^ ]+\.kts?:[0-9]+:[0-9]+: .*\[[A-Za-z0-9]+\]$' \
      "$log" | sed 's/[[:space:]]*$//' | sort -u)
  werror=$(grep -m1 -oE 'warnings found and -Werror specified' "$log" || true)
  if [ -z "$(printf '%s' "$found" | grep -E '^[ew]: ' || true)" ] && [ -n "$werror" ]; then
    found=$(printf '%s\n%s' "$found" "kotlin: warnings found and -Werror specified (the warnings themselves were not printed)" | grep . )
  fi
  printf '%s' "$found"
}

# Gradle and plugin deprecation notices: reported, not gated.
tooling_warnings() {
  grep -E 'has been deprecated|Deprecated Gradle features were used' "$1" | sed 's/[[:space:]]*$//' | sort -u
}

# Prints the gate's report; returns 1 when the count exceeds ALLOWED.
warnings_gate() {
  local log="$1" source count tooling
  source=$(source_warnings "$log")
  count=$(printf '%s' "$source" | grep -c . || true)
  tooling=$(tooling_warnings "$log")
  echo "source warnings: $count / $ALLOWED allowed"
  [ -n "$source" ] && printf '%s\n' "$source" | sed 's/^/  - /'
  if [ -n "$tooling" ]; then
    echo "tooling warnings (not counted):"
    printf '%s\n' "$tooling" | sed 's/^/  - /'
  fi
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
    {
      echo "### Warnings"
      echo ""
      echo "| | |"
      echo "|---|---|"
      echo "| Source (gated) | **$count** / $ALLOWED allowed |"
      echo ""
      [ -n "$source" ] && printf '%s\n' "$source" | sed 's/^/- /'
      if [ -n "$tooling" ]; then echo ""; echo "Tooling notices, not gated:"; printf '%s\n' "$tooling" | sed 's/^/- /'; fi
    } >> "$GITHUB_STEP_SUMMARY"
  fi
  [ "$count" -le "$ALLOWED" ]
}

self_test() {
  local dir fails=0 out
  dir=$(mktemp -d)
  # Each case: name, log body, expected count, expected exit (0 pass / 1 fail).
  check() {
    local name="$1" body="$2" want_count="$3" want_exit="$4" got_exit
    printf '%s\n' "$body" > "$dir/log"
    out=$(GITHUB_STEP_SUMMARY='' warnings_gate "$dir/log"); got_exit=$?
    if ! printf '%s' "$out" | grep -q "^source warnings: $want_count / 0 allowed$" || [ "$got_exit" -ne "$want_exit" ]; then
      echo "FAIL $name: wanted $want_count warnings and exit $want_exit, got exit $got_exit:"; printf '%s\n' "$out" | sed 's/^/    /'
      fails=$((fails + 1))
    else
      echo "ok   $name"
    fi
  }
  check "kotlin warning" "w: file:///x/Foo.kt:3:5 'bar' is deprecated." 1 1
  check "kotlin warning promoted by -Werror" "e: warnings found and -Werror specified
e: file:///x/Foo.kt:3:5 'bar' is deprecated." 1 1
  check "-Werror summary alone" "e: warnings found and -Werror specified" 1 1
  check "-Werror summary as the problems API prints it" "    warnings found and -Werror specified" 1 1
  check "javac warning" "/x/src/Foo.java:12: warning: [deprecation] bar() in Baz has been deprecated" 1 1
  check "lint error" "/x/app/src/main/AndroidManifest.xml:22: Error: Attribute localeConfig is only used in API level 33 and higher (current min is 29) [UnusedAttribute]" 1 1
  check "detekt finding" "/x/core/src/main/kotlin/A.kt:50:36: This expression contains a magic number. [MagicNumber]" 1 1
  check "the same warning twice counts once" "w: file:///x/Foo.kt:3:5 'bar' is deprecated.
w: file:///x/Foo.kt:3:5 'bar' is deprecated." 1 1
  check "gradle deprecations are tooling only" "Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.
The Configuration.setVisible(boolean) method has been deprecated." 0 0
  check "a clean log" "> Task :app:assembleDebug
BUILD SUCCESSFUL in 46s" 0 0
  rm -rf "$dir"
  if [ "$fails" -gt 0 ]; then echo "check.sh self-test: $fails failed"; return 1; fi
  echo "check.sh self-test: all passed"
}

if [ "${1:-}" = "--self-test" ]; then
  self_test
  exit $?
fi

TMP_BASE="${TMPDIR:-/tmp}"; TMP_BASE="${TMP_BASE%/}"
LOG="${LOG:-$TMP_BASE/agrent-check.log}"

echo "building and testing — log: $LOG"
./gradlew --no-daemon --continue "${GRADLE_TASKS[@]}" > "$LOG" 2>&1
STATUS=$?
grep -E '^(> Task .* FAILED|BUILD (SUCCESSFUL|FAILED))' "$LOG" | head -20

GATE=0
warnings_gate "$LOG" || GATE=1
[ "$GATE" -eq 1 ] && echo "WOULD FAIL CI's «No new warnings» gate."

COUNT=0
python3 scripts/test-count.py || COUNT=1

[ "$STATUS" -ne 0 ] && echo "gradle exited $STATUS — see $LOG"
[ "$STATUS" -eq 0 ] && [ "$GATE" -eq 0 ] && [ "$COUNT" -eq 0 ]
