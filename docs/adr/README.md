# Architecture Decision Records

This directory holds the architecture decisions taken in this plugin — the ones where the *reason* matters
more than the diff, and where a future contributor might otherwise "fix" something on sight and reintroduce
the problem it was solving.

Records use the [MADR](https://adr.github.io/madr/) format. Start from the
[MADR decision record template](https://github.com/architecture-decision-record/architecture-decision-record/blob/main/locales/en/templates/decision-record-template-of-the-madr-project/index.md),
and follow the shape of the existing records here:

```markdown
# Short title, in the imperative or as a noun phrase

* Status: proposed | accepted | superseded by [ADR-NNNN](adr/NNNN-....md)
* Date: YYYY-MM-DD

## Context and Problem Statement
## Decision Drivers
## Considered Options
## Decision Outcome
### Consequences
```

## Index

| # | Decision | Status |
|---|---|---|
| [0001](adr/0001-sonarcloud-analysis-for-fork-prs.md) | SonarCloud analysis for pull requests from forks — a two-workflow split so fork PRs get analysis without `SONAR_TOKEN` reaching fork-controlled code | accepted |
| [0002](adr/0002-jira-cloud-detection-and-search-api-routing.md) | Jira Cloud detection and search API routing — pass an explicit `isCloudVersion` to JRJC, widen the heuristic to `api.atlassian.com`, add a site-level override | proposed |
| [0003](adr/0003-future-of-the-vendored-atlassian-http-client.md) | Future of the vendored Atlassian HTTP client — keep and fix the fork in 3.x (it carries Jenkins proxy support upstream lacks), target HttpClient 5 in 4.0 | proposed |
| [0004](adr/0004-continuous-delivery-and-version-numbering.md) | Continuous delivery and version numbering — JEP-229 CD with a manually controlled `3.x` prefix and an on-demand trigger | proposed |
| [0005](adr/0005-staged-deprecation-removal.md) | Staged deprecation removal — correctness and internals in 3.x, all API removals batched into one 4.0 | proposed |
| [0006](adr/0006-http-client-lifecycle-and-jenkins-60536.md) | HTTP client lifecycle — why a client is built per request, and the conditions under which that may change | accepted |
| [0007](adr/0007-permission-gates-on-descriptor-web-methods.md) | Permission gates and POST on descriptor web methods, one shared `Item.CONFIGURE`/`Jenkins.ADMINISTER` gate, returning an empty answer rather than throwing | accepted |
| [0008](adr/0008-requiring-a-changelog-label-on-pull-requests.md) | Requiring a changelog label on pull requests, as jenkinsci core does, rather than validating Conventional Commit titles | accepted |
| [0009](adr/0009-live-jira-cloud-e2e-as-release-gate.md) | Live Jira Cloud e2e suite as a release gate - a blocking step in the on-demand `cd.yaml` workflow, not on PRs (no secrets for forks) or on a schedule (litters the sandbox, nobody watching) | accepted |
| [0010](adr/0010-live-jira-cloud-e2e-on-pull-requests.md) | Live Jira Cloud e2e suite on pull requests to `master` and `wip/4.x` that change code - `pull_request_target`, head SHA pinned, no cache, fork and bot runs gated by a maintainer-approved environment, not a required check; replaces the "not on PRs" part of 0009 | proposed |
| [0011](adr/0011-stay-on-jira-rest-java-client-7.md) | Stay on `jira-rest-java-client` 7 until the Jenkins baseline requires Java 25 - client 8 is compiled for Java 25, so Renovate is pinned to the current majors | accepted |

## When to write one

Write a record when a decision is not obvious from the code, when you rejected a reasonable alternative for a
reason worth keeping, or when the code will look wrong to someone who does not know the history. ADR
[0006](adr/0006-http-client-lifecycle-and-jenkins-60536.md) is the archetype: the code it describes reads as a
plain bug, has been "fixed" in both directions more than once, and only the written reason breaks the loop.

Numbering is sequential and never reused. Do not edit an accepted record to change its decision — add a new
one and mark the old `superseded by`.
