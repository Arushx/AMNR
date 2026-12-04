package use_case.risk_report;

import java.time.LocalDate;
import java.util.List;

/**
 * The risk report as plain data (no entities), so the presenter doesn't depend on the entity
 * layer. Percentages are in percent, e.g. 12.4 for 12.4%.
 */
public class RiskReportOutputData {

  private final String symbol;
  private final String companyName;
  private final LocalDate start;
  private final LocalDate end;
  private final int tradingDays;
  private final double annualizedVolatilityPercent;
  private final String volatilityLevel;
  private final double maxDrawdownPercent;
  private final LocalDate maxDrawdownPeakDate;
  private final LocalDate maxDrawdownTroughDate;
  private final double currentDrawdownPercent;
  private final LocalDate highDate;
  private final int daysUnderwater;
  private final int longestUpStreak;
  private final int longestDownStreak;
  private final double bestDayPercent;
  private final LocalDate bestDayDate;
  private final double worstDayPercent;
  private final LocalDate worstDayDate;
  private final double valueAtRisk95Percent;
  private final List<LocalDate> dates;
  private final List<Double> closes;
  private final List<Double> drawdowns;

  private RiskReportOutputData(Builder b) {
    this.symbol = b.symbol;
    this.companyName = b.companyName;
    this.start = b.start;
    this.end = b.end;
    this.tradingDays = b.tradingDays;
    this.annualizedVolatilityPercent = b.annualizedVolatilityPercent;
    this.volatilityLevel = b.volatilityLevel;
    this.maxDrawdownPercent = b.maxDrawdownPercent;
    this.maxDrawdownPeakDate = b.maxDrawdownPeakDate;
    this.maxDrawdownTroughDate = b.maxDrawdownTroughDate;
    this.currentDrawdownPercent = b.currentDrawdownPercent;
    this.highDate = b.highDate;
    this.daysUnderwater = b.daysUnderwater;
    this.longestUpStreak = b.longestUpStreak;
    this.longestDownStreak = b.longestDownStreak;
    this.bestDayPercent = b.bestDayPercent;
    this.bestDayDate = b.bestDayDate;
    this.worstDayPercent = b.worstDayPercent;
    this.worstDayDate = b.worstDayDate;
    this.valueAtRisk95Percent = b.valueAtRisk95Percent;
    this.dates = List.copyOf(b.dates);
    this.closes = List.copyOf(b.closes);
    this.drawdowns = List.copyOf(b.drawdowns);
  }

  /**
   * Starts building the output; the interactor sets every field.
   *
   * @return an empty builder
   */
  public static Builder builder() {
    return new Builder();
  }

  public String getSymbol() {
    return symbol;
  }

  public String getCompanyName() {
    return companyName;
  }

  public LocalDate getStart() {
    return start;
  }

  public LocalDate getEnd() {
    return end;
  }

  public int getTradingDays() {
    return tradingDays;
  }

  public double getAnnualizedVolatilityPercent() {
    return annualizedVolatilityPercent;
  }

  /**
   * Returns the volatility label.
   *
   * @return "LOW", "MODERATE" or "HIGH"
   */
  public String getVolatilityLevel() {
    return volatilityLevel;
  }

  /**
   * Returns the largest fall from a previous peak.
   *
   * @return a positive number, e.g. 12.4 for a 12.4% fall; 0 if there was none
   */
  public double getMaxDrawdownPercent() {
    return maxDrawdownPercent;
  }

  /**
   * Returns the date of the peak the max drawdown fell from.
   *
   * @return the date, or null when there was no drawdown
   */
  public LocalDate getMaxDrawdownPeakDate() {
    return maxDrawdownPeakDate;
  }

  /**
   * Returns the date of the lowest close of the max drawdown.
   *
   * @return the date, or null when there was no drawdown
   */
  public LocalDate getMaxDrawdownTroughDate() {
    return maxDrawdownTroughDate;
  }

  /**
   * Returns how far the last close is below the period's highest close.
   *
   * @return a positive number; 0 if the last day is the high
   */
  public double getCurrentDrawdownPercent() {
    return currentDrawdownPercent;
  }

  public LocalDate getHighDate() {
    return highDate;
  }

  public int getDaysUnderwater() {
    return daysUnderwater;
  }

  public int getLongestUpStreak() {
    return longestUpStreak;
  }

  public int getLongestDownStreak() {
    return longestDownStreak;
  }

  public double getBestDayPercent() {
    return bestDayPercent;
  }

  public LocalDate getBestDayDate() {
    return bestDayDate;
  }

  public double getWorstDayPercent() {
    return worstDayPercent;
  }

  public LocalDate getWorstDayDate() {
    return worstDayDate;
  }

  /**
   * Returns the historical 95% Value at Risk: on 95% of days the return was at least this.
   *
   * @return a daily return in percent, usually negative
   */
  public double getValueAtRisk95Percent() {
    return valueAtRisk95Percent;
  }

  /**
   * Returns every trading day of the period, oldest first, for the charts.
   *
   * @return one date per day; empty if not set
   */
  public List<LocalDate> getDates() {
    return dates;
  }

  /**
   * Returns each day's close, matching {@link #getDates()}.
   *
   * @return one close per day
   */
  public List<Double> getCloses() {
    return closes;
  }

  /**
   * Returns how far each day closed below the highest close so far, matching {@link #getDates()}.
   *
   * @return positive percentages, 0 at a new high
   */
  public List<Double> getDrawdowns() {
    return drawdowns;
  }

  /** Sets the fields one by one, since there are too many for a readable constructor. */
  public static final class Builder {
    private String symbol;
    private String companyName;
    private LocalDate start;
    private LocalDate end;
    private int tradingDays;
    private double annualizedVolatilityPercent;
    private String volatilityLevel;
    private double maxDrawdownPercent;
    private LocalDate maxDrawdownPeakDate;
    private LocalDate maxDrawdownTroughDate;
    private double currentDrawdownPercent;
    private LocalDate highDate;
    private int daysUnderwater;
    private int longestUpStreak;
    private int longestDownStreak;
    private double bestDayPercent;
    private LocalDate bestDayDate;
    private double worstDayPercent;
    private LocalDate worstDayDate;
    private double valueAtRisk95Percent;
    private List<LocalDate> dates = List.of();
    private List<Double> closes = List.of();
    private List<Double> drawdowns = List.of();

    private Builder() {}

    /**
     * Sets the stock.
     *
     * @param symbol the ticker
     * @param companyName the company's name
     * @return this builder
     */
    public Builder stock(String symbol, String companyName) {
      this.symbol = symbol;
      this.companyName = companyName;
      return this;
    }

    /**
     * Sets the period.
     *
     * @param start the first trading day
     * @param end the last trading day
     * @param tradingDays how many trading days
     * @return this builder
     */
    public Builder period(LocalDate start, LocalDate end, int tradingDays) {
      this.start = start;
      this.end = end;
      this.tradingDays = tradingDays;
      return this;
    }

    /**
     * Sets the volatility.
     *
     * @param annualizedPercent annualized volatility in percent
     * @param level "LOW", "MODERATE" or "HIGH"
     * @return this builder
     */
    public Builder volatility(double annualizedPercent, String level) {
      this.annualizedVolatilityPercent = annualizedPercent;
      this.volatilityLevel = level;
      return this;
    }

    /**
     * Sets the max drawdown.
     *
     * @param percent the fall, as a positive number
     * @param peakDate the peak's date, or null if there was no drawdown
     * @param troughDate the low's date, or null if there was no drawdown
     * @return this builder
     */
    public Builder maxDrawdown(double percent, LocalDate peakDate, LocalDate troughDate) {
      this.maxDrawdownPercent = percent;
      this.maxDrawdownPeakDate = peakDate;
      this.maxDrawdownTroughDate = troughDate;
      return this;
    }

    /**
     * Sets the current drawdown.
     *
     * @param percent how far the last close is below the high, as a positive number
     * @param highDate the date of the high
     * @return this builder
     */
    public Builder currentDrawdown(double percent, LocalDate highDate) {
      this.currentDrawdownPercent = percent;
      this.highDate = highDate;
      return this;
    }

    /**
     * Sets the day counts.
     *
     * @param underwater days below an earlier peak
     * @param upStreak longest run of up days
     * @param downStreak longest run of down days
     * @return this builder
     */
    public Builder days(int underwater, int upStreak, int downStreak) {
      this.daysUnderwater = underwater;
      this.longestUpStreak = upStreak;
      this.longestDownStreak = downStreak;
      return this;
    }

    /**
     * Sets the best and worst days.
     *
     * @param bestPercent the best daily return
     * @param bestDate its date
     * @param worstPercent the worst daily return
     * @param worstDate its date
     * @return this builder
     */
    public Builder extremeDays(
        double bestPercent, LocalDate bestDate, double worstPercent, LocalDate worstDate) {
      this.bestDayPercent = bestPercent;
      this.bestDayDate = bestDate;
      this.worstDayPercent = worstPercent;
      this.worstDayDate = worstDate;
      return this;
    }

    /**
     * Sets the daily series for the charts.
     *
     * @param dates every trading day, oldest first
     * @param closes each day's close
     * @param drawdowns how far each day closed below the highest close so far, in percent
     * @return this builder
     */
    public Builder series(List<LocalDate> dates, List<Double> closes, List<Double> drawdowns) {
      this.dates = dates;
      this.closes = closes;
      this.drawdowns = drawdowns;
      return this;
    }

    /**
     * Sets the 95% Value at Risk.
     *
     * @param percent the 5th-percentile daily return
     * @return this builder
     */
    public Builder valueAtRisk95(double percent) {
      this.valueAtRisk95Percent = percent;
      return this;
    }

    /**
     * Finishes building.
     *
     * @return the output data
     */
    public RiskReportOutputData build() {
      return new RiskReportOutputData(this);
    }
  }
}
