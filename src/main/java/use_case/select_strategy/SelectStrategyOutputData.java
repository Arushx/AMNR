package use_case.select_strategy;

import java.util.List;

/** The chosen strategy and the stocks it needs. Immutable. */
public class SelectStrategyOutputData {

  private final String strategyId;
  private final String name;
  private final String description;
  private final List<String> stockLabels;

  /**
   * Creates the output data.
   *
   * @param strategyId the chosen strategy's id
   * @param name the strategy's name, e.g. "Pair trading"
   * @param description a one-sentence explanation of its rule
   * @param stockLabels what each stock it needs is for, in order; the first is traded
   */
  public SelectStrategyOutputData(
      String strategyId, String name, String description, List<String> stockLabels) {
    this.strategyId = strategyId;
    this.name = name;
    this.description = description;
    this.stockLabels = List.copyOf(stockLabels);
  }

  public String getStrategyId() {
    return strategyId;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public List<String> getStockLabels() {
    return stockLabels;
  }
}
