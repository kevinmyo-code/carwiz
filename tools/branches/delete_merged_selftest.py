from __future__ import annotations

import contextlib
import io
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path
from unittest import mock
from urllib.parse import parse_qsl, urlsplit

import delete_merged

GONE = {
    "claude/merged": "its pull request merged",
    "claude/carried": "another pull request merged with its commits in it",
    "claude/never-had-one": "another pull request merged with its commits in it",
    "feat/merged": "its pull request merged",
}
KEPT = {
    "claude/still-open": "its own pull request is open",
    "claude/built-on": "an open pull request merges into it",
    "claude/still-carried": "the other pull request with its commits is still open",
    "claude/more-work": "it got a commit after its pull request merged",
    "claude/turned-down": "its pull request closed without merging",
    "claude/merged-elsewhere": "its pull request merged into another branch than dev",
}
JUST_STARTED = "claude/just-started"
OWN_GIT_SETTINGS = {
    "GIT_CONFIG_GLOBAL": os.devnull,
    "GIT_CONFIG_NOSYSTEM": "1",
    **{f"GIT_{who}_{what}": "someone@example.com" for who in ("AUTHOR", "COMMITTER") for what in ("NAME", "EMAIL")},
}


class GitHub:
    def __init__(self, folder: str):
        self.server, self.clone = Path(folder, "server"), Path(folder, "clone")
        self.pulls, self.history = [], {}
        subprocess.run(["git", "init", "--quiet", "--bare", self.server], check=True)
        subprocess.run(["git", "init", "--quiet", self.clone], check=True)
        self.git("remote", "add", "origin", str(self.server))
        self.no_files = self.git("hash-object", "-t", "tree", "-w", os.devnull)

    def git(self, *args: str) -> str:
        return subprocess.run(["git", "-C", self.clone, *args], check=True, stdout=subprocess.PIPE, text=True).stdout.strip()

    def commit(self, message: str, *parents: str) -> str:
        made = self.git("commit-tree", self.no_files, "-m", message, *(word for parent in parents for word in ("-p", parent)))
        self.history[made] = {made}.union(*(self.history[parent] for parent in parents))
        return made

    def push(self, name: str, commit: str):
        self.git("push", "--quiet", "origin", f"{commit}:refs/heads/{name}")

    def branches(self) -> dict[str, str]:
        lines = self.git("ls-remote", "--heads", "origin").splitlines()
        return {name: commit for commit, name in (line.split("\trefs/heads/") for line in lines)}

    def open(self, name: str, commit: str, base: str = "dev") -> dict:
        pull = {"number": len(self.pulls) + 1, "state": "open", "merged_at": None, "head": {"ref": name, "sha": commit}, "base": {"ref": base}}
        self.pulls.append(pull)
        return pull

    def merge(self, name: str, commit: str, base: str = "dev"):
        squashed = self.commit(f"{name} (squashed)", self.branches()[base])
        self.push(base, squashed)
        self.open(name, commit, base).update(state="closed", merged_at="2026-12-22T00:00:00Z", merge_commit_sha=squashed)

    def pulls_with(self, commit: str) -> list[dict]:
        if commit in self.history[self.branches()["dev"]]:
            return [pull for pull in self.pulls if pull.get("merge_commit_sha") == commit]
        listed = [pull for pull in self.pulls if pull["merged_at"] or pull["state"] == "open"]
        return [pull for pull in listed if commit in self.history[pull["head"]["sha"]]]

    def ask(self, question: str):
        asked = urlsplit(question)
        if commit := re.fullmatch(r"commits/(\w+)/pulls", asked.path):
            return self.pulls_with(commit[1])
        if ends := re.fullmatch(r"compare/(\w+)\.\.\.(\w+)", asked.path):
            return {"ahead_by": len(self.history[ends[2]] - self.history[ends[1]])}
        (_, state), (side, name) = parse_qsl(asked.query)
        return [pull for pull in self.pulls if pull["state"] == state and pull[side]["ref"] == name.removeprefix("{owner}:")]


@contextlib.contextmanager
def github():
    with tempfile.TemporaryDirectory() as folder:
        hub = GitHub(folder)
        root = hub.commit("root")
        hub.push("dev", root)
        hub.push("master", hub.commit("release", root))
        work = {name: hub.commit(name, root) for name in (*GONE, *KEPT)}
        for name, commit in work.items():
            hub.push(name, commit)

        for name in ("claude/merged", "feat/merged", "claude/built-on", "claude/more-work"):
            hub.merge(name, work[name])
        hub.merge("claude/carrier", hub.commit("carrier", work["claude/carried"], work["claude/never-had-one"], work["claude/still-open"]))
        hub.merge("claude/merged-elsewhere", work["claude/merged-elsewhere"], base="claude/built-on")
        hub.merge("master", hub.branches()["master"])

        hub.open("claude/carried", work["claude/carried"])["state"] = "closed"
        hub.open("claude/turned-down", work["claude/turned-down"])["state"] = "closed"
        hub.open("claude/still-open", work["claude/still-open"])
        hub.open("claude/next", hub.commit("next", work["claude/built-on"]), base="claude/built-on")
        hub.open("claude/next-carrier", hub.commit("next carrier", work["claude/still-carried"]))
        hub.push("claude/more-work", hub.commit("more", work["claude/more-work"]))
        hub.push(JUST_STARTED, hub.branches()["dev"])
        yield hub


def run(hub: GitHub, *argv: str, ask=None) -> tuple[int | str | None, str]:
    out = io.StringIO()
    with contextlib.chdir(hub.clone), contextlib.redirect_stdout(out):
        try:
            code = delete_merged.main(list(argv), ask or hub.ask)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue()


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    with github() as hub:
        before = hub.branches()
        _, out = run(hub)
        check("without --delete it only names the branches that can go", hub.branches() == before and {line.split()[0] for line in out.splitlines() if "can go" in line} == set(GONE))

        code, out = run(hub, "--delete")
        left = hub.branches()
        for name, why in GONE.items():
            check(f"{name} goes, because {why}", name not in left)
            check(f"the log says where {name} was", f"Deleted {name}, which was at {before[name]}" in out)
        for name, why in KEPT.items():
            check(f"{name} stays, because {why}", name in left)
        check("a branch that has only just started from dev stays", JUST_STARTED in left)
        check("dev and master stay", {"dev", "master"} <= set(left))

        check("a second run finds nothing to delete", run(hub, "--delete")[0] == code == 0 and hub.branches() == left)

    with github() as hub:
        def push_during(question):
            if question.endswith("base=claude%2Fmerged"):
                hub.push("claude/merged", hub.commit("late", hub.branches()["claude/merged"]))
            return hub.ask(question)

        code, out = run(hub, "--delete", ask=push_during)
        check("a push at the last moment saves the branch", code == 0 and "claude/merged" in hub.branches() and "Kept claude/merged" in out)

    with github() as hub:
        subprocess.run(["git", "-C", hub.server, "config", "receive.denyDeletes", "true"], check=True)
        code, _ = run(hub, "--delete")
        check("the run fails and gives the reason when GitHub refuses", "refused" in str(code) and "prohibited" in str(code))

    for name in failures:
        print(f"FAIL: {name}")
    print("delete_merged selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    with mock.patch.dict(os.environ, OWN_GIT_SETTINGS):
        sys.exit(main())
