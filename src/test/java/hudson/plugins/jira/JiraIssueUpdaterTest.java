package hudson.plugins.jira;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.plugins.jira.selector.DefaultIssueSelector;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class JiraIssueUpdaterTest {

    @Test
    void testPipeline(JenkinsRule r) throws Exception {
        WorkflowJob job = r.createProject(WorkflowJob.class);
        job.setDefinition(new CpsFlowDefinition("""
                        jiraCommentIssues(issueSelector: DefaultSelector(), scm: null)
                """, true));
        WorkflowRun b = r.buildAndAssertStatus(Result.FAILURE, job);
        r.assertLogContains(" Unsupported run type", b);
    }

    @Test
    void testPerformWithAbstractBuild(JenkinsRule r) throws Exception {
        FreeStyleProject project = r.createFreeStyleProject();
        project.getPublishersList().add(new JiraIssueUpdater(new DefaultIssueSelector(), null, null));
        FreeStyleBuild build = r.buildAndAssertStatus(Result.FAILURE, project);
        r.assertLogContains(Messages.NoJiraSite(), build);
    }
}
