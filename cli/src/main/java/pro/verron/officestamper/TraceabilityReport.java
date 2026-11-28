package pro.verron.officestamper;

import org.jspecify.annotations.Nullable;
import pro.verron.officestamper.api.TraceabilityReporter;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/// A concrete implementation of TraceabilityReporter that collects all
/// resolution events.
public final class TraceabilityReport
        implements TraceabilityReporter {

    private List<Resolution> resolutions;
    private OffsetDateTime timestamp;
    private String data;
    private String template;

    /// Default constructor.
    public TraceabilityReport() {
        // Empty on purpose: no state to initialize.
    }

    /// Creates a report with the given metadata and an empty resolution list.
    ///
    /// @param timestamp the timestamp of the stamping run
    /// @param template  the template path used for the run
    /// @param data      the data source used for the run
    public TraceabilityReport(
            OffsetDateTime timestamp,
            String template,
            String data
    ) {
        this(timestamp, template, data, new ArrayList<>());
    }

    /// Creates a report with the given metadata and resolutions.
    ///
    /// @param timestamp   the timestamp of the stamping run
    /// @param template    the template path used for the run
    /// @param data        the data source used for the run
    /// @param resolutions the placeholder resolutions collected during the run
    public TraceabilityReport(
            OffsetDateTime timestamp,
            String template,
            String data,
            List<Resolution> resolutions
    ) {
        this.data = data;
        this.timestamp = timestamp;
        this.template = template;
        this.resolutions = resolutions;
    }

    @Override
    public void onResolution(
            String expression,
            @Nullable Object value,
            List<Object> contextStack
    ) {
        resolutions.add(new Resolution(expression, value, contextStack));
    }

    /// Sets the timestamp of the stamping run.
    ///
    /// @param timestamp the new timestamp
    public void getTimestamp(OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }

    /// Sets the data source used for the run.
    ///
    /// @param data the new data source
    public void getData(String data) {
        this.data = data;
    }

    /// Sets the template path used for the run.
    ///
    /// @param template the new template path
    public void getTemplate(String template) {
        this.template = template;
    }

    /// The resolutions collected so far.
    ///
    /// @return an unmodifiable copy of the resolutions collected so far
    public List<Resolution> getResolutions() {
        return List.copyOf(resolutions);
    }

    /// Replaces the resolutions collected so far.
    ///
    /// @param resolutions the new resolutions
    public void setResolutions(List<Resolution> resolutions) {
        this.resolutions = List.copyOf(resolutions);
    }

    /// The timestamp of the stamping run.
    ///
    /// @return the timestamp of the stamping run
    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    /// The data source used for the run.
    ///
    /// @return the data source used for the run
    public String getData() {
        return data;
    }

    /// The template path used for the run.
    ///
    /// @return the template path used for the run
    public String getTemplate() {
        return template;
    }

    /// Represents a single placeholder resolution event.
    ///
    /// @param expression   the placeholder expression that was resolved
    /// @param value        the resolved value of the expression
    /// @param contextStack the nesting context stack at the time of resolution
    public record Resolution(
            String expression, @Nullable Object value, List<Object> contextStack
    ) {}
}
