package interface_adapter.strategies;

import java.util.List;
import use_case.backtest.BacktestInputBoundary;
import use_case.backtest.BacktestInputData;

/**
 * Turns the chosen strategy and the tickers the user typed into a call to the backtest use case.
 *
 * <p>Takes plain strings so it has no dependency on Swing; validation happens in the use case.
 */
public class BacktestController {

  private final BacktestInputBoundary backtestUseCase;

  /**
   * Creates the controller.
   *
   * @param backtestUseCase the use case to run
   */
  public BacktestController(BacktestInputBoundary backtestUseCase) {
    this.backtestUseCase = backtestUseCase;
  }

  /**
   * Runs the backtest use case.
   *
   * @param strategyId the chosen strategy's id
   * @param tickers what was typed in each ticker field, in field order
   */
  public void execute(String strategyId, List<String> tickers) {
    backtestUseCase.execute(new BacktestInputData(strategyId, tickers));
  }
}
