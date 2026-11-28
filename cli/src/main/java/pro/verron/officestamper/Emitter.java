package pro.verron.officestamper;

import org.jspecify.annotations.Nullable;

import java.util.Map;

/// Emits structured log events for the CLI.
public interface Emitter {
    // Minimal structured logging when --log-format=json
    /// Emits a log event.
    ///
    /// @param level   the log level (e.g. `INFO` or `ERROR`)
    /// @param message the log message
    /// @param fields  additional structured fields, may be `null`
    void emit(String level, String message, @Nullable Map<String, ?> fields);
}
