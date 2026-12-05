package entity;

import java.time.LocalDate;

/**
 * How much a stock's close changed from the previous trading day's close, in percent.
 *
 * <p>Instances are immutable.
 */
public class DailyReturn {

  private final LocalDate date;
  private final double percent;

  /**
   * Creates a daily return.
   *
   * @param date the trading day the change ends on
   * @param percent the change from the previous close, e.g. -2.5 for a 2.5% drop
   * @throws IllegalArgumentException if the date is null or the percent is not a finite number
   */
  public DailyReturn(LocalDate date, double percent) {
    if (date == null) {
      throw new IllegalArgumentException("date must not be null");
    }
    if (!Double.isFinite(percent)) {
      throw new IllegalArgumentException("percent must be a finite number");
    }
    this.date = date;
    this.percent = percent;
  }

  public LocalDate getDate() {
    return date;
  }

  public double getPercent() {
    return percent;
  }
}
