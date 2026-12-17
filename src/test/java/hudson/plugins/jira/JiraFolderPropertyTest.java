package hudson.plugins.jira;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.cloudbees.hudson.plugins.folder.Folder;
import com.cloudbees.hudson.plugins.folder.properties.FolderCredentialsProvider;
import com.cloudbees.plugins.credentials.CredentialsProvider;
import com.cloudbees.plugins.credentials.CredentialsStore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.WithoutJenkins;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
public class JiraFolderPropertyTest {

    @Test
    void configRoundtrip(JenkinsRule r) throws Exception {
        Folder d = r.jenkins.createProject(Folder.class, "d");
        r.configRoundtrip(d);
        assertNull(d.getProperties().get(JiraFolderProperty.class));
        List<JiraSite> list = new ArrayList<>();
        list.add(new JiraSite("https://test.com"));
        JiraFolderProperty foo = new JiraFolderProperty();
        foo.setSites(list);
        JiraSite otherSite = new JiraSite("https://otherTest.com");
        foo.setSites(otherSite);
        d.getProperties().add(foo);
        r.configRoundtrip(d);
        JiraFolderProperty prop = d.getProperties().get(JiraFolderProperty.class);
        assertNotNull(prop);
        List<JiraSite> actual = Arrays.asList(prop.getSites());
        List<JiraSite> expected = Arrays.asList(new JiraSite("https://test.com"), otherSite);
        r.assertEqualDataBoundBeans(expected, actual);
    }

    @Test
    void descriptorHasSymbolAnnotation(JenkinsRule r) {
        JiraFolderProperty.DescriptorImpl descriptor =
                r.jenkins.getDescriptorByType(JiraFolderProperty.DescriptorImpl.class);
        assertNotNull(descriptor);
        org.jenkinsci.Symbol symbol = descriptor.getClass().getAnnotation(org.jenkinsci.Symbol.class);
        assertNotNull(symbol);
        org.junit.jupiter.api.Assertions.assertArrayEquals(
                new String[] {"jiraFolderProperty", "jiraFolder"}, symbol.value());
    }

    @Test
    @WithoutJenkins
    void setSitesSingleSiteOnDefaultInstanceDoesNotThrow() {
        JiraFolderProperty property = new JiraFolderProperty();
        JiraSite site = new JiraSite("https://example.com");
        property.setSites(site);
        JiraSite[] sites = property.getSites();
        assertNotNull(sites);
        assertEquals(1, sites.length);
        assertEquals(site, sites[0]);
    }

    @Test
    @WithoutJenkins
    void setSitesWhenSitesIsNull() {
        JiraFolderProperty property = new JiraFolderProperty();
        property.setSites((List<JiraSite>) null);
        assertEquals(0, property.getSites().length);
        JiraSite site = new JiraSite("https://example.com");
        property.setSites(site);
        JiraSite[] sites = property.getSites();
        assertNotNull(sites);
        assertEquals(1, sites.length);
        assertEquals(site, sites[0]);
    }

    @Test
    @WithoutJenkins
    void setSitesWhenSitesIsUnmodifiableList() {
        JiraFolderProperty property = new JiraFolderProperty();
        JiraSite initialSite = new JiraSite("https://initial.com");
        property.setSites(Collections.singletonList(initialSite));
        JiraSite additionalSite = new JiraSite("https://additional.com");
        property.setSites(additionalSite);
        JiraSite[] sites = property.getSites();
        assertNotNull(sites);
        assertEquals(2, sites.length);
        assertEquals(initialSite, sites[0]);
        assertEquals(additionalSite, sites[1]);
    }

    @Test
    @WithoutJenkins
    void setSitesWhenSitesIsAlreadyArrayList() {
        JiraFolderProperty property = new JiraFolderProperty();
        List<JiraSite> list = new ArrayList<>();
        JiraSite first = new JiraSite("https://first.com");
        list.add(first);
        property.setSites(list);
        JiraSite second = new JiraSite("https://second.com");
        property.setSites(second);
        assertEquals(List.of(first), list);
        list.add(new JiraSite("https://caller-only.com"));
        JiraSite[] sites = property.getSites();
        assertNotNull(sites);
        assertEquals(2, sites.length);
        assertEquals(first, sites[0]);
        assertEquals(second, sites[1]);
    }

    @Test
    void folderSitesCanBeAssembledFromCode(JenkinsRule r) throws Exception {
        Folder folder = r.jenkins.createProject(Folder.class, "platform");

        // The sequence documented under "Configuring sites as code" in docs/configuration.md.
        JiraFolderProperty property = new JiraFolderProperty();
        property.setSites(
                List.of(new JiraSite("https://issues.example.org/"), new JiraSite("https://jira.example.com/")));
        folder.getProperties().replace(property);

        // What the jobs inside the folder actually resolve against.
        List<JiraSite> sites = JiraSite.getSitesFromFolders(folder);
        assertEquals(2, sites.size());
        assertEquals("https://issues.example.org/", sites.get(0).getName());
        assertEquals("https://jira.example.com/", sites.get(1).getName());
    }

    public static CredentialsStore getFolderStore(Folder f) {
        return StreamSupport.stream(CredentialsProvider.lookupStores(f).spliterator(), false)
                .filter(s -> s.getProvider() instanceof FolderCredentialsProvider && s.getContext() == f)
                .findFirst()
                .orElse(null);
    }
}
