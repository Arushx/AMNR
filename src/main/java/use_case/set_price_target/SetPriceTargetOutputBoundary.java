package use_case.set_price_target;

/** How the interactor reports the result. Implemented by the presenter. */
public interface SetPriceTargetOutputBoundary {

  /**
   * Shows that the target is set and the replay is ready to start.
   *
   * @param outputData the target and where the replay starts
   */
  void prepareSuccessView(SetPriceTargetOutputData outputData);

  /**
   * Shows why the target could not be set.
   *
   * @param errorMessage a message that can be shown to the user
   */
  void prepareFailView(String errorMessage);
}
