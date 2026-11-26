package entity;

/**
 * A price a user wants a stock to reach, and which way the price has to move to get there.
 *
 * <p>The direction comes from comparing the target with the starting price: at or above it is
 * {@link AlertCondition#ABOVE}, below it is {@link AlertCondition#BELOW}. Instances are immutable.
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
   * @param startPrice the price when the target is set
   */
  public PriceTarget(String symbol, double targetPrice, double startPrice) {
    this.symbol = symbol.toUpperCase();
    this.targetPrice = targetPrice;
    this.condition = targetPrice >= startPrice ? AlertCondition.ABOVE : AlertCondition.BELOW;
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
   * Returns whether the price reached the target at any point during the day.
   *
   * <p>Uses the day's high or low rather than the close, so a target touched during the day counts
   * even if the price closed back on the other side.
   *
   * @param day one trading day of prices
   * @return true if the high reached a rising target, or the low reached a falling one
   */
  public boolean isHitBy(PricePoint day) {
    if (condition == AlertCondition.ABOVE) {
      return day.getHigh() >= targetPrice;
    }
    return day.getLow() <= targetPrice;
  }
}
