package entity.backtesting.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PairTest {

  private static final double DELTA = 1e-9;

  private static PricePoint day(int dayOfMonth, double close) {
    return new PricePoint(LocalDate.of(2026, 11, dayOfMonth), close, close, close, close, 100);
  }

  /** Builds a history whose closes start on Nov 1 and run on consecutive days. */
  private static PriceHistory history(String symbol, double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      points.add(day(i + 1, closes[i]));
    }
    return new PriceHistory(symbol, points);
  }

  @Test
  void identicalReturnsHaveCorrelationOne() {
    // Second stock is always double the first, so its returns are identical.
    final Pair pair =
        new Pair(history("A", 10, 11, 10.5, 12, 11), history("B", 20, 22, 21, 24, 22));

    assertEquals(1.0, pair.getReturnsCorrelation(), DELTA);
    assertEquals(4, pair.getSharedReturnCount());
  }

  @Test
  void oppositeReturnsHaveCorrelationMinusOne() {
    // Returns: A = +10%, -10%, +10%; B = -10%, +10%, -10%.
    final Pair pair =
        new Pair(history("A", 100, 110, 99, 108.9), history("B", 100, 90, 99, 89.1));

    assertEquals(-1.0, pair.getReturnsCorrelation(), DELTA);
  }

  @Test
  void onlySharedDatesAreUsed() {
    // B is missing Nov 3; A's extra day must be skipped, not paired with B's Nov 4.
    final PriceHistory first = history("A", 10, 11, 50, 12, 13);
    final PriceHistory second =
        new PriceHistory("B", List.of(day(1, 20), day(2, 22), day(4, 24), day(5, 26)));
    final Pair pair = new Pair(first, second);

    // Shared dates: Nov 1, 2, 4, 5 -> 3 returns.
    assertEquals(3, pair.getSharedReturnCount());
    // A returns: 0.1, 12/11-1, 13/12-1 ; B returns: 0.1, 24/22-1, 26/24-1 (same shape).
    assertEquals(1.0, pair.getReturnsCorrelation(), DELTA);
  }

  @Test
  void fewerThanThreeSharedDatesIsRejected() {
    final Pair pair = new Pair(history("A", 10, 11), history("B", 20, 22));

    assertEquals(1, pair.getSharedReturnCount());
    assertThrows(IllegalStateException.class, pair::getReturnsCorrelation);
  }

  @Test
  void secondStockWithNoPricesIsRejected() {
    final Pair pair = new Pair(history("A", 10, 11, 12, 13), new PriceHistory("B", List.of()));

    assertEquals(0, pair.getSharedReturnCount());
    assertThrows(IllegalStateException.class, pair::getReturnsCorrelation);
  }

  @Test
  void firstStockWithNoPricesIsRejected() {
    final Pair pair = new Pair(new PriceHistory("A", List.of()), history("B", 20, 22, 21, 23));

    assertEquals(0, pair.getSharedReturnCount());
    assertThrows(IllegalStateException.class, pair::getReturnsCorrelation);
  }

  @Test
  void constantPricesAreRejected() {
    final Pair pair = new Pair(history("A", 10, 10, 10, 10), history("B", 20, 22, 21, 23));

    assertThrows(IllegalStateException.class, pair::getReturnsCorrelation);
  }

  @Test
  void nullHistoryIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> new Pair(null, history("B", 1, 2, 3)));
    assertThrows(IllegalArgumentException.class, () -> new Pair(history("A", 1, 2, 3), null));
  }

  @Test
  void exposesTickers() {
    final Pair pair = new Pair(history("ko", 1, 2), history("pep", 1, 2));

    assertEquals("KO", pair.getFirstTicker());
    assertEquals("PEP", pair.getSecondTicker());
  }

  @Test
  void sharedDatesSkipDaysOnlyOneStockTraded() {
    final PriceHistory first = history("A", 10, 11, 50, 12);
    final PriceHistory second =
        new PriceHistory("B", List.of(day(1, 20), day(2, 22), day(4, 24)));
    final Pair pair = new Pair(first, second);

    assertEquals(
        List.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 4)),
        pair.getSharedDates());
  }

  @Test
  void normalizedSeriesStartAtOneHundredAndFollowCloses() {
    final Pair pair = new Pair(history("A", 50, 55, 45), history("B", 20, 30, 10));

    final List<Double> first = pair.getFirstNormalized();
    final List<Double> second = pair.getSecondNormalized();
    assertEquals(100.0, first.get(0), DELTA);
    assertEquals(110.0, first.get(1), DELTA);
    assertEquals(90.0, first.get(2), DELTA);
    assertEquals(100.0, second.get(0), DELTA);
    assertEquals(150.0, second.get(1), DELTA);
    assertEquals(50.0, second.get(2), DELTA);
  }

  @Test
  void spreadScoresHaveMeanZeroAndDeviationOne() {
    final Pair pair =
        new Pair(history("A", 10, 12, 11, 15, 14), history("B", 20, 21, 23, 22, 25));

    final List<Double> scores = pair.getSpreadScores();
    assertEquals(5, scores.size());
    double mean = 0;
    for (double score : scores) {
      mean += score;
    }
    mean /= scores.size();
    double variance = 0;
    for (double score : scores) {
      variance += (score - mean) * (score - mean);
    }
    variance /= scores.size();
    assertEquals(0.0, mean, DELTA);
    assertEquals(1.0, variance, DELTA);
  }

  @Test
  void widerSpreadHasHigherScore() {
    // The ratio A / B is 0.5, 0.5, 0.6: the last day is the widest.
    final Pair pair = new Pair(history("A", 10, 11, 15), history("B", 20, 22, 25));

    final List<Double> scores = pair.getSpreadScores();
    assertEquals(scores.get(0), scores.get(1), DELTA);
    assertTrue(scores.get(2) > scores.get(0));
  }

  @Test
  void constantSpreadScoresAreZero() {
    final Pair pair = new Pair(history("A", 10, 11, 12), history("B", 20, 22, 24));

    assertEquals(List.of(0.0, 0.0, 0.0), pair.getSpreadScores());
  }

  @Test
  void returnsHaveOneFewerValueThanDates() {
    final Pair pair = new Pair(history("A", 10, 11, 9.9), history("B", 20, 18, 19.8));

    assertEquals(3, pair.getSharedDates().size());
    assertEquals(2, pair.getFirstReturns().size());
    assertEquals(0.1, pair.getFirstReturns().get(0), DELTA);
    assertEquals(-0.1, pair.getFirstReturns().get(1), DELTA);
    assertEquals(-0.1, pair.getSecondReturns().get(0), DELTA);
    assertEquals(0.1, pair.getSecondReturns().get(1), DELTA);
  }
}
