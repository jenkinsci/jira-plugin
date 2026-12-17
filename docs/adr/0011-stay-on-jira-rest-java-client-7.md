# Stay on jira-rest-java-client 7 until the baseline requires Java 25

* Status: accepted
* Date: 2026-12-17

## Context and Problem Statement

`jira-rest-java-client` 8 and `atlassian-util-concurrent` 5 are compiled for Java 25. The plugin has to run on
Java 21, where loading those classes fails with `UnsupportedClassVersionError`. Renovate proposed both in
[#1211](https://github.com/jenkinsci/jira-plugin/pull/1211), which was planned for 4.0.

The [Jenkins Java support policy](https://www.jenkins.io/doc/book/platform-information/support-policy-java/)
says when that can change (as of December 2026):

| Java | First LTS release | Planned end of support |
|---|---|---|
| 21 | 2.479.1 (October 2024) | September 2027 |
| 25 | 2.541.1 (January 2026) | September 2029 |

Our baseline, 2.555, supports both. So Java 25 is already a valid choice for users, but not yet a requirement.

Should 4.0 still move to client 8? The full diagnosis is in
[#1257](https://github.com/jenkinsci/jira-plugin/issues/1257).

## Decision Drivers

* The plugin must run on every Java version its Jenkins baseline supports.
* 4.0 already carries many breaking changes ([ADR 0005](0005-staged-deprecation-removal.md)). Raising the Java
  requirement above what Jenkins asks for would keep users from upgrading.
* Client 8 brings little we need. Its public API changes are Joda dates becoming `java.time`, and its
  attachment uploads, which we don't use, move to HttpClient 5.

## Considered Options

1. **Stay on client 7 until the Jenkins baseline requires Java 25.**
2. **Require Java 25 in 4.0.** Rejected: it excludes controllers on Java 21, which Jenkins plans to support
   until September 2027.
3. **Replace the client with our own REST calls.** Rejected for now: a large rewrite with no user-visible
   benefit. It stays the fallback if client 7 needs a fix that never comes.

## Decision Outcome

Chosen option: **1**, because it costs us nothing today and keeps 4.0 installable on Java 21.

* `.github/renovate.json` keeps `com.atlassian.jira` on 7.x, `io.atlassian.util.concurrent` on 4.x and
  `com.atlassian.plugins` on 9.x. The last one was not checked for its Java level, it is held because it was
  part of the same update.
* Moving our own code from Joda to `java.time`
  ([#1258](https://github.com/jenkinsci/jira-plugin/issues/1258)) and to HttpClient 5
  ([#1259](https://github.com/jenkinsci/jira-plugin/issues/1259)) goes ahead on client 7.

### Consequences

* Minor and patch updates keep coming, majors need someone to lift the pin.
* 7.0.2 is the latest 7.x release at the time of writing, so security fixes may only land in 8.x. If that
  happens first, revisit options 2 and 3.
* `joda-time-api` stays a dependency, because client 7 uses it.
* **Revisit in September 2027**, when Java 21 support is planned to end. The date alone is not enough: the
  upgrade is safe once `jenkins.baseline` is a core release that no longer runs on Java 21. Then remove the
  pins, upgrade, drop Joda and supersede this record.
* The policy dates are plans and can move, so check the page again before acting on them.
