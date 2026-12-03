package entity.backtesting.analysis;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A pair of stocks: the correlation between their daily returns, plus the series used to chart
 * the pair (prices rescaled to start at 100, the spread z-score, and the daily returns).
 *
 * <p>Everything is calculated only over trading dates shared by both price histories. Instances
 * are immutable.
 */
public class Pair {

  private static final double NORMALIZED_START = 100.0;
  /** Three shared dates give two daily returns, the fewest a correlation can use. */
  private static final int MIN_SHARED_DATES = 3;

  private final PriceHistory firstHistory;
  private final PriceHistory secondHistory;
  private final AlignedCloses aligned;

  /**
   * Creates a pair of stocks.
   *
   * @param firstHistory the first stock's price history
   * @param secondHistory the second stock's price history
   * @throws IllegalArgumentException if either history is null
   */
  public Pair(PriceHistory firstHistory, PriceHistory secondHistory) {
    if (firstHistory == null || secondHistory == null) {
      throw new IllegalArgumentException("price histories must not be null");
    }
    this.firstHistory = firstHistory;
    this.secondHistory = secondHistory;
    this.aligned = align(firstHistory, secondHistory);
  }

  public String getFirstTicker() {
    return firstHistory.getSymbol();
  }

  public String getSecondTicker() {
    return secondHistory.getSymbol();
  }

  public PriceHistory getFirstHistory() {
    return firstHistory;
  }

  public PriceHistory getSecondHistory() {
    return secondHistory;
  }

  /**
   * Returns how many daily returns both stocks share, i.e. the number of observations used by
   * {@link #getReturnsCorrelation()}. This is one less than the number of shared trading dates.
   *
   * @return the number of shared daily returns (0 if fewer than two dates are shared)
   */
  public int getSharedReturnCount() {
    return getFirstReturns().size();
  }

  /**
   * Calculates the Pearson correlation between the two stocks' daily percentage returns.
   *
   * @return the returns correlation, between -1 and 1
   * @throws IllegalStateException if the two stocks share fewer than three trading dates (for
   *     example because either one has no prices in the other's range), or either return series
   *     is constant
   */
  public double getReturnsCorrelation() {
    // Only dates where both stocks have a price count, so this covers either stock lacking data.
    if (aligned.dates.size() < MIN_SHARED_DATES) {
      throw new IllegalStateException("At least three shared trading dates are required");
    }
    return pearsonCorrelation(getFirstReturns(), getSecondReturns());
  }

  /**
   * Returns the trading dates both stocks have a price for, oldest first.
   *
   * @return the shared dates
   */
  public List<LocalDate> getSharedDates() {
    return Collections.unmodifiableList(aligned.dates);
  }

  /**
   * Returns the first stock's closing prices on the shared dates, rescaled so the first is 100.
   *
   * @return one value per shared date
   */
  public List<Double> getFirstNormalized() {
    return normalize(aligned.firstCloses);
  }

  /**
   * Returns the second stock's closing prices on the shared dates, rescaled so the first is 100.
   *
   * @return one value per shared date
   */
  public List<Double> getSecondNormalized() {
    return normalize(aligned.secondCloses);
  }

  /**
   * Returns the spread's z-score on each shared date. The spread is the log of the first close
   * divided by the second; its z-score is how many standard deviations it sits from its average
   * over the whole period. A spread that never changes has a z-score of 0 on every date.
   *
   * @return one z-score per shared date (empty if no dates are shared)
   */
  public List<Double> getSpreadScores() {
    final List<Double> spread = spread();
    if (spread.isEmpty()) {
      return Collections.emptyList();
    }
    final double mean = mean(spread);
    final double deviation = deviation(spread, mean);
    final List<Double> scores = new ArrayList<>();
    for (double value : spread) {
      scores.add(standardize(value, mean, deviation));
    }
    return Collections.unmodifiableList(scores);
  }

  /**
   * Returns the spread's z-score on each shared date, measured only against that date and the
   * {@code lookback - 1} dates before it. Unlike {@link #getSpreadScores()}, each score uses no
   * later prices, so a backtest can act on it on the day it is known.
   *
   * <p>The first {@code lookback - 1} dates don't have enough history yet and are
   * {@link Double#NaN}. A window whose spread never changes has a z-score of 0.
   *
   * @param lookback how many dates each score is measured over, including its own
   * @return one value per shared date (empty if no dates are shared)
   * @throws IllegalArgumentException if the lookback is less than 2
   */
  public List<Double> getRollingSpreadScores(int lookback) {
    if (lookback < 2) {
      throw new IllegalArgumentException("lookback must be at least 2");
    }
    final List<Double> spread = spread();
    final List<Double> scores = new ArrayList<>();
    for (int i = 0; i < spread.size(); i++) {
      if (i < lookback - 1) {
        scores.add(Double.NaN);
      } else {
        final List<Double> window = spread.subList(i - lookback + 1, i + 1);
        final double mean = mean(window);
        scores.add(standardize(spread.get(i), mean, deviation(window, mean)));
      }
    }
    return Collections.unmodifiableList(scores);
  }

  /**
   * Returns the first stock's closing prices on the shared dates, oldest first.
   *
   * @return one value per shared date
   */
  public List<Double> getFirstCloses() {
    return Collections.unmodifiableList(aligned.firstCloses);
  }

  /**
   * Returns the second stock's closing prices on the shared dates, oldest first.
   *
   * @return one value per shared date
   */
  public List<Double> getSecondCloses() {
    return Collections.unmodifiableList(aligned.secondCloses);
  }

  /**
   * Returns the first stock's daily returns between consecutive shared dates.
   *
   * @return one fewer value than {@link #getSharedDates()}
   */
  public List<Double> getFirstReturns() {
    return returns(aligned.firstCloses);
  }

  /**
   * Returns the second stock's daily returns between consecutive shared dates.
   *
   * @return one fewer value than {@link #getSharedDates()}
   */
  public List<Double> getSecondReturns() {
    return returns(aligned.secondCloses);
  }

  /**
   * Walks both histories (each sorted oldest first) together and keeps the closes on the dates
   * both stocks share. Done once, in the constructor.
   */
  private static AlignedCloses align(PriceHistory firstHistory, PriceHistory secondHistory) {
    final List<PricePoint> firstPoints = firstHistory.getPoints();
    final List<PricePoint> secondPoints = secondHistory.getPoints();
    final AlignedCloses result = new AlignedCloses();

    int i = 0;
    int j = 0;
    while (i < firstPoints.size() && j < secondPoints.size()) {
      final PricePoint first = firstPoints.get(i);
      final PricePoint second = secondPoints.get(j);
      final int comparison = first.getDate().compareTo(second.getDate());

      if (comparison < 0) {
        i++;
      } else if (comparison > 0) {
        j++;
      } else {
        // Both stocks have a price on this date.
        result.dates.add(first.getDate());
        result.firstCloses.add(first.getClose());
        result.secondCloses.add(second.getClose());
        i++;
        j++;
      }
    }
    return result;
  }

  private static List<Double> normalize(List<Double> closes) {
    final List<Double> result = new ArrayList<>();
    for (double close : closes) {
      result.add(close / closes.get(0) * NORMALIZED_START);
    }
    return Collections.unmodifiableList(result);
  }

  private static List<Double> returns(List<Double> closes) {
    final List<Double> result = new ArrayList<>();
    for (int i = 1; i < closes.size(); i++) {
      result.add((closes.get(i) - closes.get(i - 1)) / closes.get(i - 1));
    }
    return Collections.unmodifiableList(result);
  }

  /** Calculates the Pearson correlation of two equally sized series. */
  private static double pearsonCorrelation(List<Double> x, List<Double> y) {
    final int n = x.size();
    final double meanX = mean(x);
    final double meanY = mean(y);

    double numerator = 0;
    double sumSquaresX = 0;
    double sumSquaresY = 0;
    for (int i = 0; i < n; i++) {
      final double dx = x.get(i) - meanX;
      final double dy = y.get(i) - meanY;
      numerator += dx * dy;
      sumSquaresX += dx * dx;
      sumSquaresY += dy * dy;
    }

    if (sumSquaresX == 0 || sumSquaresY == 0) {
      throw new IllegalStateException("Correlation is undefined for constant returns");
    }
    return numerator / Math.sqrt(sumSquaresX * sumSquaresY);
  }

  /** The log of the first close divided by the second, one per shared date. */
  private List<Double> spread() {
    final List<Double> spread = new ArrayList<>();
    for (int i = 0; i < aligned.dates.size(); i++) {
      spread.add(Math.log(aligned.firstCloses.get(i) / aligned.secondCloses.get(i)));
    }
    return spread;
  }

  /** The population standard deviation of the values around their mean. */
  private static double deviation(List<Double> values, double mean) {
    double sumSquares = 0;
    for (double value : values) {
      sumSquares += (value - mean) * (value - mean);
    }
    return Math.sqrt(sumSquares / values.size());
  }

  private static double standardize(double value, double mean, double deviation) {
    if (deviation == 0) {
      return 0.0;
    }
    return (value - mean) / deviation;
  }

  private static double mean(List<Double> values) {
    double sum = 0;
    for (double value : values) {
      sum += value;
    }
    return sum / values.size();
  }

  /** The shared dates and both stocks' closes on them, index-aligned. */
  private static final class AlignedCloses {
    private final List<LocalDate> dates = new ArrayList<>();
    private final List<Double> firstCloses = new ArrayList<>();
    private final List<Double> secondCloses = new ArrayList<>();
  }
}
