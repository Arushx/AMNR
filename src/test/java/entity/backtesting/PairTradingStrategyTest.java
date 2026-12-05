package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import entity.backtesting.analysis.Pair;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PairTradingStrategyTest {

  private static final double DELTA = 1e-9;
  private static final LocalDate NOV1 = LocalDate.of(2026, 11, 1);

  private static PricePoint day(int index, double close) {
    return new PricePoint(NOV1.plusDays(index), close, close, close, close, 100);
  }

  /** Builds a history whose closes run on consecutive days from Nov 1. */
  private static PriceHistory history(String symbol, double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      points.add(day(i, closes[i]));
    }
    return new PriceHistory(symbol, points);
  }

  private static double[] flat(int days, double close) {
    final double[] closes = new double[days];
    for (int i = 0; i < days; i++) {
      closes[i] = close;
    }
    return closes;
  }

  /**
   * With a lookback of 2 the z-score is +1 when the spread rose, -1 when it fell and 0 when it held,
   * so these thresholds buy on a fall and sell on a rise.
   */
  private static PairTradingStrategy shortLookback(Pair pair) {
    return new PairTradingStrategy(pair, 2, -0.5, 0.5);
  }

  @Test
  void buysWhenFirstGetsCheapAndSellsWhenItRecovers() {
    // B is flat, so the spread follows A. Scores: NaN, -1, 0, +1, +1, -1.
    // Day 1 buys at 9; day 2 holds (0 is below the exit); day 3 sells at 10.
    final Pair pair = new Pair(history("A", 10, 9, 9, 10, 11, 10), history("B", flat(6, 10)));

    final List<Trade> trades = shortLookback(pair).getTrades();

    assertEquals(1, trades.size());
    assertEquals(NOV1.plusDays(1), trades.get(0).getEntryDate());
    assertEquals(9, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(NOV1.plusDays(3), trades.get(0).getExitDate());
    assertEquals(10, trades.get(0).getExitPrice(), DELTA);
  }

  @Test
  void secondStockIsOnlyUsedAsData() {
    // A is flat; B's rise makes A relatively cheap. Scores: NaN, -1, +1, +1.
    // It buys and sells A at A's price, never B's.
    final Pair pair = new Pair(history("A", flat(4, 10)), history("B", 10, 11, 10, 9));

    final List<Trade> trades = shortLookback(pair).getTrades();

    assertEquals(1, trades.size());
    assertEquals(10, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(10, trades.get(0).getExitPrice(), DELTA);
    assertEquals(NOV1.plusDays(1), trades.get(0).getEntryDate());
    assertEquals(NOV1.plusDays(2), trades.get(0).getExitDate());
  }

  @Test
  void expensiveFirstStockIsNotTraded() {
    // A only rises relative to B; with no short selling there is nothing to do.
    final Pair pair = new Pair(history("A", 10, 11, 12, 13, 14), history("B", flat(5, 10)));

    assertTrue(shortLookback(pair).getTrades().isEmpty());
  }

  @Test
  void noTradeBeforeTheFirstFullWindow() {
    // The dip on day 1 has recovered by day 3, the first day with a lookback-4 score.
    final Pair pair = new Pair(history("A", 10, 5, 10, 10, 10), history("B", flat(5, 10)));

    assertTrue(new PairTradingStrategy(pair, 4, -0.5, 0.5).getTrades().isEmpty());
    // With a lookback of 2, day 1 has a score and the same dip is bought.
    assertEquals(1, shortLookback(pair).getTrades().size());
  }

  @Test
  void runsOnlyOnSharedDates() {
    // B is missing day 2, so A's dip that day is never seen.
    final PriceHistory first = history("A", 10, 10, 5, 10, 10);
    final PriceHistory second =
        new PriceHistory("B", List.of(day(0, 10), day(1, 10), day(3, 10), day(4, 10)));
    final PairTradingStrategy strategy = shortLookback(new Pair(first, second));

    assertEquals(4, strategy.getDates().size());
    assertEquals(List.of(10.0, 10.0, 10.0, 10.0), strategy.getCloses());
    assertTrue(strategy.getTrades().isEmpty());
  }

  @Test
  void defaultsBuyAtTwoDeviationsAndSellNearTheMean() {
    // 20 flat days, then A halves for one day and recovers. On the dip the 20-day z-score is
    // -sqrt(19), below -2: buy at 5. The next day it is 1 / sqrt(19), above -0.5: sell at 10.
    final double[] closes = flat(23, 10);
    closes[20] = 5;
    final Pair pair = new Pair(history("A", closes), history("B", flat(23, 10)));

    final List<Trade> trades = new PairTradingStrategy(pair).getTrades();

    assertEquals(1, trades.size());
    assertEquals(NOV1.plusDays(20), trades.get(0).getEntryDate());
    assertEquals(5, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(NOV1.plusDays(21), trades.get(0).getExitDate());
    assertEquals(10, trades.get(0).getExitPrice(), DELTA);
  }

  @Test
  void laterPricesDoNotChangeEarlierDecisions() {
    final Pair calm =
        new Pair(history("A", 10, 9, 9, 10, 10, 10, 10), history("B", flat(7, 10)));
    final Pair spike =
        new Pair(history("A", 10, 9, 9, 10, 10, 40, 2), history("B", flat(7, 10)));

    final Trade calmFirst = shortLookback(calm).getTrades().get(0);
    final Trade spikeFirst = shortLookback(spike).getTrades().get(0);

    assertEquals(calmFirst.getEntryDate(), spikeFirst.getEntryDate());
    assertEquals(calmFirst.getExitDate(), spikeFirst.getExitDate());
    assertEquals(calmFirst.getExitPrice(), spikeFirst.getExitPrice(), DELTA);
  }

  @Test
  void invalidArgumentsAreRejected() {
    final Pair pair = new Pair(history("A", 10, 11, 12), history("B", 10, 11, 12));

    assertThrows(IllegalArgumentException.class, () -> new PairTradingStrategy(null));
    assertThrows(IllegalArgumentException.class, () -> new PairTradingStrategy(pair, 1, -2, -0.5));
    assertThrows(IllegalArgumentException.class, () -> new PairTradingStrategy(pair, 5, 1, 1));
    assertThrows(IllegalArgumentException.class, () -> new PairTradingStrategy(pair, 5, 1, -1));
  }
}
