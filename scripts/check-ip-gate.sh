#!/usr/bin/env bash
# IP / clean-room gate for SlideSpace (SPEC section 1.2 / 7.4 / 13.4).
#
# Scans all non-ignored repository materials (tracked + untracked, i.e. the
# same file set `git ls-files --cached --others --exclude-standard` reports)
# for the competitor product names, publisher names and store ids from the
# SPEC clean-room comparison table, plus third-party IP terms that must never
# appear in product code, resources or store text. The docs/ tree is the
# specification/analysis whitelist (it may discuss competitors functionally)
# and this script itself is excluded because it carries the ban vocabulary.
#
# Reports file:line locations only; exits 1 on any hit, 0 when clean.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Frozen ban list (task contract + SPEC section 1.2): the two compared
# competitors, their publishers and PICO store ids.
BANNED_PATTERN='XR-PPT|希夷微象|再度光年|厦门数字逍遥|7420155484159721512|7533525830631358464'

mapfile -t FILES < <(
  git ls-files --cached --others --exclude-standard -z \
    | tr '\0' '\n' \
    | grep -v '^docs/' \
    | grep -v '^scripts/check-ip-gate\.sh$' \
    || true
)

if [[ "${#FILES[@]}" -eq 0 ]]; then
  echo "[ip-gate] no scannable files found"
  exit 0
fi

HITS="$(printf '%s\n' "${FILES[@]}" | grep -v '^$' | xargs grep -HnE -I -- "$BANNED_PATTERN" 2>/dev/null || true)"

if [[ -n "$HITS" ]]; then
  echo "[IP GATE FAIL] banned third-party/IP term(s) found outside docs/ whitelist (locations only):" >&2
  printf '%s\n' "$HITS" | awk -F: '{print "  " $1 ":" $2}' >&2
  echo "Fix: remove the name/id from product code/resources/store text; functional" >&2
  echo "competitor analysis belongs only under docs/ (whitelisted)." >&2
  exit 1
fi

echo "IP gate passed: no banned product/IP terms in app/ or root materials."
