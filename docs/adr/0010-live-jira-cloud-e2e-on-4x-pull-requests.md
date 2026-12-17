# Run the live Jira Cloud e2e suite on pull requests to the 4.x branch

* Status: proposed
* Date: 2026-12-17

## Context and Problem Statement

[ADR 0008](0008-live-jira-cloud-e2e-as-release-gate.md) (indexed as 0009) made
`LiveJiraCloudE2ETest` a release gate in `cd.yaml` and rejected running it on every PR: fork PRs get no
secrets, every run littered the sandbox project, and a red run nobody watches is not a check.

4.0 changes things. It collects on a long-lived `wip/4.x` branch
([ADR 0005](0005-staged-deprecation-removal.md)) and carries changes that can break the Jira API contract:
the HttpClient 5 migration ([ADR 0003](0003-future-of-the-vendored-atlassian-http-client.md)), the move from
Joda to `java.time` dates, and the removals. A contract break caught by the release gate months after it merged
is a break nobody remembers writing. On 4.x we want the live suite on the PR that causes the break.

Two of ADR 0008's objections no longer hold: `JIRA_LIVE_CLEANUP` now deletes what each test creates, and a
PR check has an owner (the PR author and reviewer). The fork-secrets objection still does.

## Decision Drivers

* Secrets must never reach fork-controlled code without a maintainer reading it first
  ([ADR 0001](0001-sonarcloud-analysis-for-fork-prs.md)).
* Most 4.x contributions come from forks, so a check that skips forks covers almost nothing.
* `cd.yaml` releases from a cache this workflow must not be able to poison.
* `master` and the 3.x line keep ADR 0008's rules unchanged.

## Considered Options

1. **`pull_request_target` with a maintainer-approved environment for fork PRs.** One job, one check name.
   The workflow file comes from the default branch, the checkout is pinned to the event's head SHA, the Maven
   cache is off, and fork runs wait on an environment with required reviewers.
2. **`pull_request` only.** Safe by construction, but fork PRs get no secrets, so the suite fails or skips
   for nearly every contribution. Rejected: it would cover maintainers' own PRs and nothing else.
3. **Two-workflow split, as ADR 0001 described for SonarCloud.** Rejected for the reason ADR 0008 gave: the
   trusted half would have to *run* the untrusted test code, not just upload its output.
4. **Maintainer-triggered `workflow_dispatch` per PR.** Safe, but it relies on someone remembering, which
   is the failure mode ADR 0008 was written to end.

## Decision Outcome

Chosen option: **1**, because it is the only option that runs the suite on fork PRs automatically, while
still making a maintainer read the diff before the secret is in reach of the PR's code.

```mermaid
flowchart TD
    A[PR to wip/4.x opened or pushed] --> B{Draft?}
    B -- yes --> S[Skipped until ready for review]
    B -- no --> C{Head repo is jenkinsci/jira-plugin?}
    C -- yes --> E1[environment jira-live-e2e<br/>no approval]
    C -- no --> E2[environment jira-live-e2e-forks<br/>required reviewers approve]
    E2 --> R
    E1 --> R[Checkout head SHA, no cache,<br/>read-only token not persisted]
    R --> T[mvn test -Dtest=LiveJiraCloudE2ETest<br/>JIRA_LIVE_CLEANUP=true]
    T --> K[Check reported on the PR]
```

This is not the [ADR 0001](0001-sonarcloud-analysis-for-fork-prs.md) pattern. There, fork code never ran
with a secret in scope. Here it has to, so the approval is the security boundary; the other measures only
close side doors.

Implementation:

* `.github/workflows/e2e-4x-prs.yml`, triggered by `pull_request_target` for PRs to `wip/4.x`, skipping
  drafts. It lives on `master`, because GitHub loads `pull_request_target` workflows from the default branch.
* `actions/checkout` needs `allow-unsafe-pr-checkout: true` to check out fork code under this trigger.
* Two environments, each holding `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN` as environment secrets:
  `jira-live-e2e` (no reviewers) for same-repository PRs, `cd.yaml` and the keepalive, and
  `jira-live-e2e-forks` (required reviewers: the maintainers) for fork PRs.
* No repository-level copies of those secrets. GitHub creates a missing environment on first use with no
  protection rules, so with repository secrets a deleted or misspelled environment would run fork code
  unapproved with the token. Without them, that run fails in `requireEnv` instead.
* The token belongs to a bot account that can only access the test instance. A classic Atlassian API token
  acts as the whole account, so a personal one would expose every site that person can reach.

Rollout order:

1. Create both environments, with required reviewers on `jira-live-e2e-forks`, and add the secrets.
2. Merge the workflow changes to `master`, then merge `master` into `wip/4.x`.
3. Run the keepalive workflow manually to confirm the environment secrets work.
4. Delete the repository-level `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN`.
5. Make `Live Jira Cloud e2e` a required check on `wip/4.x`.

### Consequences

* Contract drift on 4.x is caught on the PR that causes it.
* Approving a run means trusting the whole diff. Maven executes code from `pom.xml`, `.mvn/` and the tests,
  not just `src/main`. If a malicious run is approved, rotate the token.
* Every fork push needs a new approval before the check can go green.
* Do not add other secrets to this workflow or turn the Maven cache on. The cache would be shared with
  `master`, which `cd.yaml` releases from.
* A Jira Cloud outage blocks 4.x merges, the same trade ADR 0008 accepted for releases.
* Concurrent runs share one sandbox project. If they collide, serialize them with a global `concurrency`
  group rather than dropping cleanup.
* When 4.0 lands on `master`, revisit: retarget this workflow with a new record, or delete it and fall back
  to the release gate alone.
