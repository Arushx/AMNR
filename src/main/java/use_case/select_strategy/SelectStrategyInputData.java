package use_case.select_strategy;

/** The strategy the user chose. Immutable. */
public class SelectStrategyInputData {

  private final String strategyId;

  /**
   * Creates the input data.
   *
   * @param strategyId the chosen strategy's id, e.g. "momentum"
   */
  public SelectStrategyInputData(String strategyId) {
    this.strategyId = strategyId;
  }

  public String getStrategyId() {
    return strategyId;
  }
}
