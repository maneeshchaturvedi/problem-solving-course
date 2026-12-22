#!/usr/bin/env bash
set -euo pipefail

# Compile and run every standalone Java solution & test suite in code/
# Requires JDK 17+ (tested on JDK 21).
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PASS=0
FAIL=0

echo "Running all standalone Java course files..."
while IFS= read -r file; do
  rel="${file#$SCRIPT_DIR/}"
  if java "$file" >/dev/null 2>&1; then
    printf "  [PASS] %s\n" "$rel"
    PASS=$((PASS + 1))
  else
    printf "  [FAIL] %s\n" "$rel"
    FAIL=$((FAIL + 1))
  fi
done < <(find "$SCRIPT_DIR" -name "*.java" | sort)

echo ""
echo "Summary: $PASS passed, $FAIL failed."
[ "$FAIL" -eq 0 ]
