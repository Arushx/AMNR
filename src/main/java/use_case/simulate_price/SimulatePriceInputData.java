package use_case.simulate_price;

/** The action to apply to the current replay. */
public class SimulatePriceInputData {

  private final SimulatePriceAction action;

  /**
   * Creates the input data.
   *
   * @param action what to do: advance a day, pause or resume
   */
  public SimulatePriceInputData(SimulatePriceAction action) {
    this.action = action;
  }

  public SimulatePriceAction getAction() {
    return action;
  }
}
