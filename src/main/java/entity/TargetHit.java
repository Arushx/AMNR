package entity;

import java.time.LocalDate;

/**
 * The day a stock's price crossed a {@link PriceTarget}, and how it got there.
 *
 * <p>Instances are immutable.
 */
public class TargetHit {

  private final LocalDate date;
  private final HitType type;
  private final double targetPrice;
  private final double previousClose;
  private final double open;

  /**
   * Creates a hit.
   *
   * @param date the day the target was crossed
   * @param type whether it was crossed during the day or overnight
   * @param targetPrice the target that was crossed
   * @param previousClose the close of the day before, still short of the target
   * @param open the open of the day the target was crossed
   */
  public TargetHit(
      LocalDate date, HitType type, double targetPrice, double previousClose, double open) {
    this.date = date;
    this.type = type;
    this.targetPrice = targetPrice;
    this.previousClose = previousClose;
    this.open = open;
  }

  public LocalDate getDate() {
    return date;
  }

  public HitType getType() {
    return type;
  }

  public double getTargetPrice() {
    return targetPrice;
  }

  public double getPreviousClose() {
    return previousClose;
  }

  public double getOpen() {
    return open;
  }
}
