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
    void fieldIdTakesPartInEqualsAndHashCode() {
        JiraIssueField labels = new JiraIssueField("labels", List.of("x"));
        JiraIssueField summary = new JiraIssueField("summary", List.of("x"));

        assertNotEquals(labels, summary);
        assertNotEquals(labels.hashCode(), summary.hashCode());
    }

    @Test
    void fieldValueTakesPartInEqualsAndHashCode() {
        JiraIssueField withX = new JiraIssueField("labels", List.of("x"));
        JiraIssueField withY = new JiraIssueField("labels", List.of("y"));

        assertNotEquals(withX, withY);
        assertNotEquals(withX.hashCode(), withY.hashCode());
    }

    @Test
    void fieldIsNotComparable() {
        // compareTo recursed into itself and threw StackOverflowError, so it was removed rather than
        // given an order that could disagree with equals
        assertFalse(Comparable.class.isAssignableFrom(JiraIssueField.class));
    }
}
