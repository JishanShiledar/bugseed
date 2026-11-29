#!/usr/bin/env bash
# Local mutation run: the same checks as .github/workflows/mutation.yml, one after the other.
# Needs NoteMind running in test mode (see tests/README.md). Takes about 1 minute per bug.
#
#   bash tests/scripts/run-mutation.sh
#
# Output: tests/target/mutation/ (one log and one result per run) and tests/target/bug-kill-report.md
set -u

cd "$(dirname "$0")/.." # the tests/ folder
BUGS_TS=../app/src/lib/bugs.ts
RESULTS=target/surefire-reports/testng-results.xml
OUT=target/mutation

rm -rf "$OUT"
mkdir -p "$OUT"

for bug in $(java scripts/BugKill.java list "$BUGS_TS"); do
  rm -f "$RESULTS" # never read an old result file if this run fails to start
  if [ "$bug" = "NONE" ]; then
    mvn -q test -Dmaven.test.failure.ignore=true > "$OUT/$bug.log" 2>&1
  else
    mvn -q test -Dbug="$bug" -Dmaven.test.failure.ignore=true > "$OUT/$bug.log" 2>&1
  fi
  java scripts/BugKill.java result "$bug" "$BUGS_TS" "$RESULTS" "$OUT/result-$bug.properties"
done

echo
java scripts/BugKill.java report "$OUT" "$BUGS_TS" target/bug-kill-report.md > /dev/null
status=$?
echo "Report: tests/target/bug-kill-report.md"
exit $status
