package hudson.plugins.jira;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.atlassian.httpclient.api.factory.HttpClientOptions;
import com.cloudbees.plugins.credentials.common.StandardUsernamePasswordCredentials;
import hudson.model.Descriptor.FormException;
import hudson.model.Job;
import hudson.plugins.jira.model.JiraIssue;
import hudson.util.XStream2;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JiraSiteUnitTest {

    private URL validPrimaryUrl;

    private URL exampleOrg;

    @BeforeEach
    void init() throws MalformedURLException {
        validPrimaryUrl = new URL("https://nonexistent.url");
        exampleOrg = new URL("https://example.org/");
    }

    @Test
    void deserializeWithoutCredentials() {
        JiraSite site = new JiraSite(exampleOrg, null, (String) null, false, false, null, false, null, null, true);

        XStream2 xStream2 = new XStream2();
        String xml = xStream2.toXML(site);

        assertThat(xml, not(containsString("credentialsId")));

        JiraSite site1 = (JiraSite) xStream2.fromXML(xml);

        assertNotNull(site1.url);
        assertEquals(exampleOrg, site1.url);
        assertNull(site1.credentialsId);
    }

    @Test
    void alternativeURLNotNull() throws FormException {
        JiraSite site = new JiraSite(
                validPrimaryUrl,
                exampleOrg,
                (StandardUsernamePasswordCredentials) null,
                false,
                false,
                null,
                false,
                null,
                null,
                true);
        assertNotNull(site.getAlternativeUrl());
        assertEquals(exampleOrg, site.getAlternativeUrl());
    }

    @Test
    void ensureUrlEndsWithSlash() {
        JiraSite jiraSite = new JiraSite(validPrimaryUrl.toExternalForm());
        jiraSite.setAlternativeUrl(exampleOrg.toExternalForm());
        assertTrue(jiraSite.getUrl().toExternalForm().endsWith("/"));
        assertTrue(jiraSite.getAlternativeUrl().toExternalForm().endsWith("/"));
        URL url1 = JiraSite.toURL(validPrimaryUrl.toExternalForm());
        URL url2 = JiraSite.toURL(exampleOrg.toExternalForm());
        assertTrue(url1.toExternalForm().endsWith("/"));
        assertTrue(url2.toExternalForm().endsWith("/"));
    }

    @Test
    void urlNulls() {
        JiraSite jiraSite = new JiraSite(validPrimaryUrl.toExternalForm());
        jiraSite.setAlternativeUrl(" ");
        assertNotNull(jiraSite.getUrl());
        assertNull(jiraSite.getAlternativeUrl());
    }

    @Test
    void toUrlConvertsEmptyStringToNull() {
        URL emptyString = JiraSite.toURL("");
        assertNull(emptyString);
    }

    @Test
    void toUrlConvertsOnlyWhitespaceToNull() {
        URL whitespace = JiraSite.toURL(" ");
        assertNull(whitespace);
    }

    @Test
    void ensureMainUrlIsMandatory() {
        assertThrows(AssertionError.class, () -> {
            new JiraSite("");
        });
    }

    @Test
    void ensureAlternativeUrlIsNotMandatory() {
        JiraSite jiraSite = new JiraSite(validPrimaryUrl.toExternalForm());
        jiraSite.setAlternativeUrl("");
        assertNull(jiraSite.getAlternativeUrl());
    }

    @Test
    void malformedUrl() {
        assertThrows(AssertionError.class, () -> {
            new JiraSite("malformed.url");
        });
    }

    @Test
    void malformedAlternativeUrl() {
        JiraSite jiraSite = new JiraSite(validPrimaryUrl.toExternalForm());
        assertThrows(AssertionError.class, () -> jiraSite.setAlternativeUrl("malformed.url"));
    }

    @Test
    void credentialsAreNullByDefault() {
        JiraSite jiraSite = new JiraSite(exampleOrg.toExternalForm());
        jiraSite.setCredentialsId("");
        assertNull(jiraSite.getCredentialsId());
    }

    @Test
    void siteAsProjectProperty() throws Exception {
        JiraSite jiraSite = new JiraSite(new URL("https://foo.org/").toExternalForm());
        Job<?, ?> job = mock(Job.class);
        JiraProjectProperty jpp = mock(JiraProjectProperty.class);
        when(job.getProperty(JiraProjectProperty.class)).thenReturn(jpp);
        when(jpp.getSite()).thenReturn(jiraSite);

        assertEquals(jiraSite.getUrl(), JiraSite.get(job).getUrl());
    }

    @Test
    void getIssueWithoutSession() throws Exception {
        JiraSite jiraSite = new JiraSite(new URL("https://foo.org/").toExternalForm());
        // Verify that no session will be created
        assertNull(jiraSite.getSession(null));
        JiraIssue issue = jiraSite.getIssue("JIRA-1235");
        assertNull(issue);
    }

    @Test
    void ensureMaxIssuesFromJqlEndsUpMaxAllowed() throws MalformedURLException {
        JiraSite jiraSite = new JiraSite(new URL("https://example1.org/").toExternalForm());
        jiraSite.setMaxIssuesFromJqlSearch(6000);
        assertEquals(5000, jiraSite.getMaxIssuesFromJqlSearch());
    }

    @Test
    void httpClientOptionsMapConnectAndReadTimeouts() {
        JiraSite jiraSite = new JiraSite(exampleOrg.toExternalForm());
        jiraSite.setTimeout(7);
        jiraSite.setReadTimeout(42);

        HttpClientOptions options = jiraSite.getHttpClientOptions();

        assertEquals(TimeUnit.SECONDS.toMillis(7), options.getConnectionTimeout());
        assertEquals(TimeUnit.SECONDS.toMillis(42), options.getSocketTimeout());
    }
}
