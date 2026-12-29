package hudson.plugins.jira.extension;

import edu.umd.cs.findbugs.annotations.Nullable;
import java.time.LocalDate;
import java.util.Objects;
import org.apache.commons.lang3.builder.ToStringBuilder;

public class ExtendedVersionInput {
    private final String projectKey;
    private final String name;

    @Nullable
    private final String description;

    @Nullable
    private final LocalDate startDate;

    @Nullable
    private final LocalDate releaseDate;

    private final boolean isArchived;
    private final boolean isReleased;

    public ExtendedVersionInput(
            String projectKey,
            String name,
            @Nullable String description,
            @Nullable LocalDate startDate,
            @Nullable LocalDate releaseDate,
            boolean isArchived,
            boolean isReleased) {
        this.projectKey = projectKey;
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.releaseDate = releaseDate;
        this.isArchived = isArchived;
        this.isReleased = isReleased;
    }

    public String getProjectKey() {
        return projectKey;
    }

    public String getName() {
        return name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    @Nullable
    public LocalDate getStartDate() {
        return startDate;
    }

    @Nullable
    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public boolean isArchived() {
        return isArchived;
    }

    public boolean isReleased() {
        return isReleased;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this)
                .append("projectKey", projectKey)
                .append("name", name)
                .append("description", description)
                .append("startDate", startDate)
                .append("releaseDate", releaseDate)
                .append("isArchived", isArchived)
                .append("isReleased", isReleased)
                .toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ExtendedVersionInput that)) {
            return false;
        }
        return isArchived == that.isArchived
                && isReleased == that.isReleased
                && Objects.equals(projectKey, that.projectKey)
                && Objects.equals(name, that.name)
                && Objects.equals(description, that.description)
                && Objects.equals(startDate, that.startDate)
                && Objects.equals(releaseDate, that.releaseDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(projectKey, name, description, startDate, releaseDate, isArchived, isReleased);
    }
}
