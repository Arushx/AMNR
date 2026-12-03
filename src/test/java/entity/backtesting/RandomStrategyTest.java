package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RandomStrategyTest {

  private static final double DELTA = 1e-9;
  private static final LocalDate NOV1 = LocalDate.of(2026, 11, 1);

  /** A "random" generator that returns the given coin flips in order, and counts them. */
  private static class ScriptedRandom extends Random {
    private final boolean[] flips;
    private int used;

    ScriptedRandom(boolean... flips) {
      this.flips = flips;
    }

    @Override
    public boolean nextBoolean() {
      return flips[used++];
    }
  }

  /** Builds a history whose closes run on consecutive days from Nov 1. */
  private static PriceHistory history(double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      final double close = closes[i];
      points.add(new PricePoint(NOV1.plusDays(i), close, close, close, close, 100));
    }
    return new PriceHistory("KO", points);
  }

  private static PriceHistory risingHistory(int days) {
    final double[] closes = new double[days];
    for (int i = 0; i < days; i++) {
      closes[i] = 10 + i;
    }
    return history(closes);
  }

  @Test
  void tradesFollowTheCoinFlips() {
    // Flips for days 0-4: hold, hold, out, hold, out. Day 5 is the last and isn't flipped.
    final RandomStrategy strategy =
        new RandomStrategy(
            history(10, 11, 12, 13, 14, 15), new ScriptedRandom(true, true, false, true, false));

    final List<Trade> trades = strategy.getTrades();

    assertEquals(2, trades.size());
    assertEquals(10, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(12, trades.get(0).getExitPrice(), DELTA);
    assertEquals(13, trades.get(1).getEntryPrice(), DELTA);
    assertEquals(14, trades.get(1).getExitPrice(), DELTA);
  }

  @Test
  void flipsOnceForEveryDayButTheLast() {
    final ScriptedRandom coin = new ScriptedRandom(false, false, false, false);

    new RandomStrategy(history(10, 11, 12, 13, 14), coin).getTrades();

    assertEquals(4, coin.used);
  }

  @Test
  void sameSeedGivesSameTrades() {
    final List<Trade> first = new RandomStrategy(risingHistory(60), new Random(42)).getTrades();
    final List<Trade> second = new RandomStrategy(risingHistory(60), new Random(42)).getTrades();

    assertEquals(first.size(), second.size());
    for (int i = 0; i < first.size(); i++) {
      assertEquals(first.get(i).getEntryDate(), second.get(i).getEntryDate());
      assertEquals(first.get(i).getExitDate(), second.get(i).getExitDate());
    }
  }

  @Test
  void tradesAreKeptAfterTheFirstRequest() {
    final ScriptedRandom coin = new ScriptedRandom(true, false);
    final RandomStrategy strategy = new RandomStrategy(history(10, 11, 12), coin);

    final List<Trade> first = strategy.getTrades();
    final List<Trade> second = strategy.getTrades();

    assertSame(first, second);
    assertEquals(2, coin.used);
  }

  @Test
  void seededRunMakesValidBacktest() {
    final RandomStrategy strategy = new RandomStrategy(risingHistory(100), new Random(7));

    final BacktestResult result = new BacktestResult(strategy.getTrades(), 10, 109);

    assertTrue(result.getTradeCount() > 0);
    // Every close is higher than the one before, so every trade wins.
    assertEquals(1.0, result.getWinRate(), DELTA);
  }

  @Test
  void invalidArgumentsAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new RandomStrategy(null, new Random(1)));
    assertThrows(IllegalArgumentException.class, () -> new RandomStrategy(history(10, 11), null));
  }
}
