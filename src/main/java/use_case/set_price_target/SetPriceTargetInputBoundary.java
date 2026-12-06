package use_case.set_price_target;

/** Starts the Set Price Target use case. Implemented by the interactor. */
public interface SetPriceTargetInputBoundary {

  /**
   * Sets a price target on a searched stock and starts a new replay of its history.
   *
   * @param inputData the stock, target price and direction the user chose
   */
  void execute(SetPriceTargetInputData inputData);
}
