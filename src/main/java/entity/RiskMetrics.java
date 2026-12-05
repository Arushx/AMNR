package entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * How bumpy and risky a stock has been over a price history: volatility, drawdowns, streaks,
 * extreme days and Value at Risk. Everything is computed from daily closing prices.
 *
 * <p>A daily return is the change from one trading day's close to the next, in percent, so N
 * trading days give N - 1 returns. Instances are immutable.
 */
public class RiskMetrics {

  /** Fewest trading days needed: 21 days give 20 returns, so the worst 5% is at least one day. */
  public static final int MIN_TRADING_DAYS = 21;

  /** Trading days in a year, used to annualize daily volatility. */
  public static final int TRADING_DAYS_PER_YEAR = 252;

  /** The share of worst days that Value at Risk cuts off: 5%, for 95% confidence. */
  static final double VALUE_AT_RISK_TAIL = 0.05;

  private final String symbol;
  private final LocalDate start;
  private final LocalDate end;
  private final int tradingDays;
  private final double annualizedVolatilityPercent;
  private final VolatilityLevel volatilityLevel;
  private final double maxDrawdownPercent;
  private final LocalDate maxDrawdownPeakDate;
  private final LocalDate maxDrawdownTroughDate;
  private final double currentDrawdownPercent;
  private final LocalDate highDate;
  private final int daysUnderwater;
  private final int longestUpStreak;
  private final int longestDownStreak;
  private final DailyReturn bestDay;
  private final DailyReturn worstDay;
  private final double valueAtRisk95Percent;
  private final List<LocalDate> dates;
  private final List<Double> closes;
  private final List<Double> drawdownSeries;

  private RiskMetrics(Builder b) {
    this.symbol = b.symbol;
    this.start = b.start;
    this.end = b.end;
    this.tradingDays = b.tradingDays;
    this.annualizedVolatilityPercent = b.annualizedVolatilityPercent;
    this.volatilityLevel = VolatilityLevel.of(b.annualizedVolatilityPercent);
    this.maxDrawdownPercent = b.maxDrawdownPercent;
    this.maxDrawdownPeakDate = b.maxDrawdownPeakDate;
    this.maxDrawdownTroughDate = b.maxDrawdownTroughDate;
    this.currentDrawdownPercent = b.currentDrawdownPercent;
    this.highDate = b.highDate;
    this.daysUnderwater = b.daysUnderwater;
    this.longestUpStreak = b.longestUpStreak;
    this.longestDownStreak = b.longestDownStreak;
    this.bestDay = b.bestDay;
    this.worstDay = b.worstDay;
    this.valueAtRisk95Percent = b.valueAtRisk95Percent;
    this.dates = Collections.unmodifiableList(b.dates);
    this.closes = Collections.unmodifiableList(b.closes);
    this.drawdownSeries = Collections.unmodifiableList(b.drawdownSeries);
  }

  /**
   * Computes every risk metric for a price history.
   *
   * @param history the daily prices, e.g. the last 100 trading days
   * @return the metrics
   * @throws IllegalArgumentException if the history has fewer than {@value #MIN_TRADING_DAYS} days
   */
  public static RiskMetrics of(PriceHistory history) {
    final List<PricePoint> points = history.getPoints();
    if (points.size() < MIN_TRADING_DAYS) {
      throw new IllegalArgumentException(
          "need at least " + MIN_TRADING_DAYS + " trading days, got " + points.size());
    }
    final List<DailyReturn> returns = dailyReturns(points);
    final Builder b = new Builder();
    b.symbol = history.getSymbol();
    b.start = points.get(0).getDate();
    b.end = points.get(points.size() - 1).getDate();
    b.tradingDays = points.size();
    b.annualizedVolatilityPercent =
        sampleStandardDeviation(returns) * Math.sqrt(TRADING_DAYS_PER_YEAR);
    measureDrawdowns(points, b);
    measureStreaks(returns, b);
    b.bestDay = Collections.max(returns, Comparator.comparingDouble(DailyReturn::getPercent));
    b.worstDay = Collections.min(returns, Comparator.comparingDouble(DailyReturn::getPercent));
    b.valueAtRisk95Percent = valueAtRisk(returns);
    for (PricePoint point : points) {
      b.dates.add(point.getDate());
      b.closes.add(point.getClose());
    }
    b.drawdownSeries = drawdownSeries(points);
    return new RiskMetrics(b);
  }

  /** The change from each close to the next, in percent. */
  static List<DailyReturn> dailyReturns(List<PricePoint> points) {
    final List<DailyReturn> returns = new ArrayList<>();
    for (int i = 1; i < points.size(); i++) {
      final double previous = points.get(i - 1).getClose();
      final double current = points.get(i).getClose();
      returns.add(new DailyReturn(points.get(i).getDate(), (current - previous) / previous * 100));
    }
    return returns;
  }

  /** Sample standard deviation (dividing by n - 1), in percent. */
  static double sampleStandardDeviation(List<DailyReturn> returns) {
    double sum = 0;
    for (DailyReturn r : returns) {
      sum += r.getPercent();
    }
    final double mean = sum / returns.size();
    double squares = 0;
    for (DailyReturn r : returns) {
      final double deviation = r.getPercent() - mean;
      squares += deviation * deviation;
    }
    return Math.sqrt(squares / (returns.size() - 1));
  }

  /**
   * Walks the closes once, keeping the highest close so far (the running peak).
   *
   * <ul>
   *   <li>A day is underwater when it closes below the highest close of all earlier days.
   *   <li>The drawdown on a day is how far it is below that peak, in percent; the largest one is
   *       the max drawdown, kept with its peak and low (trough) dates. The first, earliest one
   *       wins a tie.
   *   <li>The current drawdown compares the last close with the highest close of the period.
   * </ul>
   */
  private static void measureDrawdowns(List<PricePoint> points, Builder b) {
    PricePoint peak = points.get(0);
    for (int i = 1; i < points.size(); i++) {
      final PricePoint day = points.get(i);
      if (day.getClose() < peak.getClose()) {
        b.daysUnderwater++;
        final double drawdown = (peak.getClose() - day.getClose()) / peak.getClose() * 100;
        if (drawdown > b.maxDrawdownPercent) {
          b.maxDrawdownPercent = drawdown;
          b.maxDrawdownPeakDate = peak.getDate();
          b.maxDrawdownTroughDate = day.getDate();
        }
      } else if (day.getClose() > peak.getClose()) {
        peak = day;
      }
    }
    final PricePoint last = points.get(points.size() - 1);
    b.highDate = peak.getDate();
    b.currentDrawdownPercent = (peak.getClose() - last.getClose()) / peak.getClose() * 100;
  }

  /**
   * How far each day closed below the highest close so far, in percent: 0 on a day that is at a
   * new high (or the first day), 12.5 on a day 12.5% below the running peak. Used to chart the
   * drawdowns; its largest value is the max drawdown.
   *
   * @param points the prices, oldest first
   * @return one value per day
   */
  static List<Double> drawdownSeries(List<PricePoint> points) {
    final List<Double> series = new ArrayList<>();
    double peak = points.get(0).getClose();
    for (PricePoint point : points) {
      peak = Math.max(peak, point.getClose());
      series.add((peak - point.getClose()) / peak * 100);
    }
    return series;
  }

  /** Most consecutive up days and down days; a day with no change ends both streaks. */
  private static void measureStreaks(List<DailyReturn> returns, Builder b) {
    int up = 0;
    int down = 0;
    for (DailyReturn r : returns) {
      if (r.getPercent() > 0) {
        up++;
        down = 0;
      } else if (r.getPercent() < 0) {
        down++;
        up = 0;
      } else {
        up = 0;
        down = 0;
      }
      b.longestUpStreak = Math.max(b.longestUpStreak, up);
      b.longestDownStreak = Math.max(b.longestDownStreak, down);
    }
  }

  /**
   * Historical 95% Value at Risk: the return at the 5th percentile. With the returns sorted from
   * worst to best, it is the one at position ceil(5% of the count), e.g. the 5th-worst of 99.
   */
  static double valueAtRisk(List<DailyReturn> returns) {
    final List<Double> sorted = new ArrayList<>();
    for (DailyReturn r : returns) {
      sorted.add(r.getPercent());
    }
    Collections.sort(sorted);
    final int position = (int) Math.ceil(VALUE_AT_RISK_TAIL * sorted.size());
    return sorted.get(Math.max(position, 1) - 1);
  }

  public String getSymbol() {
    return symbol;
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

  /**
   * Returns how much the daily returns vary, scaled to a year: sample standard deviation of the
   * daily returns times the square root of {@value #TRADING_DAYS_PER_YEAR}.
   *
   * @return e.g. 32.5 for 32.5% a year
   */
  public double getAnnualizedVolatilityPercent() {
    return annualizedVolatilityPercent;
  }

  public VolatilityLevel getVolatilityLevel() {
    return volatilityLevel;
  }

  /**
   * Returns the largest fall from a previous peak close to a later close.
   *
   * @return a positive number, e.g. 12.4 for a 12.4% fall; 0 if the price never fell below a peak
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
   * Returns how far the last close is below the highest close of the period.
   *
   * @return a positive number, e.g. 5.0 for 5% below the high; 0 if the last day is the high
   */
  public double getCurrentDrawdownPercent() {
    return currentDrawdownPercent;
  }

  /**
   * Returns the date of the highest close of the period (the earliest one if tied).
   *
   * @return the date
   */
  public LocalDate getHighDate() {
    return highDate;
  }

  /**
   * Returns how many trading days closed below the highest close of all earlier days.
   *
   * @return the count
   */
  public int getDaysUnderwater() {
    return daysUnderwater;
  }

  public int getLongestUpStreak() {
    return longestUpStreak;
  }

  public int getLongestDownStreak() {
    return longestDownStreak;
  }

  /**
   * Returns the day with the largest daily return (the earliest one if tied).
   *
   * @return the best day
   */
  public DailyReturn getBestDay() {
    return bestDay;
  }

  /**
   * Returns the day with the smallest daily return (the earliest one if tied).
   *
   * @return the worst day
   */
  public DailyReturn getWorstDay() {
    return worstDay;
  }

  /**
   * Returns the historical 95% Value at Risk: on 95% of days the return was at least this.
   *
   * @return a daily return in percent, usually negative, e.g. -3.1
   */
  public double getValueAtRisk95Percent() {
    return valueAtRisk95Percent;
  }

  /**
   * Returns every trading day of the period, oldest first, for charts.
   *
   * @return an unmodifiable list, one per day
   */
  public List<LocalDate> getDates() {
    return dates;
  }

  /**
   * Returns each day's close, matching {@link #getDates()}.
   *
   * @return an unmodifiable list, one per day
   */
  public List<Double> getCloses() {
    return closes;
  }

  /**
   * Returns how far each day closed below the highest close so far, matching {@link #getDates()}.
   *
   * @return an unmodifiable list of positive numbers (0 at a new high), one per day
   */
  public List<Double> getDrawdownSeries() {
    return drawdownSeries;
  }

  /** Collects the values while they are computed, so the constructor stays short. */
  private static final class Builder {
    private String symbol;
    private LocalDate start;
    private LocalDate end;
    private int tradingDays;
    private double annualizedVolatilityPercent;
    private double maxDrawdownPercent;
    private LocalDate maxDrawdownPeakDate;
    private LocalDate maxDrawdownTroughDate;
    private double currentDrawdownPercent;
    private LocalDate highDate;
    private int daysUnderwater;
    private int longestUpStreak;
    private int longestDownStreak;
    private DailyReturn bestDay;
    private DailyReturn worstDay;
    private double valueAtRisk95Percent;
    private final List<LocalDate> dates = new ArrayList<>();
    private final List<Double> closes = new ArrayList<>();
    private List<Double> drawdownSeries = new ArrayList<>();
  }
}
