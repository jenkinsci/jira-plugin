# Requiring a changelog label on pull requests

* Status: accepted
* Date: 2026-12-08

## Context and Problem Statement

Release notes come from Release Drafter (`.github/release-drafter.yml`, extending
`jenkinsci/.github`), which files each merged PR under a category by its **label**, and uses the
PR title as the line. JEP-229 CD (`.github/workflows/cd.yaml`) releases only when at least one merged
PR carries a label in an "interesting" category. A PR without a label ends up under "Other changes"
and does not, on its own, cause a release.

Bots already label their PRs: Renovate adds `dependencies` through the shared
`jenkinsci/renovate-config` preset, and the Crowdin workflow adds `localization`. Human PRs are the
gap: 11 of the 35 human PRs merged in 2026 had no label, including bug fixes. Their titles were
already Conventional Commits, so a title check would not have caught any of them.

## Decision Drivers

* Make sure every merged PR lands in the right release-notes category and counts towards CD.
* Follow what the rest of jenkinsci does, rather than invent a local convention.
* No secrets, no write token and no checkout of untrusted code, per
  [0001](0001-sonarcloud-analysis-for-fork-prs.md).

## Considered Options

* **Validate Conventional Commit PR titles.** Rejected: titles do not drive release notes or CD here,
  and making Renovate emit semantic titles would mean overriding the shared jenkinsci preset. Its
  `:semanticPrefixFixDepsChoreOthers` rules would also title most Maven bumps `fix(deps): ...`, which
  the org Release Drafter autolabeler, where enabled, maps to `bug`, a release-triggering label.
* **Changelog fragments (e.g. changie).** Rejected: duplicates Release Drafter, and a committed
  `CHANGELOG.md` does not fit JEP-229 CD, which releases from CI without committing back.
* **Require at least one changelog label.** Chosen. This is what `jenkinsci/jenkins`
  (`require-changelog-label.yml`) and the warnings-ng plugin family (`enforce-labels.yml`) do, with the
  same action.

## Decision Outcome

`.github/workflows/pr-labels.yml` runs `mheap/github-action-required-labels` (pinned by SHA) and fails
unless the PR has at least one label that Release Drafter categorises, or `skip-changelog`. It re-runs
on `labeled` and `unlabeled`.

It uses plain `pull_request` with read-only permissions and does not comment on the PR. Jenkins core
uses `pull_request_target` so that it can comment on fork PRs; here the failing check and its message
are enough, and ADR 0001 rules `pull_request_target` out.

`version-resolver` in `.github/release-drafter.yml` is pointed at the same labels (it referred to
`major`, `minor`, `patch` and `bugfix`, none of which exist here). It only names the draft release;
the published version still comes from Maven, per [0004](0004-continuous-delivery-and-version-numbering.md).

Conventional Commit titles stay a convention (`AGENTS.md`, `docs/CONTRIBUTING.md`, the pre-commit
hook), not a CI gate.

### Consequences

* The label list in the workflow has to follow the Release Drafter categories. When a category label
  is added or removed there, update the workflow too.
* Labelling is the maintainer's job at review time. Contributors from forks cannot add labels
  themselves, so the check stays red on their PRs until a maintainer labels them.
* The check only blocks once **Changelog label** is added as a required status check in the `master`
  ruleset, which can be done after it has run once.
