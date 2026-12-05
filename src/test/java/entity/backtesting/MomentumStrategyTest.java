package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MomentumStrategyTest {

  private static final double DELTA = 1e-9;

  /** Builds a history whose closes run on consecutive days from Nov 1. */
  private static PriceHistory history(double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      final double close = closes[i];
      points.add(new PricePoint(LocalDate.of(2026, 11, i + 1), close, close, close, close, 100));
    }
    return new PriceHistory("KO", points);
  }

  @Test
  void holdsWhileTheCloseBeatsTheCloseLookbackDaysAgo() {
    // Lookback 2. Day 2: 12 > 10 buy. Day 3: 13 > 11 hold. Day 4: 11 < 12 sell.
    // Day 5: 10 < 13 out. Day 6: 12 > 11 buy, sold at the last close (day 7, 14).
    final MomentumStrategy strategy =
        new MomentumStrategy(history(10, 11, 12, 13, 11, 10, 12, 14), 2);

    final List<Trade> trades = strategy.getTrades();

    assertEquals(2, trades.size());
    assertEquals(LocalDate.of(2026, 11, 3), trades.get(0).getEntryDate());
    assertEquals(12, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(LocalDate.of(2026, 11, 5), trades.get(0).getExitDate());
    assertEquals(11, trades.get(0).getExitPrice(), DELTA);
    assertEquals(LocalDate.of(2026, 11, 7), trades.get(1).getEntryDate());
    assertEquals(12, trades.get(1).getEntryPrice(), DELTA);
    assertEquals(LocalDate.of(2026, 11, 8), trades.get(1).getExitDate());
    assertEquals(14, trades.get(1).getExitPrice(), DELTA);
  }

  @Test
  void neverHoldsBeforeTheLookbackHasPassed() {
    // Rising every day, but with lookback 3 the first buy can only be on day 3.
    final MomentumStrategy strategy = new MomentumStrategy(history(10, 11, 12, 13, 14), 3);

    final List<Trade> trades = strategy.getTrades();

    assertEquals(1, trades.size());
    assertEquals(LocalDate.of(2026, 11, 4), trades.get(0).getEntryDate());
    assertEquals(13, trades.get(0).getEntryPrice(), DELTA);
  }

  @Test
  void equalCloseIsNotMomentum() {
    final MomentumStrategy strategy = new MomentumStrategy(history(10, 11, 10, 11, 10), 2);

    assertTrue(strategy.getTrades().isEmpty());
  }

  @Test
  void fallingStockIsNeverHeld() {
    assertTrue(new MomentumStrategy(history(15, 14, 13, 12, 11, 10), 1).getTrades().isEmpty());
  }

  @Test
  void defaultLookbackIsTenDays() {
    // Rising every day: the default can first buy on the eleventh day (index 10).
    final double[] closes = new double[13];
    for (int i = 0; i < closes.length; i++) {
      closes[i] = 10 + i;
    }
    final MomentumStrategy strategy = new MomentumStrategy(history(closes));

    final List<Trade> trades = strategy.getTrades();

    assertEquals(1, trades.size());
    assertEquals(LocalDate.of(2026, 11, 11), trades.get(0).getEntryDate());
    assertEquals(20, trades.get(0).getEntryPrice(), DELTA);
  }

  @Test
  void laterPricesDoNotChangeEarlierDecisions() {
    // Same first five days; only the end differs. The first trade must be the same.
    final List<Trade> calm = new MomentumStrategy(history(10, 11, 12, 11, 10, 10, 10), 2)
        .getTrades();
    final List<Trade> spike = new MomentumStrategy(history(10, 11, 12, 11, 10, 50, 60), 2)
        .getTrades();

    assertEquals(calm.get(0).getEntryDate(), spike.get(0).getEntryDate());
    assertEquals(calm.get(0).getExitDate(), spike.get(0).getExitDate());
    assertEquals(calm.get(0).getExitPrice(), spike.get(0).getExitPrice(), DELTA);
  }

  @Test
  void usesTheHistorysDatesAndCloses() {
    final MomentumStrategy strategy = new MomentumStrategy(history(10, 11));

    assertEquals(
        List.of(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)), strategy.getDates());
    assertEquals(List.of(10.0, 11.0), strategy.getCloses());
  }

  @Test
  void invalidArgumentsAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new MomentumStrategy(null));
    assertThrows(IllegalArgumentException.class, () -> new MomentumStrategy(history(10, 11), 0));
  }
}
