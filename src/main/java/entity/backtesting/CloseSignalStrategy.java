package entity.backtesting;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A strategy that trades at each day's close (Template Method pattern). Subclasses only answer
 * "should we hold a share after today's close?"; this class turns those answers into trades.
 *
 * <p>Going from not holding to holding buys at that day's close, and going from holding to not
 * holding sells at that day's close. A share still held on the last day is sold at the last close,
 * and nothing is bought on the last day, since it could never be sold.
 *
 * <p>The trades are worked out the first time they are asked for and kept, so a strategy with
 * random decisions always reports the same trades.
 */
public abstract class CloseSignalStrategy implements TradingStrategy {

  private final List<LocalDate> dates;
  private final List<Double> closes;
  private List<Trade> trades;

  /**
   * Creates the strategy.
   *
   * @param dates the trading days, oldest first
   * @param closes the traded stock's close on each of those days
   * @throws IllegalArgumentException if either list is null or they differ in length
   */
  protected CloseSignalStrategy(List<LocalDate> dates, List<Double> closes) {
    if (dates == null || closes == null) {
      throw new IllegalArgumentException("dates and closes must not be null");
    }
    if (dates.size() != closes.size()) {
      throw new IllegalArgumentException("there must be one close per date");
    }
    this.dates = List.copyOf(dates);
    this.closes = List.copyOf(closes);
  }

  /**
   * Returns the dates of a price history, for subclasses that trade a single stock.
   *
   * @param history the traded stock's daily prices
   * @return the trading days, oldest first
   * @throws IllegalArgumentException if the history is null
   */
  protected static List<LocalDate> datesOf(PriceHistory history) {
    requireHistory(history);
    final List<LocalDate> result = new ArrayList<>();
    for (PricePoint point : history.getPoints()) {
      result.add(point.getDate());
    }
    return List.copyOf(result);
  }

  /**
   * Returns the closes of a price history, for subclasses that trade a single stock.
   *
   * @param history the traded stock's daily prices
   * @return the close on each trading day, oldest first
   * @throws IllegalArgumentException if the history is null
   */
  protected static List<Double> closesOf(PriceHistory history) {
    requireHistory(history);
    final List<Double> result = new ArrayList<>();
    for (PricePoint point : history.getPoints()) {
      result.add(point.getClose());
    }
    return List.copyOf(result);
  }

  /**
   * Decides whether to hold a share after the close of the given day. It may use prices up to and
   * including that day, never later ones.
   *
   * @param day the index of the day in {@link #getDates()}
   * @param holding whether a share is held going into the close
   * @return true to hold a share after the close
   */
  protected abstract boolean wantsPosition(int day, boolean holding);

  @Override
  public List<LocalDate> getDates() {
    return dates;
  }

  @Override
  public List<Double> getCloses() {
    return closes;
  }

  @Override
  public List<Trade> getTrades() {
    if (trades == null) {
      trades = List.copyOf(simulate());
    }
    return trades;
  }

  private List<Trade> simulate() {
    final List<Trade> result = new ArrayList<>();
    final int lastDay = dates.size() - 1;
    int entryDay = -1;
    for (int day = 0; day < lastDay; day++) {
      final boolean holding = entryDay >= 0;
      final boolean wants = wantsPosition(day, holding);
      if (!holding && wants) {
        entryDay = day;
      } else if (holding && !wants) {
        result.add(trade(entryDay, day));
        entryDay = -1;
      }
    }
    if (entryDay >= 0) {
      result.add(trade(entryDay, lastDay));
    }
    return result;
  }

  private static void requireHistory(PriceHistory history) {
    if (history == null) {
      throw new IllegalArgumentException("history must not be null");
    }
  }

  private Trade trade(int entryDay, int exitDay) {
    return new Trade(
        dates.get(entryDay), closes.get(entryDay), dates.get(exitDay), closes.get(exitDay));
  }
}
