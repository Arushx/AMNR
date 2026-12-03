package use_case.select_strategy;

import use_case.strategy.StrategyCatalog;
import use_case.strategy.StrategyFactory;

/**
 * Looks up the strategy the user chose and reports which stocks it needs, so the user can then
 * enter one ticker per stock. Uses no network.
 */
public class SelectStrategyInteractor implements SelectStrategyInputBoundary {

  private final StrategyCatalog catalog;
  private final SelectStrategyOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param catalog the strategies the user can choose from
   * @param presenter receives the result
   */
  public SelectStrategyInteractor(
      StrategyCatalog catalog, SelectStrategyOutputBoundary presenter) {
    this.catalog = catalog;
    this.presenter = presenter;
  }

  @Override
  public void execute(SelectStrategyInputData inputData) {
    final StrategyFactory factory = catalog.find(inputData.getStrategyId());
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
