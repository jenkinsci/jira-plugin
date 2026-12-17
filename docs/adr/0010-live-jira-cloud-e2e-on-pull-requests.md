# Run the live Jira Cloud e2e suite on pull requests

* Status: proposed
* Date: 2026-12-17
* Replaces the "not on pull requests" part of [ADR 0008](0008-live-jira-cloud-e2e-as-release-gate.md)
  (indexed as 0009). The release gate stays.

## Context and Problem Statement

ADR 0008 made `LiveJiraCloudE2ETest` a release gate in `cd.yaml` and rejected running it on every PR: fork
PRs get no secrets, every run littered the sandbox project, and a red run nobody watches is not a check.

A contract break caught by the release gate, possibly months after it merged, is a break nobody remembers
writing. We want the live suite on the PR that causes it. This matters for `wip/4.x`, which collects the
HttpClient 5 migration ([ADR 0003](0003-future-of-the-vendored-atlassian-http-client.md)), the `java.time`
move and the removals ([ADR 0005](0005-staged-deprecation-removal.md)), but a PR to `master` can break the
contract just as easily.

Two of ADR 0008's objections no longer hold: `JIRA_LIVE_CLEANUP` now deletes what each test creates, and a
PR check has an owner (the PR author and reviewer). The fork-secrets objection still does.

## Decision Drivers

* Secrets must never reach code a maintainer has not read.
* Most human contributions come from forks, so a check that skips forks covers almost nothing.
* `cd.yaml` releases from a cache this workflow must not be able to poison.
* PRs that cannot affect the Jira contract should not cost a maintainer an approval.

## Considered Options

1. **`pull_request_target` with a maintainer-approved environment for fork and bot PRs.** One job, one check
   name. The workflow file comes from the default branch, the checkout is pinned to the event's head SHA and
   the Maven cache is off.
2. **`pull_request`, relying on GitHub's "Approve workflows to run" button.** Rejected: that button limits
   who can start runs, it does not hand out secrets. Fork runs get none even after approval, so the suite
   would always fail. It also does not apply to `pull_request_target`, which always runs.
3. **Two-workflow split, as [ADR 0001](0001-sonarcloud-analysis-for-fork-prs.md) described for SonarCloud.**
   Rejected for the reason ADR 0008 gave: the trusted half would have to *run* the untrusted test code, not
   just upload its output.
4. **Maintainer-triggered `workflow_dispatch` per PR.** Safe, but it relies on someone remembering, which is
   the failure mode ADR 0008 was written to end.
5. **Option 1 for `wip/4.x` only.** Rejected: the reasons apply equally to `master`, and the workflow would
   stop matching anything once 4.x lands there.

## Decision Outcome

Chosen option: **1**, because it can run the suite on fork PRs while still making a maintainer read the diff
before the secret is in reach of the PR's code.

```mermaid
flowchart TD
    A[PR to master or wip/4.x opened or pushed] --> P{Changes Java code<br/>or the Maven build?}
    P -- no --> S[No run]
    P -- yes --> B{Draft?}
    B -- yes --> D[Skipped until ready for review]
    B -- no --> C{Same repository<br/>and not a bot?}
    C -- yes --> E1[environment jira-live-e2e<br/>no approval]
    C -- no --> E2[environment jira-live-e2e-forks<br/>required reviewers approve]
    E2 --> R
    E1 --> R[Checkout head SHA, no cache,<br/>read-only token not persisted]
    R --> T[mvn test -Dtest=LiveJiraCloudE2ETest<br/>JIRA_LIVE_CLEANUP=true]
    T --> K[Check reported on the PR]
```

Fork code runs with a secret in scope here, so the approval is the security boundary. The other measures
only close side doors.

Implementation:

* `.github/workflows/e2e-prs.yml`, triggered by `pull_request_target` for PRs to `master` and `wip/4.x` that
  change `src/main/java`, the contract tests, `pom.xml` or `.mvn/`. GitHub loads it from the default branch,
  so the copy on `master` serves both.
* `actions/checkout` needs `allow-unsafe-pr-checkout: true` to check out fork code under this trigger.
* Two environments, each holding `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN` as environment secrets:
  `jira-live-e2e` (no reviewers) for maintainers' same-repository PRs, `cd.yaml` and the keepalive, and
  `jira-live-e2e-forks` (required reviewers: the maintainers) for PRs from forks and bots. Renovate pushes
  to this repository, but its PRs bring in third-party code nobody here has looked at yet.
* No repository-level copies of those secrets. GitHub creates a missing environment on first use with no
  protection rules, so with repository secrets a deleted or misspelled environment would run fork code
  unapproved with the token. Without them, that run fails in `requireEnv` instead.
* The token belongs to a bot account that can only access the test instance. A classic Atlassian API token
  acts as the whole account, so a personal one would expose every site that person can reach.
* Not a required check. GitHub leaves a required check pending when a path filter skips its workflow, which
  would block every docs PR.

Rollout order:

1. Create both environments, with required reviewers on `jira-live-e2e-forks`, and add the secrets.
2. Merge the workflow changes to `master`, then merge `master` into `wip/4.x`.
3. Run the keepalive workflow manually to confirm the environment secrets work.
4. Delete the repository-level `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN`.

### Consequences

* Contract drift can be caught on the PR that causes it. A PR merged without approving its run is still
  covered by the release gate, only later.
* Approving a run means trusting the whole diff. Maven executes code from `pom.xml`, `.mvn/` and the tests,
  not just `src/main`. If a malicious run is approved, rotate the token.
* Every push to a fork or bot PR needs a new approval. Only the last one before merging matters; a newer push
  cancels the older waiting run.
* Do not add other secrets to this workflow or turn the Maven cache on. The cache would be shared with
  `master`, which `cd.yaml` releases from.
* A Jira Cloud outage turns the check red but does not block merging.
* Runs of different PRs can overlap. That is fine: each tags its data with its own label and deletes only that.
