package use_case.simulate_price;

import entity.AlertCondition;
import entity.HitType;
import java.time.LocalDate;
import use_case.SimulationStatus;

/**
 * The day the replay is on, its prices, and whether the replay is running, paused or finished.
 *
 * <p>If the price crossed the target on this day, {@link #isHit()} is true and {@link
 * #getHitType()} says how; the presenter uses that to show the notification.
 */
public class SimulatePriceDayOutputData {

  private final String symbol;
  private final LocalDate date;
  private final int dayNumber;
  private final int totalDays;
  private final double open;
  private final double high;
  private final double low;
  private final double close;
  private final double targetPrice;
  private final AlertCondition condition;
  private final HitType hitType;
  private final SimulationStatus status;
  private final int hitCount;

  /**
   * Creates the output data.
   *
   * @param symbol the stock's ticker symbol
   * @param date the day the replay is on
   * @param dayNumber which day it is, counting the starting day as 1
   * @param totalDays how many days the replay covers
   * @param open the day's opening price
   * @param high the day's highest price
   * @param low the day's lowest price
   * @param close the day's closing price
   * @param targetPrice the price being watched for
   * @param condition which way the price has to reach the target
   * @param hitType how the target was crossed on this day, or null if it wasn't
   * @param status whether the replay is running, paused or finished
   * @param hitCount how many times the target has been crossed so far
   */
  public SimulatePriceDayOutputData(
      String symbol,
      LocalDate date,
      int dayNumber,
      int totalDays,
      double open,
      double high,
      double low,
      double close,
      double targetPrice,
      AlertCondition condition,
      HitType hitType,
      SimulationStatus status,
      int hitCount) {
    this.symbol = symbol;
    this.date = date;
    this.dayNumber = dayNumber;
    this.totalDays = totalDays;
    this.open = open;
    this.high = high;
    this.low = low;
    this.close = close;
    this.targetPrice = targetPrice;
    this.condition = condition;
    this.hitType = hitType;
    this.status = status;
    this.hitCount = hitCount;
  }

  public String getSymbol() {
    return symbol;
  }

  public LocalDate getDate() {
    return date;
  }

  public int getDayNumber() {
    return dayNumber;
  }

  public int getTotalDays() {
    return totalDays;
  }

  public double getOpen() {
    return open;
  }

  public double getHigh() {
    return high;
  }

  public double getLow() {
    return low;
  }

  public double getClose() {
    return close;
  }

  public double getTargetPrice() {
    return targetPrice;
  }

  public AlertCondition getCondition() {
    return condition;
  }

  /**
   * Returns whether the price crossed the target on this day.
   *
   * @return true if this day is a hit
   */
  public boolean isHit() {
    return hitType != null;
  }

  /**
   * Returns how the price crossed the target on this day.
   *
   * @return {@link HitType#GAP} or {@link HitType#INTRADAY}, or null if this day is not a hit
   */
  public HitType getHitType() {
    return hitType;
  }

  public SimulationStatus getStatus() {
    return status;
  }

  public int getHitCount() {
    return hitCount;
  }
}
