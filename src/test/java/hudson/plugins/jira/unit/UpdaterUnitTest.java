package hudson.plugins.jira.unit;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.atlassian.jira.rest.client.api.RestClientException;
import com.atlassian.jira.rest.client.api.domain.Comment;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.Run;
import hudson.plugins.jira.JiraSession;
import hudson.plugins.jira.JiraSite;
import hudson.plugins.jira.RunScmChangeExtractor;
import hudson.plugins.jira.Updater;
import hudson.plugins.jira.model.JiraIssue;
import hudson.scm.ChangeLogSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.mockito.stubbing.Answer;

/**
 * Unit tests for the Jira {@link Updater}.
 *
 * @author kutzi
 */
@SuppressWarnings("unchecked")
public class UpdaterUnitTest {

    /**
     * Checks if issues are correctly removed from the carry over list.
     */
    @Test
    @org.jvnet.hudson.test.Issue("17156")
    void issueIsRemovedFromCarryOverListAfterSubmission() {
        // mock build:
        FreeStyleBuild build = mock(FreeStyleBuild.class);
        FreeStyleProject project = mock(FreeStyleProject.class);
        when(build.getParent()).thenReturn(project);
        when(build.getProject()).thenReturn(project);
        ChangeLogSet changeLogSet = ChangeLogSet.createEmpty(build);
        when(build.getChangeSet()).thenReturn(changeLogSet);
        when(build.getResult()).thenReturn(Result.SUCCESS);

        final JiraIssue firstIssue = new JiraIssue("FOOBAR-1", "Title");
        final JiraIssue secondIssue = new JiraIssue("ALIBA-1", "Title");
        final JiraIssue thirdIssue = new JiraIssue("MOONA-1", "Title");
        final JiraIssue deletedIssue = new JiraIssue("FOOBAR-2", "Title");
        final JiraIssue forbiddenIssue = new JiraIssue("LASSO-17", "Title");

        // assume that there is a following list of jira issues from scm commit messages out of
        // hudson.plugins.jira.JiraCarryOverAction
        Set<JiraIssue> issues = new HashSet(Arrays.asList(firstIssue, secondIssue, forbiddenIssue, thirdIssue));

        // mock Jira session:
        JiraSession session = mock(JiraSession.class);

        final List<Comment> comments = new ArrayList<>();

        Answer answer = (Answer<Object>) invocation -> {
            Comment c = Comment.createWithGroupLevel(
                    (String) invocation.getArguments()[0], (String) invocation.getArguments()[1]);
            comments.add(c);
            return null;
        };

        doAnswer(answer)
                .when(session)
                .addComment(eq(firstIssue.getKey()), Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
        doAnswer(answer)
                .when(session)
                .addComment(eq(secondIssue.getKey()), Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
        doAnswer(answer)
                .when(session)
                .addComment(eq(thirdIssue.getKey()), Mockito.anyString(), Mockito.anyString(), Mockito.anyString());

        // issue for the caught exception
        doThrow(new RestClientException(new Throwable(), 404))
                .when(session)
                .addComment(eq(deletedIssue.getKey()), Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
        doThrow(new RestClientException(new Throwable(), 403))
                .when(session)
                .addComment(eq(forbiddenIssue.getKey()), Mockito.anyString(), Mockito.anyString(), Mockito.anyString());

        final String groupVisibility = "";
        final String roleVisibility = "";

        Updater updaterCurrent = new Updater(build.getParent().getScm());

        updaterCurrent.submitComments(
                build, System.out, "http://jenkins", issues, session, false, false, groupVisibility, roleVisibility);

        // expected issue list
        final Set<JiraIssue> expectedIssuesToCarryOver = new LinkedHashSet();
        expectedIssuesToCarryOver.add(forbiddenIssue);
        assertThat(issues, is(expectedIssuesToCarryOver));
    }

    @Test
    void getChangesUsingReflectionForunknownJob() {
        Run run = mock(Run.class);
        assertThrows(IllegalArgumentException.class, () -> RunScmChangeExtractor.getChangesUsingReflection(run));
    }

    /**
     * Test formatting of scm entry change time.
     *
     */
    @Test
    void appendChangeTimestampToDescription() {
        Updater updater = new Updater(null);
        StringBuilder description = new StringBuilder();
        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 0, 1, 0, 0, 0);
        JiraSite site = mock(JiraSite.class);
        when(site.getDateTimePattern()).thenReturn("yyyy-MM-dd HH:mm:ss");
        updater.appendChangeTimestampToDescription(description, site, calendar.getTimeInMillis());
        System.out.println(description.toString());
        assertThat(description.toString(), equalTo("2016-01-01 00:00:00"));
    }

    /**
     * Test formatting of scm entry change description
     * when no format is provided (e.g. when null).
     *
     */
    @Test
    void appendChangeTimestampToDescriptionNullFormat() {
        // set default locale -> predictable test without explicit format
        Locale.setDefault(Locale.ENGLISH);

        Updater updater = new Updater(null);
        JiraSite site = mock(JiraSite.class);
        when(site.isAppendChangeTimestamp()).thenReturn(true);
        when(site.getDateTimePattern()).thenReturn(null);
        // when(site.getDateTimePattern()).thenReturn("d/M/yy hh:mm a");

        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 0, 1, 0, 0, 0);

        StringBuilder builder = new StringBuilder();
        updater.appendChangeTimestampToDescription(builder, site, calendar.getTimeInMillis());
        assertThat(builder.toString(), equalTo("1/1/16 12:00 AM"));
    }

    /**
     * Test formatting of scm entry change description
     * when no format is provided (e.g. when empty string).
     *
     */
    @Test
    void appendChangeTimestampToDescriptionNoFormat() {
        // set default locale -> predictable test without explicit format
        Locale.setDefault(Locale.ENGLISH);

        Updater updater = new Updater(null);
        JiraSite site = mock(JiraSite.class);
        when(site.isAppendChangeTimestamp()).thenReturn(true);
        when(site.getDateTimePattern()).thenReturn(null);
        // when(site.getDateTimePattern()).thenReturn("d/M/yy hh:mm a");

        Calendar calendar = Calendar.getInstance();
        calendar.set(2016, 0, 1, 0, 0, 0);

        StringBuilder builder = new StringBuilder();
        updater.appendChangeTimestampToDescription(builder, site, calendar.getTimeInMillis());
        assertThat(builder.toString(), equalTo("1/1/16 12:00 AM"));
    }
}
