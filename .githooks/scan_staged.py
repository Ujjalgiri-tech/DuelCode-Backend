#!/usr/bin/env python3
"""Fallback staged-secret scanner used when Gitleaks is not installed.

Scans added lines in the staged diff, never prints secret values, and exits 1
when a likely secret is found. Output includes only rule id, file and line.
"""
import re
import subprocess
import sys

PATTERNS = [
    ("google-oauth-client-secret", re.compile(r"GOCSPX-[A-Za-z0-9_-]{20,}")),
    ("google-oauth-client-id", re.compile(r"[0-9]{6,}-[a-z0-9]{20,}\.apps\.googleusercontent\.com")),
    ("private-key", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----")),
    ("aws-access-key", re.compile(r"\b(?:AKIA|ASIA)[0-9A-Z]{16}\b")),
    ("slack-token", re.compile(r"xox[baprs]-[A-Za-z0-9-]{10,}")),
    ("github-token", re.compile(r"\bgh[pousr]_[A-Za-z0-9]{30,}\b")),
    ("openai-key", re.compile(r"\bsk-[A-Za-z0-9]{20,}\b")),
    (
        "hardcoded-credential",
        re.compile(
            r"(?i)\b(?:client[_-]?secret|jwt[_.-]?secret|datasource[_.-]?password|db[_.-]?password|"
            r"mail[_.-]?password|smtp[_.-]?password|api[_-]?key|auth[_-]?token|secret[_-]?key|password)"
            r"\s*[:=]\s*['\"]?([A-Za-z0-9_./+=-]{12,})['\"]?"
        ),
    ),
]

ALLOW_VALUE = re.compile(r"(?i)(\$\{|your[_-]|replace[-_]|change[_-]?me|example|placeholder|dummy|sample|fake)")


def is_allowlisted(path, value):
    low = path.lower().replace("\\", "/")
    if low.endswith((".md", ".env.example")) or "/docs/" in low or low.startswith("src/test/"):
        return True
    if low.endswith(("application-example.properties", "application.example.properties")):
        return True
    return bool(value and ALLOW_VALUE.search(value))


def main():
    diff = subprocess.run(
        ["git", "diff", "--cached", "--no-color", "--unified=0", "--diff-filter=ACMR"],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    if diff.returncode != 0:
        print("Secret scan failed: cannot read staged diff.")
        return 1

    findings = []
    current_file = ""
    line_no = 0
    for line in diff.stdout.splitlines():
        if line.startswith("+++ b/"):
            current_file = line[6:]
            continue
        if line.startswith("@@"):
            m = re.search(r"\+(\d+)", line)
            line_no = int(m.group(1)) - 1 if m else 0
            continue
        if line.startswith("+") and not line.startswith("+++"):
            line_no += 1
            added = line[1:]
            for rule_id, pattern in PATTERNS:
                for match in pattern.finditer(added):
                    value = match.group(1) if match.lastindex else match.group(0)
                    if "hardcoded-credential" in rule_id and "/" not in current_file and not current_file.lower().endswith((".properties", ".yml", ".yaml", ".env", ".conf", ".cfg", ".ini")):
                        # Source code string assignments to unrelated variables are common;
                        # keep the rule focused on config files for this fallback scanner.
                        continue
                    if is_allowlisted(current_file, value):
                        continue
                    findings.append((rule_id, current_file, line_no))

    if findings:
        print("Commit blocked: possible secret detected in staged changes.")
        print("Values are hidden. Remove the secret and use an environment variable.")
        for rule_id, path, ln in sorted(set(findings)):
            print(f"  - {rule_id}: {path}:{ln}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
