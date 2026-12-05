package use_case.backtest;

/** The backtest use case, as seen by its controller. Implemented by the interactor. */
public interface BacktestInputBoundary {

  /**
   * Runs a strategy over the stock's recent daily prices and reports how it did.
   *
   * @param inputData the strategy and the ticker symbol(s) to run it on
   */
  void execute(BacktestInputData inputData);
}
