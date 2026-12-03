package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CloseSignalStrategyTest {

  private static final double DELTA = 1e-9;

  /** Holds on the days marked true, and records each decision it was asked for. */
  private static class ScriptedStrategy extends CloseSignalStrategy {
    private final boolean[] script;
    private final List<Integer> askedDays = new ArrayList<>();
    private final List<Boolean> holdingWhenAsked = new ArrayList<>();

    ScriptedStrategy(List<Double> closes, boolean... script) {
      super(dates(closes.size()), closes);
      this.script = script;
    }

    @Override
    protected boolean wantsPosition(int day, boolean holding) {
      askedDays.add(day);
      holdingWhenAsked.add(holding);
      return script[day];
    }
  }

  private static List<LocalDate> dates(int count) {
    final List<LocalDate> dates = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      dates.add(LocalDate.of(2026, 11, i + 1));
    }
    return dates;
  }

  @Test
  void buysAndSellsAtTheCloseWhenTheAnswerChanges() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0, 13.0, 14.0), false, true, true, false, false);

    final List<Trade> trades = strategy.getTrades();

    assertEquals(1, trades.size());
    assertEquals(LocalDate.of(2026, 11, 2), trades.get(0).getEntryDate());
    assertEquals(11.0, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(LocalDate.of(2026, 11, 4), trades.get(0).getExitDate());
    assertEquals(13.0, trades.get(0).getExitPrice(), DELTA);
  }

  @Test
  void makesSeparateTradesForSeparateHolds() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(
            List.of(10.0, 11.0, 12.0, 13.0, 14.0, 15.0), true, false, true, true, false, false);

    final List<Trade> trades = strategy.getTrades();

    assertEquals(2, trades.size());
    assertEquals(10.0, trades.get(0).getEntryPrice(), DELTA);
    assertEquals(11.0, trades.get(0).getExitPrice(), DELTA);
    assertEquals(12.0, trades.get(1).getEntryPrice(), DELTA);
    assertEquals(14.0, trades.get(1).getExitPrice(), DELTA);
  }

  @Test
  void shareStillHeldIsSoldAtTheLastClose() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0, 13.0), false, true, true, true);

    final List<Trade> trades = strategy.getTrades();

    assertEquals(1, trades.size());
    assertEquals(LocalDate.of(2026, 11, 4), trades.get(0).getExitDate());
    assertEquals(13.0, trades.get(0).getExitPrice(), DELTA);
  }

  @Test
  void neverAskedAboutTheLastDay() {
    // Buying at the last close could never be sold, so the last day isn't asked about.
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0), false, false, true);

    assertTrue(strategy.getTrades().isEmpty());
    assertEquals(List.of(0, 1), strategy.askedDays);
  }

  @Test
  void tellsTheSubclassWhetherItIsHolding() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0, 13.0, 14.0), true, true, false, false, false);

    strategy.getTrades();

    assertEquals(List.of(false, true, true, false), strategy.holdingWhenAsked);
  }

  @Test
  void tradesAreWorkedOutOnce() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0), true, false, false);

    final List<Trade> first = strategy.getTrades();
    final List<Trade> second = strategy.getTrades();

    assertSame(first, second);
    assertEquals(2, strategy.askedDays.size());
  }

  @Test
  void tooFewDaysMakeNoTrades() {
    assertTrue(new ScriptedStrategy(List.of(), new boolean[0]).getTrades().isEmpty());
    assertTrue(new ScriptedStrategy(List.of(10.0), true).getTrades().isEmpty());
  }

  @Test
  void exposesDatesAndCloses() {
    final ScriptedStrategy strategy = new ScriptedStrategy(List.of(10.0, 11.0), false, false);

    assertEquals(dates(2), strategy.getDates());
    assertEquals(List.of(10.0, 11.0), strategy.getCloses());
  }

  @Test
  void mismatchedOrNullListsAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new FlatStrategy(dates(2), List.of(10.0)));
    assertThrows(IllegalArgumentException.class, () -> new FlatStrategy(null, List.of(10.0)));
    assertThrows(IllegalArgumentException.class, () -> new FlatStrategy(dates(1), null));
  }

  /** Never holds; used to test the constructor's checks. */
  private static class FlatStrategy extends CloseSignalStrategy {
    FlatStrategy(List<LocalDate> dates, List<Double> closes) {
      super(dates, closes);
    }

    @Override
    protected boolean wantsPosition(int day, boolean holding) {
      return false;
    }
  }

  @Test
  void returnedListsCannotBeChanged() {
    final ScriptedStrategy strategy =
        new ScriptedStrategy(List.of(10.0, 11.0, 12.0), true, false, false);

    assertThrows(UnsupportedOperationException.class, () -> strategy.getDates().clear());
    assertThrows(UnsupportedOperationException.class, () -> strategy.getCloses().clear());
    assertThrows(UnsupportedOperationException.class, () -> strategy.getTrades().clear());
  }
}
