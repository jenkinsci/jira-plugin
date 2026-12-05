package hudson.plugins.jira.unit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.plugins.jira.JiraVersionCreator;
import hudson.plugins.jira.JiraVersionCreatorBuilder;
import hudson.util.XStream2;
import org.junit.jupiter.api.Test;

class JiraVersionCreatorBuilderUnitTest {

    private final XStream2 xStream2 = new XStream2();

    @Test
    void readResolveSetsFailIfAlreadyExistsWhenMissingInConfig() {
        String xml = """
    <hudson.plugins.jira.JiraVersionCreatorBuilder>
      <jiraVersion>1.0</jiraVersion>
      <jiraProjectKey>PROJ</jiraProjectKey>
    </hudson.plugins.jira.JiraVersionCreatorBuilder>
    """;
        JiraVersionCreatorBuilder builder = (JiraVersionCreatorBuilder) xStream2.fromXML(xml);

        assertTrue(builder.isFailIfAlreadyExists());

        xml = """
    <hudson.plugins.jira.JiraVersionCreator>
      <jiraVersion>1.2</jiraVersion>
      <jiraProjectKey>PROJ</jiraProjectKey>
    </hudson.plugins.jira.JiraVersionCreator>
    """;
        JiraVersionCreator notifier = (JiraVersionCreator) xStream2.fromXML(xml);

        assertThat(notifier.getJiraProjectKey(), is("PROJ"));
        assertThat(notifier.getJiraVersion(), is("1.2"));
        assertTrue(notifier.isFailIfAlreadyExists());
    }

    @Test
    void readResolvePresentInConfig() {
        String xml = """
    <hudson.plugins.jira.JiraVersionCreatorBuilder>
      <jiraVersion>1.0</jiraVersion>
      <jiraProjectKey>PROJ</jiraProjectKey>
      <failIfAlreadyExists>false</failIfAlreadyExists>
    </hudson.plugins.jira.JiraVersionCreatorBuilder>
    """;
        JiraVersionCreatorBuilder builder = (JiraVersionCreatorBuilder) xStream2.fromXML(xml);

        assertFalse(builder.isFailIfAlreadyExists());

        xml = """
    <hudson.plugins.jira.JiraVersionCreator>
      <jiraVersion>1.0</jiraVersion>
      <jiraProjectKey>PROJ</jiraProjectKey>
      <failIfAlreadyExists>false</failIfAlreadyExists>
    </hudson.plugins.jira.JiraVersionCreator>
    """;
        JiraVersionCreator notifier = (JiraVersionCreator) xStream2.fromXML(xml);

        assertFalse(notifier.isFailIfAlreadyExists());
    }
}
