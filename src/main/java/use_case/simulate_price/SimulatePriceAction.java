package use_case.simulate_price;

/** What the user or the replay clock asks the replay to do. */
public enum SimulatePriceAction {
  /** Move to the next day, if the replay is running. Sent by the clock once a second. */
  ADVANCE,
  /** Stop moving until resumed. */
  PAUSE,
  /** Carry on after a pause or a hit. */
  RESUME
}
