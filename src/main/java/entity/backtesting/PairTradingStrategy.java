package entity.backtesting;

import entity.backtesting.analysis.Pair;
import java.util.List;

/**
 * Pair trading on the first stock of a {@link Pair}, using the second only as a yardstick.
 *
 * <p>When the first stock gets unusually cheap compared with the second (the spread's rolling
 * z-score falls below the entry score), it buys the first stock, betting the gap will close. It
 * sells once the z-score climbs back to the exit score. Each score only looks at the last lookback
 * days, so no decision uses later prices. Until the first full lookback window, there is no score
 * and it doesn't buy.
 *
 * <p>Only buys (no short selling), so a stock that gets unusually expensive is not traded. It runs
 * over the dates both stocks traded. Instances are immutable.
 */
public class PairTradingStrategy extends CloseSignalStrategy {

  /** How many shared trading days each z-score is measured over, about a month. */
  public static final int DEFAULT_LOOKBACK_DAYS = 20;
  /** Buy when the z-score falls below this: the first stock is two deviations cheap. */
  public static final double DEFAULT_ENTRY_SCORE = -2.0;
  /** Sell when the z-score rises to this: the gap has mostly closed. */
  public static final double DEFAULT_EXIT_SCORE = -0.5;

  private final List<Double> scores;
  private final double entryScore;
  private final double exitScore;

  /**
   * Creates the strategy with the default lookback and scores.
   *
   * @param pair the traded stock (first) and the stock it is measured against (second)
   * @throws IllegalArgumentException if the pair is null
   */
  public PairTradingStrategy(Pair pair) {
    this(pair, DEFAULT_LOOKBACK_DAYS, DEFAULT_ENTRY_SCORE, DEFAULT_EXIT_SCORE);
  }

  /**
   * Creates the strategy.
   *
   * @param pair the traded stock (first) and the stock it is measured against (second)
   * @param lookbackDays how many shared trading days each z-score is measured over
   * @param entryScore buy when the z-score falls below this
   * @param exitScore sell when the z-score rises to this or higher
   * @throws IllegalArgumentException if the pair is null, the lookback is less than 2, or the
   *     entry score is not below the exit score
   */
  public PairTradingStrategy(Pair pair, int lookbackDays, double entryScore, double exitScore) {
    super(requirePair(pair).getSharedDates(), pair.getFirstCloses());
    if (entryScore >= exitScore) {
      throw new IllegalArgumentException("entry score must be below exit score");
    }
    this.scores = pair.getRollingSpreadScores(lookbackDays);
    this.entryScore = entryScore;
    this.exitScore = exitScore;
  }

  @Override
  protected boolean wantsPosition(int day, boolean holding) {
    final double score = scores.get(day);
    if (Double.isNaN(score)) {
      // Not enough history for a score yet: keep doing what we were doing.
      return holding;
    }
    if (holding) {
      return score < exitScore;
    }
    return score < entryScore;
  }

  private static Pair requirePair(Pair pair) {
    if (pair == null) {
      throw new IllegalArgumentException("pair must not be null");
    }
    return pair;
  }
}
