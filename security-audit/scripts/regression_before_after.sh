#!/bin/bash
set -uo pipefail
REPO="$(cd "$(dirname "$0")/../.." && pwd)"
BEFORE="${BEFORE:-$(git -C "$REPO" log --format=%H -1 --grep='^test(security): add regression tests')}"
AFTER="${AFTER:-HEAD}"
OUT="$(mkdir -p "${OUT_DIR:-./regression}" && cd "${OUT_DIR:-./regression}" && pwd)"
JAVA_HOME="${WEBGOAT_JAVA_HOME:-/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home}"
export JAVA_HOME
WT="$(mktemp -d)"

run() {
  local name="$1" rev="$2"
  git -C "$REPO" worktree add -q --detach "$WT/$name" "$rev"
  (cd "$WT/$name" && ./mvnw -B -Dspotless.check.skip=true -Dcheckstyle.skip -Dpmd.skip -Djacoco.skip=true \
    -Dsurefire.failIfNoSpecifiedTests=false -Dtest='*RegressionTest' test > "$OUT/$name.log" 2>&1)
  local rc=$?
  echo "$name ($(git -C "$REPO" rev-parse --short "$rev")): mvn exit $rc, $(grep -E 'Tests run: [0-9]+, Failures' "$OUT/$name.log" | tail -1 | sed 's/^\[[A-Z]*\] //')"
  mkdir -p "$OUT/$name"
  cp "$WT/$name"/target/surefire-reports/TEST-*RegressionTest.xml "$OUT/$name/"
  git -C "$REPO" worktree remove --force "$WT/$name"
}

run before "$BEFORE"
run after "$AFTER"
rm -rf "$WT"
