package use_case.pairanalysis;

import java.time.LocalDate;
import java.util.List;

/** The result of a successful pair analysis. Immutable. */
public class PairAnalysisOutputData {

  private final String firstTicker;
  private final String firstName;
  private final String secondTicker;
  private final String secondName;
  private final double correlation;
  private final int sharedReturnCount;
  private final List<LocalDate> sharedDates;
  private final List<Double> firstNormalized;
  private final List<Double> secondNormalized;
  private final List<Double> spreadScores;
  private final List<Double> firstReturns;
  private final List<Double> secondReturns;

  /**
   * Creates the output data.
   *
   * @param firstTicker the first ticker symbol
   * @param firstName the first company's name; may be empty if unknown
   * @param secondTicker the second ticker symbol
   * @param secondName the second company's name; may be empty if unknown
   * @param correlation the Pearson correlation of daily returns, between -1 and 1
   * @param sharedReturnCount how many daily returns the correlation was computed from
   * @param sharedDates the trading dates both stocks share, oldest first
   * @param firstNormalized the first stock's closes rescaled to start at 100, one per shared date
   * @param secondNormalized the second stock's closes rescaled to start at 100, one per shared date
   * @param spreadScores the spread's z-score, one per shared date
   * @param firstReturns the first stock's daily returns, one fewer than the shared dates
   * @param secondReturns the second stock's daily returns, one fewer than the shared dates
   */
  public PairAnalysisOutputData(
      String firstTicker,
      String firstName,
      String secondTicker,
      String secondName,
      double correlation,
      int sharedReturnCount,
      List<LocalDate> sharedDates,
      List<Double> firstNormalized,
      List<Double> secondNormalized,
      List<Double> spreadScores,
      List<Double> firstReturns,
      List<Double> secondReturns) {
    this.firstTicker = firstTicker;
    this.firstName = firstName;
    this.secondTicker = secondTicker;
    this.secondName = secondName;
    this.correlation = correlation;
    this.sharedReturnCount = sharedReturnCount;
    this.sharedDates = List.copyOf(sharedDates);
    this.firstNormalized = List.copyOf(firstNormalized);
    this.secondNormalized = List.copyOf(secondNormalized);
    this.spreadScores = List.copyOf(spreadScores);
    this.firstReturns = List.copyOf(firstReturns);
    this.secondReturns = List.copyOf(secondReturns);
  }

  public String getFirstTicker() {
    return firstTicker;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getSecondTicker() {
    return secondTicker;
  }

  public String getSecondName() {
    return secondName;
  }

  public double getCorrelation() {
    return correlation;
  }

  public int getSharedReturnCount() {
    return sharedReturnCount;
  }

  public List<LocalDate> getSharedDates() {
    return sharedDates;
  }

  public List<Double> getFirstNormalized() {
    return firstNormalized;
  }

  public List<Double> getSecondNormalized() {
    return secondNormalized;
  }

  public List<Double> getSpreadScores() {
    return spreadScores;
  }

  public List<Double> getFirstReturns() {
    return firstReturns;
  }

  public List<Double> getSecondReturns() {
    return secondReturns;
  }
}
