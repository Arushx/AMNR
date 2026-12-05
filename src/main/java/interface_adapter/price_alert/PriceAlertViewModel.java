package interface_adapter.price_alert;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds the price alert view's current state and tells listeners when it changes (Observer).
 *
 * <p>Shared by the Set Price Target and Simulate Price presenters, since both update the same
 * screen.
 */
public class PriceAlertViewModel {

  public static final String VIEW_NAME = "price alert";

  private final List<PriceAlertViewModelListener> listeners = new ArrayList<>();
  private PriceAlertState state = new PriceAlertState();

  public PriceAlertState getState() {
    return state;
  }

  public void setState(PriceAlertState state) {
    this.state = state;
  }

  /**
   * Registers a listener to be told about state changes.
   *
   * @param listener the view or clock to notify
   */
  public void addListener(PriceAlertViewModelListener listener) {
    listeners.add(listener);
  }

  /** Tells every listener that the state changed. */
  public void notifyStateChanged() {
    for (PriceAlertViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
