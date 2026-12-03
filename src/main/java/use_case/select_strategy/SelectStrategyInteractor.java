package use_case.select_strategy;

import java.util.Map;
import use_case.strategy.StrategyFactory;

/**
 * Looks up the strategy the user chose and reports which stocks it needs, so the user can then
 * enter one ticker per stock. Uses no network.
 */
public class SelectStrategyInteractor implements SelectStrategyInputBoundary {

  private final Map<String, StrategyFactory> strategies;
  private final SelectStrategyOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param strategies the strategies the user can choose from, keyed by their ids
   * @param presenter receives the result
   */
  public SelectStrategyInteractor(
      Map<String, StrategyFactory> strategies, SelectStrategyOutputBoundary presenter) {
    this.strategies = Map.copyOf(strategies);
    this.presenter = presenter;
  }

  @Override
  public void execute(SelectStrategyInputData inputData) {
    final String strategyId = inputData.getStrategyId();
    final StrategyFactory factory = strategyId == null ? null : strategies.get(strategyId);
    if (factory == null) {
      presenter.prepareFailView("Choose a strategy to backtest.");
      return;
    }
    presenter.prepareSuccessView(
        new SelectStrategyOutputData(
            factory.getId(), factory.getName(), factory.getDescription(),
            factory.getStockLabels()));
  }
}
