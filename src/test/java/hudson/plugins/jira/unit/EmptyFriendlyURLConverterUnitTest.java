package hudson.plugins.jira.unit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.nullValue;

import hudson.plugins.jira.EmptyFriendlyURLConverter;
import java.net.URL;
import org.apache.commons.lang3.StringUtils;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * @author lanwen (Merkushev Kirill)
 */
public class EmptyFriendlyURLConverterUnitTest {

    public static final String SOME_VALID_URL = "http://localhost/";

    @Test
    void shouldHandleURLClass() throws Exception {
        URL someUrl = new URL(SOME_VALID_URL);
        assertThat(new EmptyFriendlyURLConverter().convert(URL.class, someUrl), Matchers.is(someUrl));
    }

    @Test
    void shouldHandleStringClass() throws Exception {
        assertThat(
                new EmptyFriendlyURLConverter().convert(URL.class, SOME_VALID_URL),
                Matchers.is(new URL(SOME_VALID_URL)));
    }

    @Test
    void shouldHandleNull() throws Exception {
        assertThat(new EmptyFriendlyURLConverter().convert(URL.class, null), nullValue());
    }

    @Test
    void shouldHandleEmptyString() throws Exception {
        assertThat(new EmptyFriendlyURLConverter().convert(URL.class, StringUtils.EMPTY), nullValue());
    }

    @Test
    void shouldHandleNullAsString() throws Exception {
        assertThat(new EmptyFriendlyURLConverter().convert(URL.class, "null"), nullValue());
    }
}
