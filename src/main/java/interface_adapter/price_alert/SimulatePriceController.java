package interface_adapter.price_alert;

import use_case.simulate_price.SimulatePriceAction;
import use_case.simulate_price.SimulatePriceInputBoundary;
import use_case.simulate_price.SimulatePriceInputData;

/**
 * Starts the Simulate Price use case. The replay clock calls {@link #advance()} once a second, and
 * the Pause and Resume buttons call {@link #pause()} and {@link #resume()}.
 */
public class SimulatePriceController {

  private final SimulatePriceInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the use case to start
   */
  public SimulatePriceController(SimulatePriceInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Moves the replay to the next day, if it is running. */
  public void advance() {
    interactor.execute(new SimulatePriceInputData(SimulatePriceAction.ADVANCE));
  }

  /** Pauses the replay. */
  public void pause() {
    interactor.execute(new SimulatePriceInputData(SimulatePriceAction.PAUSE));
  }

  /** Resumes the replay after a pause or a hit. */
  public void resume() {
    interactor.execute(new SimulatePriceInputData(SimulatePriceAction.RESUME));
  }
}
