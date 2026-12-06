package use_case.select_strategy;

/** How the select strategy interactor reports its result. Implemented by the presenter. */
public interface SelectStrategyOutputBoundary {

  /**
   * Shows the chosen strategy and asks for the stocks it needs.
   *
   * @param outputData the strategy's name, description and stock labels
   */
  void prepareSuccessView(SelectStrategyOutputData outputData);

  /**
   * Shows why the strategy could not be chosen.
   *
   * @param errorMessage a message that is safe to show to the user
   */
  void prepareFailView(String errorMessage);
}
