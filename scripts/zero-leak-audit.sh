#!/usr/bin/env bash
set -euo pipefail

# Zero-leak audit for public repository commits:
# Scans BOTH working-tree files (tracked + untracked non-ignored) AND staged git index
# entries for device serials, private/Tailscale IPs, private keys, API tokens, or
# hardcoded personal SSH public keys.
# Security: reports ONLY file:line locations (never echoes raw secret contents to logs).
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

FAIL=0

report_locations() {
  local scope="$1"
  local label="$2"
  local raw_matches="$3"
  local locations
  locations="$(printf '%s\n' "$raw_matches" \
    | grep -v '^scripts/zero-leak-audit\.sh:' \
    | awk -F: 'NF >= 2 && $1 != "" { print $1 ":" $2 }' \
    | sort -u || true)"
  if [[ -n "$locations" ]]; then
    echo "[AUDIT FAIL] (${scope}) ${label} (line content suppressed):" >&2
    printf '%s\n' "$locations" | sed 's/^/  /' >&2
    FAIL=1
  fi
}

check_pattern() {
  local label="$1"
  local pattern="$2"
  local worktree_matches staged_matches

  # 1. Working tree: tracked + untracked (non-ignored) files.
  worktree_matches="$(git ls-files --cached --others --exclude-standard -z \
    | xargs -0 grep -HnE -I -- "$pattern" 2>/dev/null || true)"
  if [[ -n "$worktree_matches" ]]; then
    report_locations "worktree" "$label" "$worktree_matches"
  fi

  # 2. Staged git index (catches secrets added with `git add` even if modified/deleted in worktree).
  staged_matches="$(git grep --cached -nE -I -- "$pattern" 2>/dev/null || true)"
  if [[ -n "$staged_matches" ]]; then
    report_locations "staged" "$label" "$staged_matches"
  fi
}

check_pattern "PICO Space Pro serial number" 'PB3110[A-Z0-9]{6,}'
check_pattern "Tailscale CGNAT IP (100.64.0.0/10)" '\b100\.(6[4-9]|[7-9][0-9]|1[01][0-9]|12[0-7])\.[0-9]{1,3}\.[0-9]{1,3}\b'
check_pattern "RFC1918 private IPv4" '\b(192\.168\.[0-9]{1,3}\.[0-9]{1,3}|10\.[0-9]{1,3}\.[0-9]{1,3}\.[0-9]{1,3}|172\.(1[6-9]|2[0-9]|3[01])\.[0-9]{1,3}\.[0-9]{1,3})\b'
check_pattern "Tokens or API keys" '(ghp_|gho_|github_pat_|tskey-|sk-[A-Za-z0-9]{16,})'
check_pattern "Private or SSH key material" 'BEGIN (RSA |OPENSSH |EC |DSA )?PRIVATE KEY|ssh-(ed25519|rsa) AAAA'

if [[ "$FAIL" -ne 0 ]]; then
  exit 1
fi
echo "Zero-leak audit passed."
