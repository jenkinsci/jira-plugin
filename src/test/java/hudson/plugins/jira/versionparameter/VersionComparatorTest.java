package hudson.plugins.jira.versionparameter;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.atlassian.jira.rest.client.api.domain.Version;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.hamcrest.collection.ArrayMatching;
import org.junit.jupiter.api.Test;

class VersionComparatorTest {

    @Test
    void complexCompare() {
        String[] input = {
            "9.9.9.9.9",
            "V-5.2.3",
            "PDFREPORT-2.3.4",
            "PDFREPORT-2.3",
            "1.12.2.3.4",
            "1.3.4",
            "PDFREPORT-",
            "1.1.1.2",
            "VER 1.0",
            "1.1.1.1",
            "FOO-1.1.1-RC1",
            "FOO-1.1.1-RC2",
            "1.1.1-RC1",
            "1.1.1-RC2",
        };

        String[] expected = {
            "9.9.9.9.9",
            "1.12.2.3.4",
            "1.3.4",
            "1.1.1.2",
            "1.1.1.1",
            "1.1.1-RC2",
            "1.1.1-RC1",
            "VER 1.0",
            "V-5.2.3",
            "PDFREPORT-2.3.4",
            "PDFREPORT-2.3",
            "PDFREPORT-",
            "FOO-1.1.1-RC2",
            "FOO-1.1.1-RC1",
        };

        List<String> result = Arrays.asList(input).stream()
                .map(s -> new hudson.plugins.jira.extension.ExtendedVersion(null, null, s, null, false, false, null, null))
                .sorted(VersionComparator.INSTANCE)
                .map(hudson.plugins.jira.extension.ExtendedVersion::getName)
                .collect(Collectors.toList());
        assertThat(expected, ArrayMatching.arrayContaining(result.toArray(new String[result.size()])));
    }

    @Test
    void singleComparisonsTests() {

        assertEquals(0, compare("1.1.1.1", "1.1.1.1"));
        assertEquals(1, compare("A-1.1.1.1", "1.1.1.1"));
        assertEquals(-1, compare("1.1.1.1", "A-1.1.1.1"));
        assertEquals(1, compare("1.1.1.1", "1.1.1.1.1"));
        assertEquals(-1, compare("1.1.1.1", "1.1.1"));
        assertEquals(1, compare("1.1.1.2", "1.1.1.3"));
        assertEquals(-1, compare("2.2.2.1", "1.1.1.2"));
        assertEquals(-1, compare("2.2.2", "1.1.1.2"));
        assertEquals(-1, compare("2.0", "1.0.15.3"));
        assertEquals(1, compare("2.0.5.4", "4.0"));
        assertEquals(-1, compare("1.12.1.1", "1.1.1.2"));
        assertEquals(1, compare("1.1.1-RC1", "1.1.1-RC2"));
        assertEquals(1, compare("PDFREPORT-2.3.4", "1.2.3"));
        assertEquals(1, compare("PDFREPORT-2.3.4", "4.5.6"));
        assertEquals(1, compare("PDFREPORT-2.3.4", "x"));
        assertEquals(0, compare("PDFREPORT2-", "PDFREPORT2-"));
        assertEquals(1, compare("PDFREPORT-", "PDFREPORT2-"));
        assertEquals(-1, compare("1.1.2-RC1", "1.1.1-RC2"));
        assertEquals(-1, compare("2.2.2-RC1", "1.1.1-RC1"));
        assertEquals(1, compare("FOO-1.1.1-RC1", "FOO-1.1.1-RC2"));
    }

    private int compare(String v1, String v2) {
        return VersionComparator.INSTANCE.compare(
                new hudson.plugins.jira.extension.ExtendedVersion(null, null, v1, null, false, false, null, null),
                new hudson.plugins.jira.extension.ExtendedVersion(null, null, v2, null, false, false, null, null));
    }
}
