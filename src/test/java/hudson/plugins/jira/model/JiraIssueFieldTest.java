package hudson.plugins.jira.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class JiraIssueFieldTest {

    @Test
    void equalFieldsShareAHashCode() {
        JiraIssueField one = new JiraIssueField("labels", List.of("x"));
        JiraIssueField other = new JiraIssueField("labels", List.of("x"));

        assertEquals(one, other);
        assertEquals(one.hashCode(), other.hashCode());
    }

    @Test
    void fieldIdTakesPartInEquals() {
        JiraIssueField labels = new JiraIssueField("labels", List.of("x"));
        JiraIssueField summary = new JiraIssueField("summary", List.of("x"));

        assertNotEquals(labels, summary);
    }

    @Test
    void fieldValueTakesPartInEquals() {
        JiraIssueField withX = new JiraIssueField("labels", List.of("x"));
        JiraIssueField withY = new JiraIssueField("labels", List.of("y"));

        assertNotEquals(withX, withY);
    }

    @Test
    void fieldIsNotComparable() {
        assertFalse(Comparable.class.isAssignableFrom(JiraIssueField.class));
    }
}
