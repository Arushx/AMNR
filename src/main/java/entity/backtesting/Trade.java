package entity.backtesting;

import java.time.LocalDate;

/**
 * One round trip in a backtest: one share bought, then sold. Instances are immutable.
 *
 * <p>Only long trades exist for now, so a trade makes money when it sells above its buy price.
 */
public class Trade {

  private final LocalDate entryDate;
  private final double entryPrice;
  private final LocalDate exitDate;
  private final double exitPrice;

  /**
   * Creates a trade.
   *
   * @param entryDate the day the share was bought
   * @param entryPrice the price paid
   * @param exitDate the day the share was sold; may be the entry day
   * @param exitPrice the price received
   * @throws IllegalArgumentException if a date is null, a price is not positive, or the exit is
   *     before the entry
   */
  public Trade(LocalDate entryDate, double entryPrice, LocalDate exitDate, double exitPrice) {
    if (entryDate == null || exitDate == null) {
      throw new IllegalArgumentException("dates must not be null");
    }
    if (entryPrice <= 0 || exitPrice <= 0) {
      throw new IllegalArgumentException("prices must be positive");
    }
    if (exitDate.isBefore(entryDate)) {
      throw new IllegalArgumentException("exit must not be before entry");
    }
    this.entryDate = entryDate;
    this.entryPrice = entryPrice;
    this.exitDate = exitDate;
    this.exitPrice = exitPrice;
  }

  public LocalDate getEntryDate() {
    return entryDate;
  }

  public double getEntryPrice() {
    return entryPrice;
  }

  public LocalDate getExitDate() {
    return exitDate;
  }

  public double getExitPrice() {
    return exitPrice;
  }

  /**
   * Returns the trade's return, e.g. 0.05 for a 5% gain.
   *
   * @return the exit price divided by the entry price, minus 1
   */
  public double getReturn() {
    return exitPrice / entryPrice - 1;
  }

  /**
   * Returns whether the trade made money.
   *
   * @return true if the share sold for more than it cost
   */
  public boolean isWin() {
    return exitPrice > entryPrice;
  }
}
