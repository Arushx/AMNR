package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class AfterHoursStrategyTest {

  private static final double DELTA = 1e-9;

  /** A day with the given open and close; the high and low just span them. */
  private static PricePoint day(int dayOfMonth, double open, double close) {
    return new PricePoint(
        LocalDate.of(2026, 11, dayOfMonth),
        open, Math.max(open, close), Math.min(open, close), close, 100);
  }

  @Test
  void buysEachCloseAndSellsTheNextOpen() {
    final AfterHoursStrategy strategy =
        new AfterHoursStrategy(
            new PriceHistory("KO", List.of(day(2, 9, 10), day(3, 11, 12), day(4, 11.4, 13))));

    final List<Trade> trades = strategy.getTrades();

    assertEquals(2, trades.size());
    assertEquals(LocalDate.of(2026, 11, 2), trades.get(0).getEntryDate());
    assertEquals(10, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(LocalDate.of(2026, 11, 3), trades.get(0).getExitDate());
    assertEquals(11, trades.get(0).getExitPrice(), DELTA);
    assertEquals(12, trades.get(1).getEntryPrice(), DELTA);
    assertEquals(11.4, trades.get(1).getExitPrice(), DELTA);
  }

  @Test
  void earnsOnlyTheOvernightMoves() {
    // Overnight: 10 -> 11 (+10%), 12 -> 11.4 (-5%). The daytime moves are not held.
    final AfterHoursStrategy strategy =
        new AfterHoursStrategy(
            new PriceHistory("KO", List.of(day(2, 9, 10), day(3, 11, 12), day(4, 11.4, 13))));

    final BacktestResult result = new BacktestResult(strategy.getTrades(), 10, 13);

    assertEquals(1.1 * 0.95 - 1, result.getTotalReturn(), DELTA);
    assertEquals(0.5, result.getWinRate(), DELTA);
  }

  @Test
  void tradesCanFormABacktestResult() {
    // Each trade starts on the day the previous one was sold, which must be allowed.
    final AfterHoursStrategy strategy =
        new AfterHoursStrategy(
            new PriceHistory(
                "KO", List.of(day(2, 9, 10), day(3, 11, 12), day(4, 12, 13), day(5, 13, 14))));

    assertEquals(3, new BacktestResult(strategy.getTrades(), 10, 14).getTradeCount());
  }

  @Test
  void exposesDatesAndClosesInOrder() {
    final AfterHoursStrategy strategy =
        new AfterHoursStrategy(new PriceHistory("KO", List.of(day(3, 11, 12), day(2, 9, 10))));

    assertEquals(
        List.of(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3)), strategy.getDates());
    assertEquals(List.of(10.0, 12.0), strategy.getCloses());
  }

  @Test
  void fewerThanTwoDaysMakeNoTrades() {
    assertTrue(new AfterHoursStrategy(new PriceHistory("KO", List.of())).getTrades().isEmpty());
    assertTrue(
        new AfterHoursStrategy(new PriceHistory("KO", List.of(day(2, 9, 10))))
            .getTrades().isEmpty());
  }

  @Test
  void nullHistoryIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> new AfterHoursStrategy(null));
  }

  @Test
  void returnedListsCannotBeChanged() {
    final AfterHoursStrategy strategy =
        new AfterHoursStrategy(
            new PriceHistory("KO", List.of(day(2, 9, 10), day(3, 11, 12))));

    assertThrows(UnsupportedOperationException.class, () -> strategy.getDates().clear());
    assertThrows(UnsupportedOperationException.class, () -> strategy.getCloses().clear());
    assertThrows(UnsupportedOperationException.class, () -> strategy.getTrades().clear());
  }
}
