package pro.verron.officestamper;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import pro.verron.officestamper.excel.ExcelMergeStrategy;

/// Excel strategy options for the CLI, controlling how Excel data files are
/// turned into a stamping context.
@Command(name = "excel strategy")
public class ExcelStrategy {
    @Option(
            names = {"--excel-merge-strategy"},
            required = true,
            defaultValue = "MAP",
            description = "Excel merge strategy: MAP (default, each sheet is a key) or JOIN (inner join sheets)"
    )
    private ExcelMergeStrategy mergeStrategy;

    @Option(
            names = {"--excel-join-key"},
            required = false,
            defaultValue = "ID",
            description = "Key to use for joining Excel sheets (used with JOIN strategy)"
    )
    private String joinKey;

    /// Default constructor.
    public ExcelStrategy() {
        // Empty on purpose: no state to initialize.
    }

    /// Creates an Excel strategy with the given merge strategy and join key.
    ///
    /// @param mergeStrategy the merge strategy to apply to Excel sheets
    /// @param joinKey       the key used to join sheets with the JOIN strategy
    public ExcelStrategy(ExcelMergeStrategy mergeStrategy, String joinKey) {
        this.mergeStrategy = mergeStrategy;
        this.joinKey = joinKey;
    }

    /// The merge strategy applied to Excel sheets.
    ///
    /// @return the merge strategy applied to Excel sheets
    public ExcelMergeStrategy getMergeStrategy() {
        return mergeStrategy;
    }

    /// The key used to join Excel sheets with the JOIN strategy.
    ///
    /// @return the key used to join Excel sheets with the JOIN strategy
    public String getJoinKey() {
        return joinKey;
    }
}
