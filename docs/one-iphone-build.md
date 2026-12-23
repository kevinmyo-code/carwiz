# Land several pull requests with one iPhone build

An iPhone build takes 14 to 33 minutes once a Mac has it, as measured on 2026-12-22. When several pull requests wait for `dev`, let the last one carry the others. One build then covers them all.

## Let the last pull request carry the others

1. Agree on the order with the other sessions. Let one session keep the line.
2. Merge the branch of each earlier pull request into the branch of the last one. Resolve the conflicts there, and run the tests.
3. Push the last branch, and run `python tools/checks/get_mac.py <number>` to get its build a Mac.
4. Do not push to that branch while a Mac runs its build. A push stops the build.
5. When `all-checks` is green, merge the last pull request with squash. Name the others in the commit message.
6. Close the others with a comment that names the pull request that carried them. The `merged-branches` workflow then deletes their branches.

Keep the earlier pull requests open until the last one has merged. If its build fails, an earlier one can still land alone.

## Build new Swift before your turn

Run `python tools/checks/get_mac.py <branch>` for a trial build. The build needs no pull request, and a later push to the branch does not stop it.

A trial build that passed also counts for the pull request. When the `checks` workflow starts, it looks for a passed trial build with the same iPhone files and then skips its own iPhone build. `IOS_PATHS` in `tools/checks/ci_paths.py` lists those files. A change to any of them after the trial needs a new build. If the pull request was open before the trial passed, start all its checks again:

	```
	gh api -X POST repos/{owner}/{repo}/actions/runs/<run id>/rerun
	```

## Take `dev` in after the merge

A squash puts one new commit on `dev`. Git cannot tell that your branch already holds the same changes, so a normal merge reports a conflict wherever you changed them further.

These steps avoid the conflicts when your branch holds the last commit of the merged pull request. In the commands, `<squash>` is the new commit on `dev`, and `<head>` is that last commit. If your branch holds several merged pull requests, do steps 1 to 3 for each of them, in the order in which they landed.

1. Check that your branch holds the last commit, and that the squash holds nothing else. The first command prints `yes`, and the second prints nothing.

	```
	git fetch origin
	git merge-base --is-ancestor <head> HEAD && echo yes
	git diff --stat <squash> $(git merge-tree --write-tree <squash>^ <head>)
	```

2. Merge the state of `dev` from before the squash.

	```
	git merge --no-edit <squash>^
	```

3. Record the squash as merged. `-s ours` changes no file, so use it only for this commit.

	```
	git merge -s ours --no-edit <squash>
	```

4. Merge what landed on `dev` later, and run the tests.

	```
	git merge --no-edit origin/dev
	```

## Keep a running build when `dev` moves

A merge into `dev` can conflict with a pull request whose build is running. Do not push the fix there, because the push stops the build. When the conflict is a few lines, take those lines out of `dev` with a small pull request. Put them back after the other one has merged. #665 did this for #663.
