package entity.backtesting;

import java.time.LocalDate;
import java.util.List;

/**
 * A trading rule applied to one stock's past prices. Each strategy is created with the prices it
 * trades on and decides each day using only prices up to that day.
 *
 * <p>Holds at most one share at a time and only buys then sells (no short selling).
 */
public interface TradingStrategy {

  /**
   * Returns the trading days the strategy ran over, oldest first.
   *
   * @return one date per close in {@link #getCloses()}
   */
  List<LocalDate> getDates();

  /**
   * Returns the traded stock's closing price on each trading day, oldest first. Buy and hold is
   * measured from the first to the last.
   *
   * @return one close per date in {@link #getDates()}
   */
  List<Double> getCloses();

  /**
   * Returns the round trips the strategy made, oldest first. They never overlap.
   *
   * @return the trades; empty if the strategy never bought
   */
  List<Trade> getTrades();
}
