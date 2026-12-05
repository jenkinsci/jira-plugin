package hudson.plugins.jira.integration.pipeline;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.collection.IsCollectionWithSize.hasSize;
import static org.mockito.Mockito.*;

import com.atlassian.jira.rest.client.api.RestClientException;
import com.google.inject.Inject;
import hudson.model.Node;
import hudson.model.Result;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.plugins.jira.JiraGlobalConfiguration;
import hudson.plugins.jira.JiraSite;
import hudson.plugins.jira.Messages;
import hudson.plugins.jira.pipeline.*;
import hudson.plugins.jira.selector.AbstractIssueSelector;
import java.io.PrintStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Set;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.jenkinsci.plugins.workflow.steps.StepContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@WithJenkins
@ExtendWith(MockitoExtension.class)
class IssueSelectorStepTest {

    @Inject
    private IssueSelectorStep.DescriptorImpl descriptor;

    @Mock
    private AbstractIssueSelector issueSelector;

    @Mock(strictness = Mock.Strictness.LENIENT)
    private TaskListener listener;

    @Mock
    private PrintStream logger;

    @Mock
    private Run run;

    @Mock(strictness = Mock.Strictness.LENIENT)
    private StepContext stepContext;

    private IssueSelectorStep.IssueSelectorStepExecution stepExecution;
    private IssueSelectorStep subject;
    private JenkinsRule jenkinsRule;

    @BeforeEach
    void setUp(JenkinsRule jenkinsRule) throws Exception {
        this.jenkinsRule = jenkinsRule;
        jenkinsRule.getInstance().getInjector().injectMembers(this);

        when(listener.getLogger()).thenReturn(logger);
        when(stepContext.get(Node.class)).thenReturn(jenkinsRule.getInstance());
        when(stepContext.get(Run.class)).thenReturn(run);
        when(stepContext.get(TaskListener.class)).thenReturn(listener);

        subject = (IssueSelectorStep) descriptor.newInstance(new HashMap<>());
        subject.setIssueSelector(issueSelector);
    }

    @Test
    void runWithNullSite() throws Exception {
        stepExecution = spy((IssueSelectorStep.IssueSelectorStepExecution) subject.start(stepContext));
        // doReturn(Optional.empty()).when(stepExecution).getOptionalJiraSite();

        doCallRealMethod().when(run).getParent();
        Set<String> ids = stepExecution.run();

        verify(run, times(1)).setResult(Result.FAILURE);
        assertThat(ids, hasSize(0));
    }

    @Test
    void run() throws Exception {
        JiraSite site = mock(JiraSite.class);
        JiraGlobalConfiguration jiraGlobalConfiguration = JiraGlobalConfiguration.get();
        jiraGlobalConfiguration.setSites(Collections.singletonList(site));
        stepExecution = spy((IssueSelectorStep.IssueSelectorStepExecution) subject.start(stepContext));
        doCallRealMethod().when(run).getParent();

        stepExecution.run();

        verify(run, times(0)).setResult(Result.FAILURE);
        verify(issueSelector).findIssueIds(run, site, listener);
    }

    @Test
    void jiraIssueSelectorWithoutASelectorUsesTheDefaultSelector() throws Exception {
        JiraGlobalConfiguration.get().setSites(Collections.singletonList(mock(JiraSite.class)));
        WorkflowJob job = jenkinsRule.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition("echo \"ids=${jiraIssueSelector()}\"", true));

        // jiraIssueSelector() with no selector used to fail the build with a bare NullPointerException:
        // the selector is an optional @DataBoundSetter, but run() dereferenced it unconditionally and
        // the only catch there is for RestClientException.
        WorkflowRun build = jenkinsRule.buildAndAssertStatus(Result.SUCCESS, job);

        jenkinsRule.assertLogContains(Messages.IssueSelectorStep_NoIssueSelector(), build);
        jenkinsRule.assertLogContains("ids=[]", build);
    }

    @Test
    void runWithRestException() throws Exception {
        JiraSite site = mock(JiraSite.class);
        JiraGlobalConfiguration jiraGlobalConfiguration = JiraGlobalConfiguration.get();
        jiraGlobalConfiguration.setSites(Collections.singletonList(site));
        stepExecution = spy((IssueSelectorStep.IssueSelectorStepExecution) subject.start(stepContext));
        doCallRealMethod().when(run).getParent();
        Throwable throwable = mock(Throwable.class);
        doThrow(new RestClientException("[Jira] Jira REST findIssueIds error. Cause: 401 error", throwable))
                .when(issueSelector)
                .findIssueIds(run, site, listener);
        stepExecution.run();
        verify(run, times(1)).setResult(Result.FAILURE);
        verify(logger).println("[Jira] Jira REST findIssueIds error. Cause: 401 error");
    }
}
