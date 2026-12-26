package hudson.plugins.jira.extension;

import edu.umd.cs.findbugs.annotations.Nullable;
import java.net.URI;
import java.time.LocalDate;

public class ExtendedVersion {
    private final URI self;

    @Nullable
    private final Long id;

    private final String name;

    @Nullable
    private final String description;

    private final boolean archived;
    private final boolean released;

    @Nullable
    private final LocalDate startDate;

    @Nullable
    private final LocalDate releaseDate;

    public ExtendedVersion(
            URI self,
            @Nullable Long id,
            String name,
            @Nullable String description,
            boolean archived,
            boolean released,
            @Nullable LocalDate startDate,
            @Nullable LocalDate releaseDate) {
        this.self = self;
        this.id = id;
        this.name = name;
        this.description = description;
        this.archived = archived;
        this.released = released;
        this.startDate = startDate;
        this.releaseDate = releaseDate;
    }

    public URI getSelf() {
        return self;
    }

    @Nullable
    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    public boolean isArchived() {
        return archived;
    }

    public boolean isReleased() {
        return released;
    }

    @Nullable
    public LocalDate getStartDate() {
        return startDate;
    }

    @Nullable
    public LocalDate getReleaseDate() {
        return releaseDate;
    }
}
