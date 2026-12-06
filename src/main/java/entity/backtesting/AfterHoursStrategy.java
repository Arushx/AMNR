package entity.backtesting;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * The after-hours risk hold: buy at every day's close and sell at the next day's open, so the
 * strategy only earns (or loses) what the stock moves overnight.
 *
 * <p>It doesn't follow the close-to-close pattern of {@link CloseSignalStrategy}, because it sells
 * at the open, so it implements {@link TradingStrategy} directly. Its trades follow from the
 * prices alone and are worked out when it is created. Instances are immutable.
 */
public class AfterHoursStrategy implements TradingStrategy {

  private final List<LocalDate> dates;
  private final List<Double> closes;
  private final List<Trade> trades;

  /**
   * Creates the strategy.
   *
   * @param history the traded stock's daily prices
   * @throws IllegalArgumentException if the history is null
   */
  public AfterHoursStrategy(PriceHistory history) {
    if (history == null) {
      throw new IllegalArgumentException("history must not be null");
    }
    final List<PricePoint> points = history.getPoints();
    final List<LocalDate> dateList = new ArrayList<>();
    final List<Double> closeList = new ArrayList<>();
    final List<Trade> tradeList = new ArrayList<>();
    for (int i = 0; i < points.size(); i++) {
      final PricePoint today = points.get(i);
      dateList.add(today.getDate());
      closeList.add(today.getClose());
      if (i > 0) {
        final PricePoint yesterday = points.get(i - 1);
        tradeList.add(
            new Trade(yesterday.getDate(), yesterday.getClose(), today.getDate(), today.getOpen()));
      }
    }
    this.dates = List.copyOf(dateList);
    this.closes = List.copyOf(closeList);
    this.trades = List.copyOf(tradeList);
  }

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
    return trades;
  }
}
