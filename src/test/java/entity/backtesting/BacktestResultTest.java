package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BacktestResultTest {

  private static final double DELTA = 1e-9;

  private static LocalDate nov(int day) {
    return LocalDate.of(2026, 11, day);
  }

  @Test
  void totalReturnCompoundsTrades() {
    // +10% then +10% compounds to +21%, not +20%.
    final BacktestResult result =
        new BacktestResult(
            List.of(new Trade(nov(2), 100, nov(3), 110), new Trade(nov(4), 50, nov(5), 55)),
            100, 100);

    assertEquals(0.21, result.getTotalReturn(), DELTA);
  }

  @Test
  void gainThenEqualLossEndsBelowZero() {
    final BacktestResult result =
        new BacktestResult(
            List.of(new Trade(nov(2), 100, nov(3), 150), new Trade(nov(4), 100, nov(5), 50)),
            100, 100);

    // 1.5 * 0.5 = 0.75.
    assertEquals(-0.25, result.getTotalReturn(), DELTA);
  }

  @Test
  void buyAndHoldUsesStartAndEndPrices() {
    final BacktestResult result = new BacktestResult(List.of(), 80, 100);

    assertEquals(0.25, result.getBuyAndHoldReturn(), DELTA);
  }

  @Test
  void countsTradesAndWins() {
    final BacktestResult result =
        new BacktestResult(
            List.of(
                new Trade(nov(2), 100, nov(3), 110),
                new Trade(nov(4), 100, nov(5), 90),
                new Trade(nov(6), 100, nov(9), 100),
                new Trade(nov(10), 100, nov(11), 101)),
            100, 100);

    assertEquals(4, result.getTradeCount());
    assertEquals(2, result.getWinningTradeCount());
    assertEquals(0.5, result.getWinRate(), DELTA);
  }

  @Test
  void noTradesMeansZeroReturnAndWinRate() {
    final BacktestResult result = new BacktestResult(List.of(), 100, 120);

    assertEquals(0.0, result.getTotalReturn(), DELTA);
    assertEquals(0, result.getTradeCount());
    assertEquals(0.0, result.getWinRate(), DELTA);
  }

  @Test
  void nextTradeMayStartOnThePreviousExitDay() {
    // Sell at the open, buy again at the close of the same day.
    final BacktestResult result =
        new BacktestResult(
            List.of(new Trade(nov(2), 100, nov(3), 101), new Trade(nov(3), 102, nov(4), 103)),
            100, 100);

    assertEquals(2, result.getTradeCount());
  }

  @Test
  void overlappingTradesAreRejected() {
    final List<Trade> trades =
        List.of(new Trade(nov(2), 100, nov(5), 110), new Trade(nov(4), 100, nov(6), 110));

    assertThrows(IllegalArgumentException.class, () -> new BacktestResult(trades, 100, 100));
  }

  @Test
  void outOfOrderTradesAreRejected() {
    final List<Trade> trades =
        List.of(new Trade(nov(5), 100, nov(6), 110), new Trade(nov(2), 100, nov(3), 110));

    assertThrows(IllegalArgumentException.class, () -> new BacktestResult(trades, 100, 100));
  }

  @Test
  void invalidArgumentsAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new BacktestResult(null, 100, 100));
    assertThrows(IllegalArgumentException.class, () -> new BacktestResult(List.of(), 0, 100));
    assertThrows(IllegalArgumentException.class, () -> new BacktestResult(List.of(), 100, -5));
  }

  @Test
  void tradesCannotBeChangedFromOutside() {
    final List<Trade> trades = new ArrayList<>();
    trades.add(new Trade(nov(2), 100, nov(3), 110));
    final BacktestResult result = new BacktestResult(trades, 100, 100);

    trades.clear();

    assertEquals(1, result.getTradeCount());
    assertThrows(UnsupportedOperationException.class, () -> result.getTrades().clear());
  }
}
