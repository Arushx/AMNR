package interface_adapter.strategies;

import use_case.select_strategy.SelectStrategyInputBoundary;
import use_case.select_strategy.SelectStrategyInputData;

/**
 * Turns the strategy the user clicked into a call to the select strategy use case.
 *
 * <p>Takes a plain string so it has no dependency on Swing; validation happens in the use case.
 */
public class SelectStrategyController {

  private final SelectStrategyInputBoundary selectStrategyUseCase;

  /**
   * Creates the controller.
   *
   * @param selectStrategyUseCase the use case to run
   */
  public SelectStrategyController(SelectStrategyInputBoundary selectStrategyUseCase) {
    this.selectStrategyUseCase = selectStrategyUseCase;
  }

  /**
   * Runs the select strategy use case.
   *
   * @param strategyId the chosen strategy's id, one of {@link StrategiesViewModel#STRATEGY_IDS}
   */
  public void execute(String strategyId) {
    selectStrategyUseCase.execute(new SelectStrategyInputData(strategyId));
  }
}
