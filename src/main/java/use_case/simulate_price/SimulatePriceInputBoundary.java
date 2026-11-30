package use_case.simulate_price;

/** Starts the Simulate Price use case. Implemented by the interactor. */
public interface SimulatePriceInputBoundary {

  /**
   * Applies one action to the current replay and reports where it is.
   *
   * @param inputData the action to apply
   */
  void execute(SimulatePriceInputData inputData);
}
