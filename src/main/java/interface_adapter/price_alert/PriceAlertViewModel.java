package interface_adapter.price_alert;

import interface_adapter.ViewModel;

/**
 * Holds the price alert view's current state and tells listeners when it changes (Observer).
 *
 * <p>Shared by the Set Price Target and Simulate Price presenters, since both update the same
 * screen.
 */
public class PriceAlertViewModel extends ViewModel {

  public static final String VIEW_NAME = "price alert";

  public static final String TITLE = "Price alert";
  public static final String TARGET_CAPTION = "TARGET PRICE";
  public static final String DIRECTION_CAPTION = "ALERT WHEN THE PRICE";
  public static final String RISES_LABEL = "▲ RISES TO";
  public static final String FALLS_LABEL = "▼ FALLS TO";
  public static final String SET_LABEL = "SET ALERT";
  public static final String SET_ON_PREFIX = "SET ALERT ON ";
  public static final String SETTING_TEXT = "Loading price history…";
  public static final String NO_STOCK_TEXT = "Search for a stock, then set a target.";
  public static final String REPLAY_HINT =
      "Replays the stock's daily prices, one day at a time.";
  public static final String PAUSE_LABEL = "PAUSE";
  public static final String RESUME_LABEL = "RESUME";
  public static final String NEW_TARGET_LABEL = "NEW TARGET";
  public static final String BACK_LABEL = "BACK";
  public static final String HIT_TITLE = "TARGET HIT";
  /** The tag on the chart's target line; formatted with the target price. */
  public static final String TARGET_TAG_FORMAT = "TARGET $%,.2f";
  public static final String FINISHED_TEXT = "Replay finished.";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";
  /** Replay speeds offered, as days per second. */
  public static final int[] SPEEDS = {1, 5, 20};

  private PriceAlertState state = new PriceAlertState();

  /** Creates the view model with no target set. */
  public PriceAlertViewModel() {
    super(VIEW_NAME);
  }

  public PriceAlertState getState() {
    return state;
  }

  public void setState(PriceAlertState state) {
    this.state = state;
  }
}
