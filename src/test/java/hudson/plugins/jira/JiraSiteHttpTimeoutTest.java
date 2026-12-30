package hudson.plugins.jira;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.atlassian.httpclient.apache.httpcomponents.ApacheAsyncHttpClient;
import com.atlassian.httpclient.api.Response;
import com.atlassian.jira.rest.client.auth.BasicHttpAuthenticationHandler;
import com.atlassian.sal.api.executor.ThreadLocalContextManager;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import hudson.plugins.jira.extension.ExtendedJiraRestClient;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * Drives a real request through the vendored HTTP client built from {@link JiraSite#getHttpClientOptions()}, so
 * the site's "Read timeout" is proven to reach the socket rather than only the options object.
 */
@WithJenkins
class JiraSiteHttpTimeoutTest {

    private static final String PATH = "/rest/api/2/serverInfo";

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void readTimeoutAbortsSlowResponse(JenkinsRule r) {
        wireMock.stubFor(get(urlPathEqualTo(PATH)).willReturn(okJson("{}").withFixedDelay(5_000)));
        JiraSite site = siteWithTimeouts(30, 1);

        ExecutionException e = assertThrows(ExecutionException.class, () -> request(site));

        assertTrue(hasCause(e, SocketTimeoutException.class), () -> "expected a socket timeout, got " + e);
    }

    @Test
    void slowResponseWithinReadTimeoutIsNotCutAtConnectTimeout(JenkinsRule r) throws Exception {
        wireMock.stubFor(get(urlPathEqualTo(PATH)).willReturn(okJson("{}").withFixedDelay(3_000)));
        JiraSite site = siteWithTimeouts(1, 10);

        assertEquals(200, request(site).getStatusCode());
    }

    @Test
    void eachSiteUsesItsOwnReadTimeout(JenkinsRule r) {
        wireMock.stubFor(get(urlPathMatching("/rest/api/.*/serverInfo"))
                .willReturn(okJson("{}").withFixedDelay(5_000)));
        createRestClient(siteWithTimeouts(30, 30));
        ExtendedJiraRestClient secondSite = createRestClient(siteWithTimeouts(30, 1));

        ExecutionException e = assertThrows(
                ExecutionException.class,
                () -> secondSite.getMetadataClient().getServerInfo().get(15, TimeUnit.SECONDS));

        assertTrue(hasCause(e, SocketTimeoutException.class), () -> "expected a socket timeout, got " + e);
    }

    /** Nothing closes the client of a discarded session, so an idle one must not hold threads (JENKINS-50643). */
    @Test
    void idleSessionsHoldNoHttpThreads(JenkinsRule r) {
        Set<Thread> before = httpThreads();

        for (int i = 0; i < 10; i++) {
            createRestClient(siteWithTimeouts(10, 30));
        }

        Set<Thread> started = httpThreads();
        started.removeAll(before);
        assertEquals(Set.of(), started);
    }

    private static ExtendedJiraRestClient createRestClient(JiraSite site) {
        return new JiraSite.ExtendedAsynchronousJiraRestClientFactory()
                .create(
                        URI.create(wireMock.baseUrl()),
                        new BasicHttpAuthenticationHandler("user", "token"),
                        site.getHttpClientOptions());
    }

    private static Set<Thread> httpThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(t ->
                        t.getName().startsWith("httpclient-io") || t.getName().startsWith("I/O dispatcher"))
                .collect(Collectors.toSet());
    }

    private static JiraSite siteWithTimeouts(int connectSeconds, int readSeconds) {
        JiraSite site = new JiraSite(wireMock.baseUrl());
        site.setTimeout(connectSeconds);
        site.setReadTimeout(readSeconds);
        return site;
    }

    private static Response request(JiraSite site) throws Exception {
        ApacheAsyncHttpClient<Void> client = new ApacheAsyncHttpClient<>(
                () -> "jira-plugin-test",
                event -> null,
                new NoOpThreadLocalContextManager(),
                site.getHttpClientOptions());
        return client.newRequest(wireMock.baseUrl() + PATH).get().get(15, TimeUnit.SECONDS);
    }

    private static boolean hasCause(Throwable t, Class<? extends Throwable> type) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (type.isInstance(c)) {
                return true;
            }
        }
        return false;
    }

    private static final class NoOpThreadLocalContextManager implements ThreadLocalContextManager<Void> {
        @Override
        public Void getThreadLocalContext() {
            return null;
        }

        @Override
        public void setThreadLocalContext(Void context) {
            // The test client carries no thread-local context.
        }

        @Override
        public void clearThreadLocalContext() {
            // Nothing was set, so there is nothing to clear.
        }
    }
}
