package hudson.plugins.jira.unit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.atlassian.jira.rest.client.api.RestClientException;
import com.atlassian.jira.rest.client.api.StatusCategory;
import com.atlassian.jira.rest.client.api.domain.Component;
import com.atlassian.jira.rest.client.api.domain.Issue;
import com.atlassian.jira.rest.client.api.domain.Status;
import hudson.EnvVars;
import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.plugins.jira.JiraCreateIssueNotifier;
import hudson.plugins.jira.JiraSession;
import hudson.plugins.jira.JiraSite;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

public class JiraCreateIssueNotifierUnitTest {

    private static final String JIRA_PROJECT = "PROJECT";
    private static final String COMPONENT = "some, componentA";
    private static final String ASSIGNEE = "user.name";
    private static final String DESCRIPTION = "Some description";
    private static final String DESCRIPTION_PARAM = "${DESCRIPTION}";

    List<Component> jiraComponents = new ArrayList<>();

    Launcher launcher = mock(Launcher.class);
    BuildListener buildListener = mock(BuildListener.class);
    PrintStream logger = mock(PrintStream.class);
    JiraSite site = mock(JiraSite.class);
    JiraSession session = mock(JiraSession.class);
    EnvVars env;

    FreeStyleProject project = mock(FreeStyleProject.class);
    AbstractBuild previousBuild = mock(FreeStyleBuild.class);
    AbstractBuild currentBuild = mock(FreeStyleBuild.class);
    File temporaryDirectory;

    @TempDir
    public File temporaryFolder;

    @BeforeEach
    void createCommonMocks() throws IOException, InterruptedException {
        env = new EnvVars();
        env.put("BUILD_NUMBER", "10");
        env.put("BUILD_URL", "/some/url/to/job");
        env.put("JOB_NAME", "Some job");
        env.put("DESCRIPTION", DESCRIPTION);

        jiraComponents.add(new Component(null, null, "componentA", null, null));

        when(currentBuild.getParent()).thenReturn(project);
        when(site.getSession(currentBuild.getParent())).thenReturn(session);
        when(site.getSession(previousBuild.getParent())).thenReturn(session);

        doReturn(env).when(currentBuild).getEnvironment(Mockito.any());

        temporaryDirectory = newFolder(temporaryFolder, "junit");

        when(project.getBuildDir()).thenReturn(temporaryDirectory);
        when(currentBuild.getProject()).thenReturn(project);
        when(currentBuild.getEnvironment(buildListener)).thenReturn(env);
        when(currentBuild.getPreviousCompletedBuild()).thenReturn(previousBuild);
        when(buildListener.getLogger()).thenReturn(logger);

        when(session.getComponents(Mockito.anyString())).thenReturn(jiraComponents);
    }

    @Test
    void performSuccessFailure() throws Exception {

        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);

        JiraCreateIssueNotifier notifier = spy(new JiraCreateIssueNotifier(JIRA_PROJECT, "", "", "", 1L, 1L, 1));
        doReturn(site).when(notifier).getSiteForProject(Mockito.any());

        Issue issue = mock(Issue.class);
        when(session.createIssue(
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.anyLong(),
                        Mockito.anyLong()))
                .thenReturn(issue);

        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        // Loose any*() matchers above only control the stubbed return value - they don't verify
        // what was actually sent to Jira, so capture the real call and check it matches the
        // notifier's configuration (empty assignee/components here).
        ArgumentCaptor<String> projectKeyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> assigneeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Iterable<String>> componentsCaptor = ArgumentCaptor.forClass(Iterable.class);
        ArgumentCaptor<Long> typeCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<Long> priorityCaptor = ArgumentCaptor.forClass(Long.class);
        verify(session)
                .createIssue(
                        projectKeyCaptor.capture(),
                        Mockito.anyString(),
                        assigneeCaptor.capture(),
                        componentsCaptor.capture(),
                        Mockito.anyString(),
                        typeCaptor.capture(),
                        priorityCaptor.capture());
        assertEquals(JIRA_PROJECT, projectKeyCaptor.getValue());
        assertEquals("", assigneeCaptor.getValue());
        assertFalse(componentsCaptor.getValue().iterator().hasNext());
        assertEquals(1L, typeCaptor.getValue());
        assertEquals(1L, priorityCaptor.getValue());
    }

    @Test
    void performSuccessFailureWithEnv() throws Exception {
        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);

        JiraCreateIssueNotifier notifier =
                spy(new JiraCreateIssueNotifier(JIRA_PROJECT, DESCRIPTION_PARAM, "", "", 1L, 1L, 1));
        doReturn(site).when(notifier).getSiteForProject(Mockito.any());

        Issue issue = mock(Issue.class);
        when(session.createIssue(
                        Mockito.anyString(),
                        contains(DESCRIPTION),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.anyLong(),
                        Mockito.anyLong()))
                .thenReturn(issue);

        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        ArgumentCaptor<String> projectKeyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> assigneeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Iterable<String>> componentsCaptor = ArgumentCaptor.forClass(Iterable.class);
        ArgumentCaptor<Long> typeCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<Long> priorityCaptor = ArgumentCaptor.forClass(Long.class);
        verify(session)
                .createIssue(
                        projectKeyCaptor.capture(),
                        descriptionCaptor.capture(),
                        assigneeCaptor.capture(),
                        componentsCaptor.capture(),
                        Mockito.anyString(),
                        typeCaptor.capture(),
                        priorityCaptor.capture());
        assertEquals(JIRA_PROJECT, projectKeyCaptor.getValue());
        // ${DESCRIPTION} must actually get expanded, not passed through literally.
        assertThat(descriptionCaptor.getValue(), Matchers.containsString(DESCRIPTION));
        assertThat(descriptionCaptor.getValue(), Matchers.not(Matchers.containsString(DESCRIPTION_PARAM)));
        assertEquals("", assigneeCaptor.getValue());
        assertFalse(componentsCaptor.getValue().iterator().hasNext());
        assertEquals(1L, typeCaptor.getValue());
        assertEquals(1L, priorityCaptor.getValue());
    }

    @Test
    void performFailureFailure() throws Exception {
        JiraCreateIssueNotifier notifier =
                spy(new JiraCreateIssueNotifier(JIRA_PROJECT, DESCRIPTION, ASSIGNEE, COMPONENT, 1L, 1L, 1));
        doReturn(site).when(notifier).getSiteForProject(Mockito.any());

        Issue issue = mock(Issue.class);

        Status status = new Status(null, null, "1", "Open", null, null);
        when(session.createIssue(
                        Mockito.anyString(),
                        contains(DESCRIPTION),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.anyLong(),
                        Mockito.anyLong()))
                .thenReturn(issue);
        when(session.getIssueByKey(Mockito.anyString())).thenReturn(issue);
        when(issue.getStatus()).thenReturn(status);

        assertEquals(0, temporaryDirectory.list().length);

        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        assertEquals(1, temporaryDirectory.list().length);

        // Only this first perform() call creates an issue (the later ones just comment on or
        // reopen it), so this is the one point where a single createIssue invocation can be
        // captured and checked against the notifier's real assignee/component configuration.
        ArgumentCaptor<String> projectKeyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> assigneeCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Iterable<String>> componentsCaptor = ArgumentCaptor.forClass(Iterable.class);
        ArgumentCaptor<Long> typeCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<Long> priorityCaptor = ArgumentCaptor.forClass(Long.class);
        verify(session)
                .createIssue(
                        projectKeyCaptor.capture(),
                        Mockito.contains(DESCRIPTION),
                        assigneeCaptor.capture(),
                        componentsCaptor.capture(),
                        Mockito.anyString(),
                        typeCaptor.capture(),
                        priorityCaptor.capture());
        assertEquals(JIRA_PROJECT, projectKeyCaptor.getValue());
        assertEquals(ASSIGNEE, assigneeCaptor.getValue());
        assertThat(componentsCaptor.getValue(), Matchers.containsInAnyOrder("some", "componentA"));
        assertEquals(1L, typeCaptor.getValue());
        assertEquals(1L, priorityCaptor.getValue());

        when(previousBuild.getResult()).thenReturn(Result.FAILURE);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        assertEquals(1, temporaryDirectory.list().length);

        when(issue.getStatus()).thenReturn(new Status(null, null, "6", "Closed", null, null));
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        assertEquals(1, temporaryDirectory.list().length);
    }

    @Test
    void performFailureSuccessIssueOpen() throws Exception {
        Long typeId = 1L;
        Long priorityId = 0L;
        Integer actionIdOnSuccess = 5;

        JiraCreateIssueNotifier notifier =
                spy(new JiraCreateIssueNotifier(JIRA_PROJECT, "", "", "", typeId, priorityId, actionIdOnSuccess));

        assertEquals(typeId, notifier.getTypeId());
        assertEquals(priorityId, notifier.getPriorityId());
        assertEquals(actionIdOnSuccess, notifier.getActionIdOnSuccess());

        doReturn(site).when(notifier).getSiteForProject(Mockito.any());

        Issue issue = mock(Issue.class);
        Status status = new Status(null, null, "1", "Open", null, null);
        when(session.createIssue(
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.eq(typeId),
                        Mockito.isNull()))
                .thenReturn(issue);
        when(issue.getStatus()).thenReturn(status);
        when(session.getIssueByKey(Mockito.anyString())).thenReturn(issue);

        assertEquals(0, temporaryDirectory.list().length);

        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        assertEquals(1, temporaryDirectory.list().length);

        when(previousBuild.getResult()).thenReturn(Result.FAILURE);
        when(currentBuild.getResult()).thenReturn(Result.SUCCESS);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        verify(session).progressWorkflowAction("null", actionIdOnSuccess);

        assertEquals(1, temporaryDirectory.list().length);
    }

    @Test
    void performFailureSuccessIssueClosedWithComponents() throws Exception {
        JiraCreateIssueNotifier notifier = spy(new JiraCreateIssueNotifier(JIRA_PROJECT, "", "", "", 1L, 1L, 1));
        doReturn(site).when(notifier).getSiteForProject(Mockito.any());

        Issue issue = mock(Issue.class);
        Status status = new Status(null, null, "Closed", null, null, null);

        when(session.createIssue(
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.anyLong(),
                        Mockito.anyLong()))
                .thenReturn(issue);
        when(issue.getStatus()).thenReturn(status);
        when(session.getIssueByKey(Mockito.anyString())).thenReturn(issue);

        assertEquals(0, temporaryDirectory.list().length);

        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        assertEquals(1, temporaryDirectory.list().length);

        when(previousBuild.getResult()).thenReturn(Result.FAILURE);
        when(currentBuild.getResult()).thenReturn(Result.SUCCESS);
        assertTrue(notifier.perform(currentBuild, launcher, buildListener));

        // file should be deleted
        assertEquals(0, temporaryDirectory.list().length);
    }

    @Test
    void isDone() {
        assertTrue(JiraCreateIssueNotifier.isDone(new Status(null, null, "Closed", null, null, null)));
        assertTrue(JiraCreateIssueNotifier.isDone(new Status(null, null, "Done", null, null, null)));
        assertTrue(JiraCreateIssueNotifier.isDone(new Status(null, null, "Resolved", null, null, null)));
        assertTrue(JiraCreateIssueNotifier.isDone(
                new Status(null, null, "Abandoned", null, null, new StatusCategory(null, "Done", null, "done", null))));
        assertFalse(JiraCreateIssueNotifier.isDone(
                new Status(null, null, "Abandoned", null, null, new StatusCategory(null, "ToDo", null, "todo", null))));
    }

    @Test
    void testCreateIssueNotifierExceptionLogging() throws Exception {
        when(previousBuild.getResult()).thenReturn(Result.SUCCESS);
        when(currentBuild.getResult()).thenReturn(Result.FAILURE);
        Throwable throwable = mock(Throwable.class);
        when(buildListener.getLogger()).thenReturn(logger);
        JiraCreateIssueNotifier notifier =
                spy(new JiraCreateIssueNotifier(JIRA_PROJECT, DESCRIPTION_PARAM, "", "", 1L, 1L, 1));
        doReturn(site).when(notifier).getSiteForProject(Mockito.any());
        doThrow(new RestClientException("[Jira] Jira REST createIssue error. Cause: 401 error", throwable))
                .when(session)
                .createIssue(
                        Mockito.anyString(),
                        contains(DESCRIPTION),
                        Mockito.anyString(),
                        Mockito.anyIterable(),
                        Mockito.anyString(),
                        Mockito.anyLong(),
                        Mockito.anyLong());

        notifier.perform(currentBuild, launcher, buildListener);
        verify(logger).println("[Jira] Jira REST createIssue error. Cause: 401 error");
    }

    private static File newFolder(File root, String... subDirs) throws IOException {
        String subFolder = String.join("/", subDirs);
        File result = new File(root, subFolder);
        if (!result.mkdirs()) {
            throw new IOException("Couldn't create folders " + root);
        }
        return result;
    }
}
