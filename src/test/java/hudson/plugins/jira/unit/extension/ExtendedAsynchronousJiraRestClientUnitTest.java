package hudson.plugins.jira.unit.extension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.plugins.jira.extension.ExtendedAsynchronousJiraRestClient;
import java.net.URI;
import org.junit.jupiter.api.Test;

class ExtendedAsynchronousJiraRestClientUnitTest {

    @Test
    void isCloudUriRecognizesApiAtlassianComAndKnownCloudDomains() {
        assertTrue(ExtendedAsynchronousJiraRestClient.isCloudUri(URI.create("https://mycompany.atlassian.net/")));
        assertTrue(ExtendedAsynchronousJiraRestClient.isCloudUri(
                URI.create("https://api.atlassian.com/ex/jira/cloud-id-123/")));
        assertTrue(ExtendedAsynchronousJiraRestClient.isCloudUri(URI.create("https://mycompany.jira.com/")));
    }

    @Test
    void isCloudUriRejectsDataCenterAndLocalDomains() {
        assertFalse(ExtendedAsynchronousJiraRestClient.isCloudUri(URI.create("https://jira.mycompany.internal/")));
        assertFalse(ExtendedAsynchronousJiraRestClient.isCloudUri(URI.create("http://localhost:8080/")));
    }
}
