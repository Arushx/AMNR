package interface_adapter.price_alert;

/** Implemented by the price alert view (and the replay clock) to hear when the state changes. */
public interface PriceAlertViewModelListener {

  /** The price alert state was updated. */
  void stateChanged();
}
