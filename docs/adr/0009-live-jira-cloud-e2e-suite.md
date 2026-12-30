# Run the live Jira Cloud e2e suite before releases and on pull requests

* Status: accepted
* Date: 2026-12-17 (release gate decided 2026-09-16, pull requests added 2026-12-17)

## Context and Problem Statement

`LiveJiraCloudE2ETest` runs the shared `AbstractJiraRestServiceContractTest` suite against a real Jira
Cloud instance ([jenkins-jira-plugin.atlassian.net](https://jenkins-jira-plugin.atlassian.net/)), where
`JiraRestServiceWireMockTest` runs the same suite against canned responses. The WireMock suite catches
regressions in the plugin; the live suite catches the *stubs* going stale when Atlassian changes the API.
Where in CI should the live suite run?

At first it ran only when a maintainer remembered, so users found contract drift after a release. We then
made it a release gate and kept it off pull requests, for three reasons: fork PRs get no secrets, every run
left an issue and a version in the sandbox project, and a red run nobody watches is not a check.

The gate alone finds a break late, possibly months after the PR that caused it merged. And two of the three
reasons no longer hold: `JIRA_LIVE_CLEANUP` now deletes what each test creates, and a PR check has an owner
(the PR author and reviewer). Only the fork-secrets problem still needs an answer.

## Decision Drivers

* Secrets must never reach code a maintainer has not read.
* Most human contributions come from forks, so a PR check that skips forks covers almost nothing.
* A check nobody looks at is not a check. The result has to land where a human is already waiting.
* Releasing must not get less safe ([ADR 0004](0004-continuous-delivery-and-version-numbering.md)), and
  `cd.yaml` releases from a Maven cache that PR runs must not be able to poison.
* PRs that cannot affect the Jira contract should not cost a maintainer an approval.

## Considered Options

For releases:

1. **Blocking step in the on-demand `cd.yaml` workflow**, before anything is drafted or published.
2. **Non-blocking (`continue-on-error`) step in `cd.yaml`.** Rejected: a gate that cannot fail is a log line.
3. **On every push to `master`, or nightly.** Rejected: a red run there has no owner.

For pull requests:

4. **`pull_request_target` with a maintainer-approved environment for fork and bot PRs.**
5. **`pull_request`, relying on GitHub's "Approve workflows to run" button.** Rejected: that button limits
   who can start runs, it does not hand out secrets. Fork runs get none even after approval, so the suite
   would always fail. It also does not apply to `pull_request_target`, which always runs.
6. **Two-workflow split, as [ADR 0001](0001-sonarcloud-analysis-for-fork-prs.md) described for SonarCloud.**
   Rejected: the trusted half would have to *run* the untrusted test code, not just upload its output.
7. **Maintainer-triggered `workflow_dispatch` per PR.** Rejected: it relies on someone remembering.
8. **Option 4 for `wip/4.x` only.** Rejected: a PR to `master` can break the contract just as easily, and the
   workflow would stop matching anything once 4.x lands there.

## Decision Outcome

Chosen options: **1 and 4**. The PR check finds a break while its author is still working on it. The release
gate catches what the PR check missed, including changes Atlassian makes between PRs.

```mermaid
flowchart TD
    A[PR to master or wip/4.x opened or pushed] --> P{Changes Java code<br/>or the Maven build?}
    P -- no --> S[No run]
    P -- yes --> B{Draft?}
    B -- yes --> D[Skipped until ready for review]
    B -- no --> C{Same repository<br/>and not a bot?}
    C -- yes --> E1[environment jira-live-e2e<br/>no approval]
    C -- no --> E2[environment jira-live-e2e-forks<br/>required reviewers approve]
    E1 --> T[Live suite runs on the PR head]
    E2 --> T
    T --> K[Optional check on the PR]
    K --> M[PR merged]
    S --> M
    M --> G[Maintainer starts cd.yaml]
    G --> L{Live suite passes?}
    L -- yes --> R[Release]
    L -- no --> X[Release stopped]
```

Release gate:

* `.github/workflows/cd.yaml` runs `LiveJiraCloudE2ETest` between the CI-status check and the release drafter,
  with a `timeout-minutes` guard so a hung Jira call cannot block a release run indefinitely.
* The test's `requireEnv` fails fast if a secret or variable is missing, so a misconfigured repository refuses
  to release rather than skipping the gate.

Pull requests:

* `.github/workflows/e2e-prs.yml` is triggered by `pull_request_target` for PRs to `master` and `wip/4.x` that
  change `src/main/java`, the contract tests, `pom.xml` or `.mvn/`. GitHub loads it from the default branch,
  so the copy on `master` serves both.
* Fork code runs with a secret in scope, so the approval is the security boundary. The other measures only
  close side doors: the checkout is pinned to the event's head SHA, the `GITHUB_TOKEN` is read-only and not
  persisted, and the Maven cache is off. `actions/checkout` needs `allow-unsafe-pr-checkout: true` to check out
  fork code under this trigger.
* Renovate pushes to this repository, but its PRs bring in third-party code nobody here has looked at yet, so
  they need approval too.
* Not a required check. GitHub leaves a required check pending when a path filter skips its workflow, which
  would block every docs PR.

Credentials:

* Two environments each hold `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN` as environment secrets: `jira-live-e2e`
  (no reviewers) for maintainers' same-repository PRs, `cd.yaml` and the keepalive, and `jira-live-e2e-forks`
  (required reviewers: the maintainers) for PRs from forks and bots. `JIRA_LIVE_URL` and
  `JIRA_LIVE_PROJECT_KEY` are repository variables.
* No repository-level copies of those secrets. GitHub creates a missing environment on first use with no
  protection rules, so with repository secrets a deleted or misspelled environment would run fork code
  unapproved with the token. Without them, that run fails in `requireEnv` instead.
* The token belongs to a bot account that can only access the test instance. A classic Atlassian API token acts
  as the whole account, so a personal one would expose every site that person can reach.

Rollout order:

1. Create both environments, with required reviewers on `jira-live-e2e-forks`, and add the secrets.
2. Merge the workflow changes to `master`, then merge `master` into `wip/4.x`.
3. Run the keepalive workflow manually to confirm the `jira-live-e2e` secrets work.
4. Delete the repository-level `JIRA_LIVE_USER` and `JIRA_LIVE_TOKEN`.

### Consequences

* Contract drift can be caught on the PR that causes it, and at the latest before a release ships.
* Approving a run means trusting the whole diff. Maven executes code from `pom.xml`, `.mvn/` and the tests,
  not just `src/main`. If a malicious run is approved, rotate the token.
* Every push to a fork or bot PR needs a new approval. Only the last one before merging matters; a newer push
  cancels the older waiting run.
* Do not add other secrets to `e2e-prs.yml` or turn its Maven cache on. The cache would be shared with
  `master`, which `cd.yaml` releases from.
* A Jira Cloud outage blocks a release, but not a PR merge. Re-run the release later, or use the manual release
  path in `CONTRIBUTING.md`; do not add `continue-on-error` to get past it.
* PR runs clean up after themselves. Release runs keep their issues and versions as a trail; releases are rare
  and manual, so this stays bounded. Runs can overlap, because each labels its own data.
* The suite does not count towards SonarCloud's `new_coverage`, so offline coverage in
  `JiraRestServiceWireMockTest` remains mandatory for new `JiraRestService` code.
