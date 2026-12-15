"""Check that a pull request into `master` comes from `dev`.

GitHub Actions sets GITHUB_BASE_REF and GITHUB_HEAD_REF on a pull request run. Elsewhere they are unset,
and the check passes.
"""

RELEASE_BRANCH = "master"
WORK_BRANCH = "dev"


def check_master_base(environ, fail):
	base = environ.get("GITHUB_BASE_REF", "")
	head = environ.get("GITHUB_HEAD_REF", "")
	if base == RELEASE_BRANCH and head != WORK_BRANCH:
		fail(
			RELEASE_BRANCH,
			0,
			f"takes a pull request only from `{WORK_BRANCH}`, not from `{head}`. Retarget the pull request to `{WORK_BRANCH}`.",
		)
