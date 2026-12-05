package hudson.plugins.jira.integration.pipeline;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.doThrow;

import com.atlassian.jira.rest.client.api.RestClientException;
import hudson.EnvVars;
import hudson.Launcher;
import hudson.model.*;
import hudson.plugins.jira.JiraGlobalConfiguration;
import hudson.plugins.jira.JiraSession;
import hudson.plugins.jira.JiraSite;
import hudson.plugins.jira.model.JiraIssueField;
import hudson.plugins.jira.pipeline.*;
import hudson.plugins.jira.selector.ExplicitIssueSelector;
import hudson.util.FormValidation;
import io.jenkins.plugins.casc.misc.JenkinsConfiguredWithCodeRule;
import io.jenkins.plugins.casc.misc.junit.jupiter.WithJenkinsConfiguredWithCode;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.jvnet.hudson.test.JenkinsRule;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** @author Dmitry Frolov tekillaz.dev@gmail.com */
@WithJenkinsConfiguredWithCode
@ExtendWith(MockitoExtension.class)
class IssueFieldUpdateStepTest {

    private static final String BUILD_NUMBER_VAR = "${BUILD_NUMBER}";

    @Mock(strictness = Mock.Strictness.LENIENT)
    JiraSite site;

    @Mock(strictness = Mock.Strictness.LENIENT)
    JiraSession session;

    @Mock
    PrintStream logger;

    @Mock(strictness = Mock.Strictness.LENIENT)
    AbstractBuild build;

    @Mock(strictness = Mock.Strictness.LENIENT)
    Launcher launcher;

    @Mock(strictness = Mock.Strictness.LENIENT)
    BuildListener listener;

    @Mock
    AbstractProject project;

    @Mock(strictness = Mock.Strictness.LENIENT)
    Job job;

    private JenkinsRule r;

    @BeforeEach
    void before(JenkinsConfiguredWithCodeRule r) {
        this.r = r;
        when(build.getParent()).thenReturn(project);
        when(build.getProject()).thenReturn(project);
        when(listener.getLogger()).thenReturn(logger);
        doReturn(session).when(site).getSession(any());
        JiraGlobalConfiguration.get().setSites(Collections.singletonList(site));
        //    when(jiraGlobalConfiguration.getSites()).thenReturn(sites);
        //    .getSession(build.getParent())).thenReturn(session);
        when(job.getBuild(any())).thenReturn(build);
    }

    @Test
    void checkPrepareFieldId() {

        // A bare number is the shorthand for a custom field; everything else is a Jira field id
        // already. Built-in names used to be prefixed too, so "labels" went out as
        // "customfield_labels" and Jira rejected it.
        List<String> fieldTest = Arrays.asList("10100", " 10100 ", "customfield_10100", "labels", "duedate");

        List<String> fieldAfter =
                Arrays.asList("customfield_10100", "customfield_10100", "customfield_10100", "labels", "duedate");

        IssueFieldUpdateStep jifu = new IssueFieldUpdateStep(null, null, "");
        for (int i = 0; i < fieldTest.size(); i++) {
            assertEquals(fieldAfter.get(i), jifu.prepareFieldId(fieldTest.get(i)), "Check field id conversion #" + i);
        }
    }

    @Test
    void checkFieldIdRejectsAnEmptyValue() {
        IssueFieldUpdateStep.DescriptorImpl descriptor = new IssueFieldUpdateStep.DescriptorImpl();

        assertEquals(FormValidation.Kind.WARNING, descriptor.doCheckFieldId(" ").kind);
    }

    @Test
    void checkFieldIdRejectsCharactersOutsideWordCharacters() {
        IssueFieldUpdateStep.DescriptorImpl descriptor = new IssueFieldUpdateStep.DescriptorImpl();

        assertEquals(FormValidation.Kind.ERROR, descriptor.doCheckFieldId("field-id!").kind);
    }

    @Test
    void checkFieldIdAcceptsABuiltInFieldName() {
        IssueFieldUpdateStep.DescriptorImpl descriptor = new IssueFieldUpdateStep.DescriptorImpl();

        assertEquals(FormValidation.Kind.OK, descriptor.doCheckFieldId("labels").kind);
    }

    @Test
    void labelsAreSentAsAListOfStrings() throws Exception {
        EnvVars env = new EnvVars();
        env.put("BUILD_NUMBER", "42");
        when(build.getEnvironment(listener)).thenReturn(env);

        final List<JiraIssueField> fieldsAfter = new ArrayList<>();
        doAnswer(invocation -> {
                    fieldsAfter.addAll((List<JiraIssueField>) invocation.getArguments()[1]);
                    return null;
                })
                .when(session)
                .addFields(anyString(), anyList());

        IssueFieldUpdateStep jifu = spy(new IssueFieldUpdateStep(
                new ExplicitIssueSelector("ISSUE-1"), "labels", "alpha, beta, build-${BUILD_NUMBER}"));
        jifu.perform(build, null, launcher, listener);

        // Jira wants a JSON array here, not the bare string the step used to send for every field.
        assertEquals("labels", fieldsAfter.get(0).getId());
        assertEquals(
                Arrays.asList("alpha", "beta", "build-42"), fieldsAfter.get(0).getValue());
    }

    @Test
    void shouldFailIfSelectorIsNull() throws IOException, InterruptedException {
        IssueFieldUpdateStep jifu = spy(new IssueFieldUpdateStep(null, "", ""));
        assertThrows(IOException.class, () -> jifu.perform(build, null, launcher, listener));
    }

    //  @ConfiguredWithCode("single-site.yml")
    @Test
    void checkSubmit() throws InterruptedException, IOException {
        Random random = new Random();
        Integer randomBuildNumber = random.nextInt(85) + 15; // random number 15 < r < 99
        String issueId = "ISSUE-" + random.nextInt(1000) + 999;
        String beforeFieldid = String.valueOf(10000 + random.nextInt(100));
        String beforeFieldValue = "Some comment, build #${BUILD_NUMBER}";

        EnvVars env = new EnvVars();
        env.put("BUILD_NUMBER", randomBuildNumber.toString());
        when(build.getEnvironment(listener)).thenReturn(env);

        final ExplicitIssueSelector issueSelector = new ExplicitIssueSelector(issueId);
        final List<String> issuesAfter = new ArrayList<String>();
        final List<JiraIssueField> fieldsAfter = new ArrayList<JiraIssueField>();

        doAnswer(invocation -> {
                    String id = (String) invocation.getArguments()[0];
                    List<JiraIssueField> jif = (List<JiraIssueField>) invocation.getArguments()[1];
                    issuesAfter.add(id);
                    fieldsAfter.addAll(jif);
                    return null;
                })
                .when(session)
                .addFields(anyString(), anyList());

        IssueFieldUpdateStep jifu = spy(new IssueFieldUpdateStep(issueSelector, beforeFieldid, beforeFieldValue));
        jifu.perform(build, null, launcher, listener);

        assertEquals(issuesAfter.get(0), issueId, "Check issue value");
        assertEquals("customfield_" + beforeFieldid, fieldsAfter.get(0).getId());
        assertThat(fieldsAfter.get(0).getValue().toString(), containsString("build #" + randomBuildNumber.toString()));

        jifu.perform(build, null, env, launcher, listener);
        assertThat(fieldsAfter.get(1).getValue().toString(), containsString("build #" + randomBuildNumber.toString()));
    }

    @Test
    void testPipeline() throws Exception {
        WorkflowJob job = r.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition("""
                        jiraUpdateIssueField(
                                issueSelector: ExplicitSelector("JIRA-123"),
                                fieldId: "field",
                                fieldValue: "value"
                            )
                """, true));
        r.buildAndAssertStatus(Result.SUCCESS, job);
    }

    @Test
    void issueFieldFindIssueIdsRestException() throws IOException, InterruptedException {
        Random random = new Random();
        Integer randomBuildNumber = random.nextInt(85) + 15; // random number 15 < r < 99
        String issueId = "ISSUE-" + random.nextInt(1000) + 999;
        String beforeFieldid = String.valueOf(10000 + random.nextInt(100));
        String beforeFieldValue = "Some comment, build #${BUILD_NUMBER}";

        EnvVars env = new EnvVars();
        env.put("BUILD_NUMBER", randomBuildNumber.toString());
        when(build.getEnvironment(listener)).thenReturn(env);

        final ExplicitIssueSelector issueSelector = spy(new ExplicitIssueSelector(issueId));
        Throwable throwable = mock(Throwable.class);
        PrintStream logger = mock(PrintStream.class);
        when(listener.getLogger()).thenReturn(logger);
        final List<String> issuesAfter = new ArrayList<String>();
        final List<JiraIssueField> fieldsAfter = new ArrayList<JiraIssueField>();
        doAnswer(invocation -> {
                    String id = (String) invocation.getArguments()[0];
                    List<JiraIssueField> jif = (List<JiraIssueField>) invocation.getArguments()[1];
                    issuesAfter.add(id);
                    fieldsAfter.addAll(jif);
                    return null;
                })
                .when(session)
                .addFields(anyString(), anyList());

        IssueFieldUpdateStep jifu = spy(new IssueFieldUpdateStep(issueSelector, beforeFieldid, beforeFieldValue));
        doThrow(new RestClientException("[Jira] Jira REST findIssueIds error. Cause: 401 error", throwable))
                .when(issueSelector)
                .findIssueIds(build, site, listener);
        jifu.perform(build, null, launcher, listener);
        verify(logger).println("[Jira] Jira REST findIssueIds error. Cause: 401 error");
    }

    @Test
    void issueFieldSubmitFieldsRestException() throws IOException, InterruptedException {
        Random random = new Random();
        Integer randomBuildNumber = random.nextInt(85) + 15; // random number 15 < r < 99
        String issueId = "ISSUE-" + random.nextInt(1000) + 999;
        String beforeFieldid = String.valueOf(10000 + random.nextInt(100));
        String beforeFieldValue = "Some comment, build #${BUILD_NUMBER}";

        EnvVars env = new EnvVars();
        env.put("BUILD_NUMBER", randomBuildNumber.toString());
        when(build.getEnvironment(listener)).thenReturn(env);

        final ExplicitIssueSelector issueSelector = new ExplicitIssueSelector(issueId);
        Throwable throwable = mock(Throwable.class);
        PrintStream logger = mock(PrintStream.class);
        when(listener.getLogger()).thenReturn(logger);
        final List<String> issuesAfter = new ArrayList<String>();
        final List<JiraIssueField> fieldsAfter = new ArrayList<JiraIssueField>();
        doAnswer(invocation -> {
                    String id = (String) invocation.getArguments()[0];
                    List<JiraIssueField> jif = (List<JiraIssueField>) invocation.getArguments()[1];
                    issuesAfter.add(id);
                    fieldsAfter.addAll(jif);
                    return null;
                })
                .when(session)
                .addFields(anyString(), anyList());

        IssueFieldUpdateStep jifu = spy(new IssueFieldUpdateStep(issueSelector, beforeFieldid, beforeFieldValue));
        doThrow(new RestClientException("[Jira] Jira REST submitFields error. Cause: 401 error", throwable))
                .when(jifu)
                .submitFields(any(JiraSession.class), anyString(), anyList(), any(PrintStream.class));
        jifu.perform(build, null, launcher, listener);
        verify(logger).println("[Jira] Jira REST submitFields error. Cause: 401 error");
    }
}
