package use_case.set_price_target;

import entity.AlertCondition;
import java.time.LocalDate;

/** The target that was set and the day the replay starts from. */
public class SetPriceTargetOutputData {

  private final String symbol;
  private final double targetPrice;
  private final AlertCondition condition;
  private final LocalDate startDate;
  private final double startClose;
  private final int totalDays;

  /**
   * Creates the output data.
   *
   * @param symbol the stock's ticker symbol
   * @param targetPrice the price being watched for
   * @param condition which way the price has to reach the target
   * @param startDate the first day of the replay
   * @param startClose the close on the first day, the price the replay starts at
   * @param totalDays how many days the replay covers, including the first
   */
  public SetPriceTargetOutputData(
      String symbol,
      double targetPrice,
      AlertCondition condition,
      LocalDate startDate,
      double startClose,
      int totalDays) {
    this.symbol = symbol;
    this.targetPrice = targetPrice;
    this.condition = condition;
    this.startDate = startDate;
    this.startClose = startClose;
    this.totalDays = totalDays;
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

  public LocalDate getStartDate() {
    return startDate;
  }

  public double getStartClose() {
    return startClose;
  }

  public int getTotalDays() {
    return totalDays;
  }
}
