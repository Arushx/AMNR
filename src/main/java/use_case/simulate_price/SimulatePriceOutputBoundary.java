package use_case.simulate_price;

/** How the interactor reports the replay. Implemented by the presenter. */
public interface SimulatePriceOutputBoundary {

  /**
   * Shows the day the replay is on. Sent after every action, even one that changed nothing. If
   * the price crossed the target on this day, the output data says so and the presenter shows the
   * notification.
   *
   * @param outputData the current day, its prices, whether it is a hit, and the replay's status
   */
  void prepareDayView(SimulatePriceDayOutputData outputData);

  /**
   * Shows why the action could not be applied.
   *
   * @param errorMessage a message that can be shown to the user
   */
  void prepareFailView(String errorMessage);
}
