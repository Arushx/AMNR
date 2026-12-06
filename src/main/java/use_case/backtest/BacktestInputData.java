package use_case.backtest;

import java.util.List;

/** The chosen strategy and the ticker symbols entered for it, exactly as entered. Immutable. */
public class BacktestInputData {

  private final String strategyId;
  private final List<String> tickers;

  /**
   * Creates the input data.
   *
   * @param strategyId the chosen strategy's id, e.g. "pair_trading"
   * @param tickers one ticker per stock the strategy needs, in the order of its stock labels, e.g.
   *     "KO" then "PEP"; entries may be blank but not null
   */
  public BacktestInputData(String strategyId, List<String> tickers) {
    this.strategyId = strategyId;
    this.tickers = List.copyOf(tickers);
  }

  public String getStrategyId() {
    return strategyId;
  }

  public List<String> getTickers() {
    return tickers;
  }
}
