package entity;

/**
 * A price a user wants a stock to reach, and which way they want it to get there.
 *
 * <p>The user chooses the direction: {@link AlertCondition#FROM_BELOW} waits for the price to rise
 * to the target, {@link AlertCondition#FROM_ABOVE} waits for it to fall to the target. Crossings in
 * the other direction are ignored. Instances are immutable.
 */
public class PriceTarget {

  private final String symbol;
  private final double targetPrice;
  private final AlertCondition condition;

  /**
   * Creates a target.
   *
   * @param symbol the stock's ticker symbol, e.g. "AAPL"
   * @param targetPrice the price to watch for
   * @param condition which way the price has to reach the target
   * @throws IllegalArgumentException if the target is not positive or the condition is null
   */
  public PriceTarget(String symbol, double targetPrice, AlertCondition condition) {
    if (targetPrice <= 0) {
      throw new IllegalArgumentException("target must be positive");
    }
    if (condition == null) {
      throw new IllegalArgumentException("condition must not be null");
    }
    this.symbol = symbol.toUpperCase();
    this.targetPrice = targetPrice;
    this.condition = condition;
  }

  public String getSymbol() {
    return symbol;
  }

  public double getTargetPrice() {
    return targetPrice;
  }

  public AlertCondition getCondition() {
    return condition;
  }

  /**
   * Returns whether the price reached the target at any point during the day, in the chosen
   * direction.
   *
   * <p>Uses the day's high or low rather than the close, so a target touched during the day counts
   * even if the price closed back on the other side.
   *
   * @param day one trading day of prices
   * @return true if the high reached the target from below, or the low reached it from above
   */
  public boolean isHitBy(PricePoint day) {
    if (condition == AlertCondition.FROM_BELOW) {
      return day.getHigh() >= targetPrice;
    }
    return day.getLow() <= targetPrice;
  }

  /**
   * Returns whether the price crossed the target on {@code day}, in the chosen direction.
   *
   * <p>It only counts as a crossing if the previous day closed on the starting side of the target:
   * below it for {@link AlertCondition#FROM_BELOW}, above it for {@link
   * AlertCondition#FROM_ABOVE}. A price that is already past the target and stays there is not hit
   * again; it must close back on the starting side first. The crossing is a {@link HitType#GAP}
   * if the day already opened past the target, and {@link HitType#INTRADAY} otherwise.
   *
   * @param previous the trading day before {@code day}
   * @param day the trading day to check
   * @return the hit, or null if the target was not crossed on {@code day}
   */
  public TargetHit checkHit(PricePoint previous, PricePoint day) {
    final double previousClose = previous.getClose();
    if (isPast(previousClose) || !isHitBy(day)) {
      return null;
    }
    final HitType type = isPast(day.getOpen()) ? HitType.GAP : HitType.INTRADAY;
    return new TargetHit(day.getDate(), type, targetPrice, previousClose, day.getOpen());
  }

  /** Returns whether a price is at the target or beyond it, in the chosen direction. */
  private boolean isPast(double price) {
    if (condition == AlertCondition.FROM_BELOW) {
      return price >= targetPrice;
    }
    return price <= targetPrice;
  }
}
