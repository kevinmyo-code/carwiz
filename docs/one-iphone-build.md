# Land a change with one iPhone build

An iPhone build takes 14 to 37 minutes once a Mac has it, as measured on 2026-12-22, and free Macs are scarce. One build is enough for a change, and also for several changes that land together.

## Check what lands first

You do not need a slot from another session. Look first at what is about to land, because a trial build counts only while no other merge changes the iPhone files on `dev`. `IOS_PATHS` in `tools/checks/ci_paths.py` lists those files.

```
gh api "repos/{owner}/{repo}/pulls?state=open&per_page=100" --jq '.[] | [.number, .head.ref, .title] | @tsv'
gh api "repos/{owner}/{repo}/actions/workflows/ios.yml/runs?status=in_progress" --jq '.workflow_runs[] | [.head_branch, .head_sha] | @tsv'
```

The first command lists the open pull requests. The second lists the iPhone builds that run now.

- If none of them is about to merge a change to the iPhone files, start your trial build.
- If one is, wait until it has merged. Then merge `dev` into your branch, and start.
- To start sooner, merge its branch into yours. Open your pull request after it has merged.

Do not wait for a pull request that is held up by something else, such as a paid test.

## Start with a trial build

A trial build is an iPhone build of a branch. It needs no pull request. A later push to the branch does not stop it, but a second trial build of the branch does. A pull request with the same iPhone files needs no iPhone build of its own.

1. Merge `dev` into your branch, and push the branch.
2. Run `python tools/checks/get_mac.py <branch>`.
3. When a Mac has the trial build, open the pull request. Its job `trial-build` waits until the app is built, which takes about 15 minutes. The other checks run in the meantime.
4. The trial build then takes screenshots for about 17 minutes. No check waits for them. Before you merge a change that people can see, look at them.

A change to an iPhone file after the trial build needs a new build. If the pull request was open before a Mac had the trial build, stop its `checks` run and start it again. GitHub refuses the second command until the run has stopped:

```
gh api -X POST repos/{owner}/{repo}/actions/runs/<run id>/cancel
gh api -X POST repos/{owner}/{repo}/actions/runs/<run id>/rerun
```

## Let the last pull request carry the others

When several pull requests wait for `dev`, let the last one carry the others. One build then covers them all.

1. Agree on the order with the other sessions. Let one session keep the line.
2. Merge the branch of each earlier pull request into the branch of the last one. Resolve the conflicts there, and run the tests.
3. Give the last branch a trial build, and open its pull request.
4. When `all-checks` is green, merge the last pull request with squash. Name the others in the commit message.
5. Close the others with a comment that names the pull request that carried them. The `merged-branches` workflow then deletes their branches.

Keep the earlier pull requests open until the last one has merged. If its build fails, an earlier one can still land alone.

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

## Resolve a conflict while a build runs

A merge into `dev` can conflict with your pull request while a Mac builds it.

- With a trial build, merge `dev` into your branch and push. The trial build still counts if the merge changes no iPhone file.
- A push stops the pull request's own build. When the conflict is a few lines, take those lines out of `dev` with a small pull request instead. Put them back after yours has merged. #665 did this for #663.
