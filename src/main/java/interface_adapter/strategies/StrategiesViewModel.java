package interface_adapter.strategies;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import use_case.strategy.AfterHoursStrategyFactory;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;

/**
 * Stores the information the strategies view needs to display.
 *
 * <p>Everything that changes lives in one {@link StrategiesState}: the two presenters write the
 * chosen strategy and the backtest outcome, and the view writes the tickers as they are typed.
 * The fixed labels are the constants below. When a presenter has stored a new state it calls
 * {@link #firePropertyChanged()}, and the view, registered with {@link
 * #addPropertyChangeListener}, redraws from the state it is given. The view does no formatting
 * of its own.
 */
public class StrategiesViewModel {

  public static final String VIEW_NAME = "strategies";

  /** The strategy ids the view offers, in button order. */
  public static final List<String> STRATEGY_IDS =
      List.of(
          PairTradingStrategyFactory.ID,
          AfterHoursStrategyFactory.ID,
          MomentumStrategyFactory.ID,
          RandomStrategyFactory.ID);
  /** The button label for each id in {@link #STRATEGY_IDS}, in the same order. */
  public static final List<String> STRATEGY_BUTTON_LABELS =
      List.of("PAIR TRADING", "AFTER-HOURS", "TREND", "RANDOM");

  public static final String TICKER_TOOLTIP =
      "A ticker, company name or description, e.g. KO, coca cola or big oil companies";
  public static final String RUN_BUTTON_LABEL = "▶ RUN BACKTEST";
  public static final String RUNNING_TEXT = "Running backtest…";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";

  public static final String TOTAL_RETURN_LABEL = "Total return";
  public static final String VERSUS_BUY_AND_HOLD_LABEL = "vs buy & hold";
  public static final String TRADES_LABEL = "Trades";
  public static final String TRADES_DETAIL = "Round trips, one share at a time";
  public static final String WIN_RATE_LABEL = "Win rate";
  /** Shown above the result tiles before a backtest has run. */
  public static final String NO_RESULT_TEXT = "Enter the stocks and run a backtest";
  /** Shown in a result field while there is no result. */
  public static final String NO_VALUE = "—";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  // Volatile because the backtest presenter stores a new state from a background thread.
  private volatile StrategiesState state = new StrategiesState();

  /**
   * Returns the current state: the chosen strategy, the typed tickers and the last outcome.
   *
   * @return the state
   */
  public StrategiesState getState() {
    return state;
  }

  public void setState(StrategiesState state) {
    this.state = state;
  }

  /**
   * Tells listeners the state has changed, passing the new state as the event's new value. Fires
   * with no old value so every call notifies, even if nothing differs from last time.
   */
  public void firePropertyChanged() {
    support.firePropertyChange(VIEW_NAME, null, state);
  }

  /**
   * Registers a listener to be told whenever {@link #firePropertyChanged()} is called.
   *
   * @param listener the listener, usually the view
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
