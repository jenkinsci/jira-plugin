package hudson.plugins.jira.integration;

import static org.mockito.Mockito.*;

import hudson.model.Result;
import hudson.plugins.jira.JiraGlobalConfiguration;
import hudson.plugins.jira.JiraSite;
import java.util.Collections;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class JiraIssueUpdateBuilderIntegrationTest {

    private JiraSite site;

    @BeforeEach
    void createMocks() {
        site = mock(JiraSite.class);
    }

    @Test
    void testPipelineWithJiraSite(JenkinsRule r) throws Exception {
        JiraGlobalConfiguration jiraGlobalConfiguration = JiraGlobalConfiguration.get();
        jiraGlobalConfiguration.setSites(Collections.singletonList(site));
        doReturn(true).when(site).progressMatchingIssues(anyString(), anyString(), anyString(), any());
        WorkflowJob job = r.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition("""
                        jiraExecuteWorkflow(jqlSearch: 'search', workflowActionName: 'action', comment: 'comment')
                """, true));
        WorkflowRun b = r.buildAndAssertStatus(Result.SUCCESS, job);
        r.assertLogContains("[Jira] Updating issues using workflow action action.", b);
        verify(site).progressMatchingIssues(eq("search"), eq("action"), eq("comment"), any());
    }
}
