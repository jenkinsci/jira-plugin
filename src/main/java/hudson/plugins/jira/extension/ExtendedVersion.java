package hudson.plugins.jira.extension;

import edu.umd.cs.findbugs.annotations.Nullable;
import java.net.URI;
import java.time.LocalDate;
import java.util.Objects;

public class ExtendedVersion {
    private final URI self;

    @Nullable
    private final Long id;

    private final String name;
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
            String description,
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

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ExtendedVersion that)) {
            return false;
        }
        return archived == that.archived
                && released == that.released
                && Objects.equals(self, that.self)
                && Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && Objects.equals(description, that.description)
                && Objects.equals(startDate, that.startDate)
                && Objects.equals(releaseDate, that.releaseDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(self, id, name, description, archived, released, startDate, releaseDate);
    }
}
