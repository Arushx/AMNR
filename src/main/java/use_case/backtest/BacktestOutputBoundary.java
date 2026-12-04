package use_case.backtest;

/** How the backtest interactor reports its result. Implemented by the presenter. */
public interface BacktestOutputBoundary {

  /**
   * Shows how the strategy did.
   *
   * @param outputData the strategy, the stocks and the backtest's numbers
   */
  void prepareSuccessView(BacktestOutputData outputData);

  /**
   * Shows which entered symbols don't match any known stock.
   *
   * @param outputData the symbols and which of them are unknown
   */
  void prepareUnknownSymbolView(BacktestUnknownSymbolOutputData outputData);

  /**
   * Shows why the backtest could not be run.
   *
   * @param errorMessage a message that is safe to show to the user
   */
  void prepareFailView(String errorMessage);
}
