package use_case.select_strategy;

/** The select strategy use case, as seen by its controller. Implemented by the interactor. */
public interface SelectStrategyInputBoundary {

  /**
   * Looks up the chosen strategy so the user can be asked for the stocks it needs.
   *
   * @param inputData the chosen strategy
   */
  void execute(SelectStrategyInputData inputData);
}
