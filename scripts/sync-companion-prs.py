#!/usr/bin/env python3
"""Create or reconcile companion submodule PRs using the local gh login.

No dedicated GitHub Actions PAT or SUBMODULE_PR_TOKEN is required when run
with a developer's normal gh session (either manually or from .githooks/pre-push).
"""

import argparse
import json
import re
import shutil
import subprocess  # nosec B404: invokes allowlisted git and gh CLIs without a shell
import sys

ALLOWED_BINARIES = {"git", "gh"}


def run_cmd(cmd, check=True):
    if not cmd or cmd[0] not in ALLOWED_BINARIES:
        raise RuntimeError(f"Refusing to run disallowed command: {cmd[0] if cmd else ''!r}")
    binary = shutil.which(cmd[0])
    if not binary:
        raise RuntimeError(f"Required executable not found on PATH: {cmd[0]}")
    res = subprocess.run([binary, *cmd[1:]], check=False, shell=False, capture_output=True, text=True, encoding="utf-8")  # nosec B603
    if check and res.returncode != 0:
        detail = res.stderr.strip() or res.stdout.strip()
        raise RuntimeError(f"{' '.join(cmd)} failed: {detail}")
    return res


def gh_json(args):
    res = run_cmd(["gh", *args])
    out = res.stdout.strip()
    return json.loads(out) if out else None


def detect_repo(override_repo, remote_name="origin"):
    if override_repo:
        return override_repo
    remote = run_cmd(["git", "remote", "get-url", remote_name], check=False)
    url = remote.stdout.strip()
    match = re.search(r"github\.com[:/]([^/\s]+/[^/\s]+?)(?:\.git)?$", url)
    if match:
        return match.group(1)
    res = run_cmd(["gh", "repo", "view", "--json", "nameWithOwner", "--jq", ".nameWithOwner"], check=False)
    if res.returncode == 0 and res.stdout.strip():
        return res.stdout.strip()
    raise RuntimeError("Could not determine GitHub repository. Pass --repo owner/name.")


def current_branch():
    res = run_cmd(["git", "rev-parse", "--abbrev-ref", "HEAD"])
    return res.stdout.strip()


def all_submodules():
    res = run_cmd(["git", "config", "-f", ".gitmodules", "--get-regexp", r"^submodule\..*\.path$"], check=False)
    mods = []
    for line in res.stdout.splitlines():
        parts = line.split()
        if len(parts) >= 2:
            mods.append(parts[1])
    return mods


def remote_branch_exists(branch, remote_name="origin"):
    res = run_cmd(["git", "ls-remote", "--heads", remote_name, branch], check=False)
    return bool(res.stdout.strip())


def companion_branches(mod, head_ref, base_ref, remote_name="origin"):
    if mod == "shared":
        head = f"{head_ref}-shared"
        candidate_base = f"{base_ref}-shared"
        base = candidate_base if base_ref not in ("main", "master") and remote_branch_exists(candidate_base, remote_name) else "shared"
        return head, base
    if mod.startswith("versions/"):
        ver = mod.split("/", 1)[1]
        head = f"{head_ref}-v{ver}"
        candidate_base = f"{base_ref}-v{ver}"
        base = candidate_base if base_ref not in ("main", "master") and remote_branch_exists(candidate_base, remote_name) else mod
        return head, base
    return None, None


def find_open_root_pr(repo, head_ref):
    prs = gh_json([
        "pr", "list", "--repo", repo, "--state", "open", "--limit", "200",
        "--head", head_ref, "--json", "number,title,headRefName,baseRefName,isCrossRepository",
    ]) or []
    same_repo = [p for p in prs if not p.get("isCrossRepository")]
    return same_repo[0] if same_repo else None


def fetch_pr(repo, pr_number):
    return gh_json([
        "pr", "view", str(pr_number), "--repo", repo,
        "--json", "number,title,headRefName,baseRefName,state",
    ])


def changed_submodules(repo, pr_number, base_ref, mods, remote_name="origin", local_diff=False):
    mod_set = set(mods)
    if pr_number is not None and not local_diff:
        res = run_cmd(["gh", "api", "--paginate", f"repos/{repo}/pulls/{pr_number}/files", "--jq", ".[].filename"])
        paths = res.stdout.splitlines()
    else:
        base_expr = f"{remote_name}/{base_ref}"
        check = run_cmd(["git", "rev-parse", "--verify", "-q", f"refs/remotes/{base_expr}"], check=False)
        if check.returncode != 0:
            base_expr = base_ref
        res = run_cmd(["git", "diff", "--name-only", f"{base_expr}...HEAD"])
        paths = res.stdout.splitlines()
    return sorted({p.strip() for p in paths if p.strip() in mod_set})


def find_companion_prs(repo, head_branch, state="open"):
    prs = gh_json([
        "pr", "list", "--repo", repo, "--state", state, "--limit", "200",
        "--head", head_branch, "--json", "number,url,headRefName,baseRefName,isCrossRepository",
    ]) or []
    return [p for p in prs if not p.get("isCrossRepository")]


def commits_ahead(repo, base_branch, head_branch):
    data = gh_json(["api", f"repos/{repo}/compare/{base_branch}...{head_branch}"])
    return int(data.get("ahead_by", 0)) if data else 0


def parse_args():
    parser = argparse.ArgumentParser(description="Create or reconcile companion submodule PRs using local gh auth.")
    parser.add_argument("--repo", help="GitHub repository owner/name (defaults to current repo).")
    parser.add_argument("--pr", type=int, help="Root PR number.")
    parser.add_argument("--branch", help="Root head branch name (defaults to current branch).")
    parser.add_argument("--base", help="Root base branch name (defaults to PR base or main).")
    parser.add_argument("--remote", default="origin", help="Git remote name (defaults to origin).")
    parser.add_argument("--local-diff", action="store_true", help="Compute changed submodules from local <remote>/<base>...HEAD instead of the PR files API.")
    parser.add_argument("--close-stale", action="store_true", help="Close open companion PRs removed from the diff.")
    parser.add_argument("--dry-run", action="store_true", help="Print actions without creating or closing PRs.")
    parser.add_argument("--quiet", action="store_true", help="Suppress output for already-synced submodules.")
    return parser.parse_args()


def main():
    args = parse_args()
    mods = all_submodules()
    if not mods:
        if not args.quiet:
            print("No submodules found in .gitmodules.")
        return 0

    repo = detect_repo(args.repo, args.remote)
    pr_info = None
    if args.pr is not None:
        pr_info = fetch_pr(repo, args.pr)
        if not pr_info or pr_info.get("state") != "OPEN":
            state = pr_info.get("state") if pr_info else "UNKNOWN"
            print(f"Refusing to sync companion PRs for #{args.pr}: PR state is {state} (must be OPEN).", file=sys.stderr)
            return 1
    else:
        branch_for_lookup = args.branch or current_branch()
        if branch_for_lookup in ("main", "master", "HEAD"):
            if not args.quiet:
                print(f"Skipping companion PR sync for branch '{branch_for_lookup}'.")
            return 0
        pr_info = find_open_root_pr(repo, branch_for_lookup)

    pr_number = pr_info["number"] if pr_info else args.pr
    pr_title = pr_info["title"] if pr_info else ""
    head_ref = args.branch or (pr_info["headRefName"] if pr_info else current_branch())
    base_ref = args.base or (pr_info["baseRefName"] if pr_info else "main")

    if head_ref in ("main", "master", "HEAD"):
        if not args.quiet:
            print(f"Skipping companion PR sync for branch '{head_ref}'.")
        return 0

    active_mods = changed_submodules(repo, pr_number, base_ref, mods, args.remote, args.local_diff)
    active_set = set(active_mods)
    failures = 0

    if args.close_stale:
        for mod in mods:
            if mod in active_set:
                continue
            head_b, base_b = companion_branches(mod, head_ref, base_ref, args.remote)
            if not head_b:
                continue
            for existing in find_companion_prs(repo, head_b, "open"):
                if existing["baseRefName"] != base_b:
                    continue
                num = str(existing["number"])
                if args.dry_run:
                    print(f"[dry-run] close stale {mod}: #{num} ({head_b} -> {base_b})")
                else:
                    label = f"#{pr_number}" if pr_number is not None else head_ref
                    run_cmd([
                        "gh", "pr", "close", num, "--repo", repo,
                        "--comment", f"Closed because `{mod}` is no longer changed in {label}.",
                    ])
                    print(f"closed stale {mod}: #{num} ({head_b} -> {base_b})")

    if not active_mods:
        if not args.quiet:
            print("No changed submodules.")
        return 0

    for mod in active_mods:
        head_b, base_b = companion_branches(mod, head_ref, base_ref, args.remote)
        if not head_b:
            continue
        if not remote_branch_exists(head_b, args.remote):
            print(f"skip {mod}: branch {head_b} not pushed to {args.remote}")
            continue
        open_prs = [p for p in find_companion_prs(repo, head_b, "open") if p["baseRefName"] == base_b]
        if open_prs:
            if not args.quiet:
                print(f"ok {mod}: #{open_prs[0]['number']} ({head_b} -> {base_b})")
            continue
        if commits_ahead(repo, base_b, head_b) <= 0:
            if not args.quiet:
                print(f"ok {mod}: {head_b} matches {base_b}")
            continue
        if pr_number is not None:
            title = f"Companion (#{pr_number}): {mod}"
            body = f"Companion to #{pr_number} ({pr_title})." if pr_title else f"Companion to #{pr_number}."
        else:
            title = f"Companion ({head_ref}): {mod}"
            body = f"Companion to branch `{head_ref}` targeting `{base_ref}`."
        if args.dry_run:
            print(f"[dry-run] create {mod}: {head_b} -> {base_b} ({title})")
            continue
        res = run_cmd([
            "gh", "pr", "create", "--repo", repo,
            "--head", head_b, "--base", base_b,
            "--title", title, "--body", body,
        ], check=False)
        if res.returncode == 0:
            url = res.stdout.strip().splitlines()[-1] if res.stdout.strip() else ""
            print(f"created {mod}: {url} ({head_b} -> {base_b})")
        else:
            err = res.stderr.strip() or res.stdout.strip()
            print(f"error {mod}: failed to create PR ({head_b} -> {base_b}): {err}", file=sys.stderr)
            failures += 1

    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
