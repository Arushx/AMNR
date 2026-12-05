package entity.backtesting;

import entity.PriceHistory;

/**
 * Trend following by momentum: hold a share while today's close is above the close a set number of
 * trading days earlier, and sell once it isn't.
 *
 * <p>During the first lookback days there is no earlier close to compare with, so it doesn't
 * hold. Instances are immutable.
 */
public class MomentumStrategy extends CloseSignalStrategy {

  /** How many trading days back the default strategy compares with, about two weeks. */
  public static final int DEFAULT_LOOKBACK_DAYS = 10;

  private final int lookbackDays;

  /**
   * Creates the strategy with the default lookback of {@value #DEFAULT_LOOKBACK_DAYS} days.
   *
   * @param history the traded stock's daily prices
   * @throws IllegalArgumentException if the history is null
   */
  public MomentumStrategy(PriceHistory history) {
    this(history, DEFAULT_LOOKBACK_DAYS);
  }

  /**
   * Creates the strategy.
   *
   * @param history the traded stock's daily prices
   * @param lookbackDays how many trading days back each close is compared with
   * @throws IllegalArgumentException if the history is null or the lookback is less than 1
   */
  public MomentumStrategy(PriceHistory history, int lookbackDays) {
    super(datesOf(history), closesOf(history));
    if (lookbackDays < 1) {
      throw new IllegalArgumentException("lookback must be at least 1 day");
    }
    this.lookbackDays = lookbackDays;
  }

  @Override
  protected boolean wantsPosition(int day, boolean holding) {
    if (day < lookbackDays) {
      return false;
    }
    return getCloses().get(day) > getCloses().get(day - lookbackDays);
  }
}
