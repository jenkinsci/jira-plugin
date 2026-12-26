package hudson.plugins.jira.wiremock;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.atlassian.jira.rest.client.api.domain.Comment;
import com.atlassian.jira.rest.client.api.domain.Issue;
import com.atlassian.jira.rest.client.api.domain.IssueType;
import hudson.plugins.jira.JiraSite;
import hudson.plugins.jira.extension.ExtendedVersion;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.jvnet.hudson.test.JenkinsRule;

/**
 * Runs {@link AbstractJiraRestServiceContractTest} against a real Jira Cloud instance (e.g. the
 * test instance referenced in {@code CONTRIBUTING.md}), for validating or refreshing
 * {@link JiraRestServiceWireMockTest}'s stub shapes when the Jira API contract changes.
 * <p>
 * Disabled by default. Running it creates real issues and versions in the target project, so point
 * it at a disposable project, not a production one. Every run tags its issues with a time-based
 * {@link #RUN_LABEL}, also used as the suffix of its version names. With
 * {@code JIRA_LIVE_CLEANUP=true} it deletes them after each test; without it they are kept, so a
 * release run leaves a trail to look at. To run it locally:
 * <pre>
 * JIRA_LIVE_TEST=true \
 * JIRA_LIVE_URL=https://your-instance.atlassian.net/ \
 * JIRA_LIVE_USER=you@example.com \
 * JIRA_LIVE_TOKEN=your-api-token \
 * JIRA_LIVE_PROJECT_KEY=SANDBOX \
 * JIRA_LIVE_CLEANUP=true \
 * mvn test -Dtest=LiveJiraCloudE2ETest
 * </pre>
 */
@EnabledIfEnvironmentVariable(named = "JIRA_LIVE_TEST", matches = "true")
class LiveJiraCloudE2ETest extends AbstractJiraRestServiceContractTest {

    static final String RUN_LABEL = "e2e-"
            + DateTimeFormatter.ofPattern("yyMMddHHmmss")
                    .withZone(ZoneOffset.UTC)
                    .format(Instant.now());

    private final List<String> createdIssueKeys = new ArrayList<>();

    /** Deletes what the test created; the plugin has no delete API, so this calls Jira directly. */
    @AfterEach
    void deleteCreatedData() throws Exception {
        if (!Boolean.parseBoolean(System.getenv("JIRA_LIVE_CLEANUP"))) {
            return;
        }
        List<String> paths = new ArrayList<>();
        createdIssueKeys.forEach(key -> paths.add("issue/" + key + "?deleteSubtasks=true"));
        session.service.getVersions(projectKey()).stream()
                .filter(version -> version.getName().endsWith("-" + RUN_LABEL))
                .forEach(version -> paths.add("version/" + version.getId()));

        String url = requireEnv("JIRA_LIVE_URL");
        String baseUrl = url.endsWith("/") ? url : url + "/";
        String credentials = requireEnv("JIRA_LIVE_USER") + ":" + requireEnv("JIRA_LIVE_TOKEN");
        String authorization = "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(UTF_8));
        try (HttpClient http = HttpClient.newHttpClient()) {
            for (String path : paths) {
                HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "rest/api/2/" + path))
                        .header("Authorization", authorization)
                        .DELETE()
                        .build();
                int status = http.send(request, HttpResponse.BodyHandlers.discarding())
                        .statusCode();
                assertEquals(204, status, "DELETE " + path + " failed, check the Delete issues permission");
            }
        }
    }

    @Override
    protected JiraSite site(JenkinsRule j) throws Exception {
        return buildJiraSite(
                requireEnv("JIRA_LIVE_URL"),
                "live-jira-cloud-cred",
                requireEnv("JIRA_LIVE_USER"),
                requireEnv("JIRA_LIVE_TOKEN"));
    }

    @Override
    protected String projectKey() {
        return requireEnv("JIRA_LIVE_PROJECT_KEY");
    }

    @Override
    protected String givenIssue(String summary) throws Exception {
        // Project-scoped, not session.getIssueTypes(): that returns every issue type defined
        // in the whole Jira instance, which can include types this project's issue type scheme
        // doesn't actually accept (400 "Specify a valid issue type").
        IssueType issueType = session.service.getIssueTypes(projectKey()).stream()
                .filter(type -> !type.isSubtask())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Target project has no non-subtask issue types"));
        Issue created = session.createIssue(
                projectKey(),
                "Created by jira-plugin's LiveJiraCloudE2ETest, safe to delete.",
                null,
                Collections.emptyList(),
                summary,
                issueType.getId(),
                null);
        createdIssueKeys.add(created.getKey());
        session.service.setIssueLabels(created.getKey(), List.of(RUN_LABEL));
        return created.getKey();
    }

    @Override
    protected String uniqueName(String prefix) {
        return prefix + "-" + RUN_LABEL;
    }

    @Override
    protected int givenTransition(String issueKey) throws Exception {
        return session.service.getAvailableActions(issueKey).stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Issue " + issueKey + " has no available transitions"))
                .getId();
    }

    @Override
    protected void prepareAddVersion(String versionName) {
        // Nothing to prepare: the real API creates the version for us.
    }

    @Override
    protected void prepareReleaseVersion(ExtendedVersion version) {
        // Nothing to prepare: the real API releases the version for us.
    }

    @Override
    protected void assertCommentWasSent(String issueKey, String commentBody) {
        Issue issue = session.service.getIssue(issueKey);
        boolean found = false;
        for (Comment comment : issue.getComments()) {
            if (commentBody.equals(comment.getBody())) {
                found = true;
                break;
            }
        }
        assertTrue(found, "Comment not found on re-fetched issue " + issueKey);
    }

    @Override
    protected ExtendedVersion givenVersionWithDates(String versionName, LocalDate start, LocalDate release) {
        ExtendedVersion created = session.service.addVersion(projectKey(), versionName);
        return new ExtendedVersion(
                created.getSelf(),
                created.getId(),
                created.getName(),
                created.getDescription(),
                created.isArchived(),
                true,
                start,
                release);
    }

    @Override
    protected void assertVersionDatesWereSent(String versionName, LocalDate start, LocalDate release) {
        // Nothing to verify here: the live API is the source of truth, and the test reads the dates
        // back from it afterwards.
    }

    @Override
    protected void assertVersionReleased(ExtendedVersion version) {
        boolean released = session.service.getVersions(projectKey()).stream()
                .filter(v -> version.getName().equals(v.getName()))
                .findFirst()
                .map(ExtendedVersion::isReleased)
                .orElse(false);
        assertTrue(released, "Version " + version.getName() + " should be released after releaseVersion()");
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "JIRA_LIVE_TEST=true requires " + name + " to be set. See this class's Javadoc.");
        }
        return value;
    }
}
