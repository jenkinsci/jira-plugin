package hudson.plugins.jira.extension;

import com.atlassian.jira.rest.client.internal.json.JsonObjectParser;
import com.atlassian.jira.rest.client.internal.json.JsonParseUtil;
import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.codehaus.jettison.json.JSONException;
import org.codehaus.jettison.json.JSONObject;

public class ExtendedVersionJsonParser implements JsonObjectParser<ExtendedVersion> {
    @Override
    public ExtendedVersion parse(JSONObject json) throws JSONException {
        final URI self = JsonParseUtil.getSelfUri(json);
        final Long id = JsonParseUtil.getOptionalLong(json, "id");
        final String name = json.getString("name");
        final String description = JsonParseUtil.getOptionalString(json, "description");
        final boolean isArchived = json.getBoolean("archived");
        final boolean isReleased = json.getBoolean("released");
        final String startDateStr = JsonParseUtil.getOptionalString(json, "startDate");
        final String releaseDateStr = JsonParseUtil.getOptionalString(json, "releaseDate");
        final LocalDate startDate = parseDate(startDateStr);
        final LocalDate releaseDate = parseDate(releaseDateStr);
        return new ExtendedVersion(self, id, name, description, isArchived, isReleased, startDate, releaseDate);
    }

    private LocalDate parseDate(String dateStr) {
        if (dateStr == null) {
            return null;
        }
        // Jira sends either a plain date or a date-time; only the date is meaningful here
        return LocalDate.parse(
                dateStr.length() > "YYYY-MM-RR".length() ? dateStr.substring(0, "YYYY-MM-RR".length()) : dateStr,
                DateTimeFormatter.ISO_LOCAL_DATE);
    }
}
