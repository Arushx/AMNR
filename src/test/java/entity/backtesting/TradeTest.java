package entity.backtesting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class TradeTest {

  private static final double DELTA = 1e-9;
  private static final LocalDate NOV2 = LocalDate.of(2026, 11, 2);
  private static final LocalDate NOV5 = LocalDate.of(2026, 11, 5);

  @Test
  void returnIsExitOverEntryMinusOne() {
    final Trade trade = new Trade(NOV2, 100, NOV5, 110);

    assertEquals(0.1, trade.getReturn(), DELTA);
    assertTrue(trade.isWin());
    assertEquals(NOV2, trade.getEntryDate());
    assertEquals(100, trade.getEntryPrice(), DELTA);
    assertEquals(NOV5, trade.getExitDate());
    assertEquals(110, trade.getExitPrice(), DELTA);
  }

  @Test
  void losingTradeHasNegativeReturn() {
    final Trade trade = new Trade(NOV2, 100, NOV5, 80);

    assertEquals(-0.2, trade.getReturn(), DELTA);
    assertFalse(trade.isWin());
  }

  @Test
  void breakEvenIsNotAWin() {
    assertFalse(new Trade(NOV2, 100, NOV5, 100).isWin());
  }

  @Test
  void exitOnTheEntryDayIsAllowed() {
    assertEquals(0.05, new Trade(NOV2, 100, NOV2, 105).getReturn(), DELTA);
  }

  @Test
  void exitBeforeEntryIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> new Trade(NOV5, 100, NOV2, 110));
  }

  @Test
  void nonPositivePricesAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new Trade(NOV2, 0, NOV5, 110));
    assertThrows(IllegalArgumentException.class, () -> new Trade(NOV2, 100, NOV5, -1));
  }

  @Test
  void nullDatesAreRejected() {
    assertThrows(IllegalArgumentException.class, () -> new Trade(null, 100, NOV5, 110));
    assertThrows(IllegalArgumentException.class, () -> new Trade(NOV2, 100, null, 110));
  }
}
