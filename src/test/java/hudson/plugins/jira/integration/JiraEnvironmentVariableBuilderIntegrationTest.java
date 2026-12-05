package hudson.plugins.jira.integration;

import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.plugins.jira.JiraEnvironmentVariableBuilder;
import hudson.plugins.jira.selector.DefaultIssueSelector;
import hudson.plugins.jira.selector.ExplicitIssueSelector;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class JiraEnvironmentVariableBuilderIntegrationTest {

    @Test
    public void testHasIssueSelectors_HasDefaultSelector(JenkinsRule r) {
        JiraEnvironmentVariableBuilder builder = new JiraEnvironmentVariableBuilder(null);
        assertThat(builder.getIssueSelector(), instanceOf(DefaultIssueSelector.class));
        JiraEnvironmentVariableBuilder.DescriptorImpl descriptor =
                (JiraEnvironmentVariableBuilder.DescriptorImpl) r.jenkins.getDescriptor(builder.getClass());
        assertTrue(descriptor.hasIssueSelectors());
    }

    @Test
    public void testHasIssueSelectors(JenkinsRule r) {
        ExplicitIssueSelector explicitIssueSelector = new ExplicitIssueSelector();
        JiraEnvironmentVariableBuilder builder = new JiraEnvironmentVariableBuilder(explicitIssueSelector);
        assertEquals(explicitIssueSelector, builder.getIssueSelector());
        JiraEnvironmentVariableBuilder.DescriptorImpl descriptor =
                (JiraEnvironmentVariableBuilder.DescriptorImpl) r.jenkins.getDescriptor(builder.getClass());
        assertTrue(descriptor.hasIssueSelectors());
    }
}
