"""Delete each branch whose commits are all in a pull request that merged into dev.

    python tools/branches/delete_merged.py           # only say which branches can go
    python tools/branches/delete_merged.py --delete  # delete them, as the merged-branches workflow does
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
from urllib.parse import quote

TARGET = "dev"
LONG_LIVED = {"dev", "master"}


def ask_github(question: str):
    answer = subprocess.run(["gh", "api", f"repos/{{owner}}/{{repo}}/{question}"], check=True, stdout=subprocess.PIPE, text=True)
    return json.loads(answer.stdout)


def work_branches() -> dict[str, str]:
    listed = subprocess.run(["git", "ls-remote", "--heads", "origin"], check=True, stdout=subprocess.PIPE, text=True)
    lines = (line.split("\trefs/heads/") for line in listed.stdout.splitlines())
    return {name: commit for commit, name in lines if name not in LONG_LIVED}


def merged_pull(commit: str, ask) -> int | None:
    for pull in ask(f"commits/{commit}/pulls"):
        merged = pull["merged_at"] and pull["base"]["ref"] == TARGET
        if merged and ask(f"compare/{pull['head']['sha']}...{commit}")["ahead_by"] == 0:
            return pull["number"]
    return None


def open_pull(name: str, ask) -> int | None:
    branch = quote(name, safe="")
    for side in (f"head={{owner}}:{branch}", f"base={branch}"):
        for pull in ask(f"pulls?state=open&{side}"):
            return pull["number"]
    return None


def delete(name: str, commit: str) -> bool:
    unless_moved = f"--force-with-lease={name}:{commit}"
    pushed = subprocess.run(["git", "push", unless_moved, "origin", f":refs/heads/{name}"], capture_output=True, text=True)
    if pushed.returncode and work_branches().get(name) == commit:
        sys.exit(f"GitHub refused to delete {name}.\n{pushed.stderr}")
    return pushed.returncode == 0


def main(argv: list[str], ask=ask_github) -> int:
    parser = argparse.ArgumentParser(description="Delete each branch whose commits are all in a pull request that merged into dev.")
    parser.add_argument("--delete", action="store_true", help="delete the branches instead of only naming them")
    args = parser.parse_args(argv)
    for name, commit in work_branches().items():
        merged, needed = merged_pull(commit, ask), open_pull(name, ask)
        if not merged:
            print(f"Kept {name}. No pull request that merged into {TARGET} has all of its commits.")
        elif needed:
            print(f"Kept {name}. Pull request {needed} is open and needs it.")
        elif not args.delete:
            print(f"{name} can go. Pull request {merged} has all of its commits.")
        elif delete(name, commit):
            print(f"Deleted {name}, which was at {commit}. Pull request {merged} has all of its commits.")
        else:
            print(f"Kept {name}. It changed a moment ago.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
