package hudson.plugins.jira.integration;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.nullValue;

import hudson.plugins.jira.EmptyFriendlyURLConverter;
import java.net.URL;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/**
 * @author lanwen (Merkushev Kirill)
 */
@WithJenkins
public class EmptyFriendlyURLConverterIntegrationTest {

    /**
     * Requires jenkins rule because of LOGGER usage starts descriptor creating
     */
    @Test
    void shouldHandleMalformedUrlAsString(JenkinsRule j) throws Exception {
        assertThat(new EmptyFriendlyURLConverter().convert(URL.class, "bla"), nullValue());
    }
}
