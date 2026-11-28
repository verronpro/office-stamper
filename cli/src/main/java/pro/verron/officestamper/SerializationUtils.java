package pro.verron.officestamper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import pro.verron.officestamper.api.OfficeStamperException;

/// Utility class for JSON serialization in the CLI.
public class SerializationUtils {

    private SerializationUtils() {
        throw new OfficeStamperException("Utility class");
    }

    /// Creates a Jackson [ObjectMapper] configured for stable, human-readable
    /// JSON output, with dates serialized as ISO-8601 strings.
    ///
    /// @return a preconfigured mapper
    public static ObjectMapper newMapper() {
        var mapper = new ObjectMapper();
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}
