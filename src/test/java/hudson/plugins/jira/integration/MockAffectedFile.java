package hudson.plugins.jira.integration;

import hudson.plugins.jira.*;
import hudson.scm.ChangeLogSet.AffectedFile;

/*
 * required to mocking subclass of AffectedFile
 */
public interface MockAffectedFile extends AffectedFile {}
