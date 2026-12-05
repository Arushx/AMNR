package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StrategiesStateTest {

  private static StrategiesState withResult() {
    final StrategiesState state = new StrategiesState();
    state.setSelectedStrategyId("momentum");
    state.setStockLabels(List.of("Stock"));
    state.setTickers(List.of("KO"));
    state.setStockErrors(List.of(""));
    state.setError("Something failed");
    state.setResultTitle("Trend following · KO");
    state.setPeriodText("period");
    state.setTotalReturnText("+4.50%");
    state.setBuyAndHoldText("Buy & hold +1.00%");
    state.setVersusBuyAndHoldText("+3.50 pts");
    state.setTradesText("9");
    state.setWinRateText("56%");
    state.setWinDetailText("5 of 9 trades in profit");
    return state;
  }

  @Test
  void startsEmpty() {
    final StrategiesState state = new StrategiesState();

    assertEquals("", state.getSelectedStrategyId());
    assertTrue(state.getStockLabels().isEmpty());
    assertTrue(state.getTickers().isEmpty());
    assertNull(state.getError());
    assertFalse(state.hasResult());
  }

  @Test
  void copyHasEveryField() {
    final StrategiesState copy = new StrategiesState(withResult());

    assertEquals("momentum", copy.getSelectedStrategyId());
    assertEquals(List.of("Stock"), copy.getStockLabels());
    assertEquals(List.of("KO"), copy.getTickers());
    assertEquals(List.of(""), copy.getStockErrors());
    assertEquals("Something failed", copy.getError());
    assertEquals("Trend following · KO", copy.getResultTitle());
    assertEquals("period", copy.getPeriodText());
    assertEquals("+4.50%", copy.getTotalReturnText());
    assertEquals("Buy & hold +1.00%", copy.getBuyAndHoldText());
    assertEquals("+3.50 pts", copy.getVersusBuyAndHoldText());
    assertEquals("9", copy.getTradesText());
    assertEquals("56%", copy.getWinRateText());
    assertEquals("5 of 9 trades in profit", copy.getWinDetailText());
    assertTrue(copy.hasResult());
  }

  @Test
  void changingACopyLeavesTheOriginalUnchanged() {
    final StrategiesState original = withResult();
    final StrategiesState copy = new StrategiesState(original);

    copy.setTickers(List.of("PEP"));
    copy.setError(null);
    copy.clearResult();

    assertEquals(List.of("KO"), original.getTickers());
    assertEquals("Something failed", original.getError());
    assertTrue(original.hasResult());
  }

  @Test
  void clearResultEmptiesOnlyTheResult() {
    final StrategiesState state = withResult();

    state.clearResult();

    assertFalse(state.hasResult());
    assertEquals("", state.getTotalReturnText());
    assertEquals("", state.getWinDetailText());
    assertEquals("momentum", state.getSelectedStrategyId());
    assertEquals(List.of("KO"), state.getTickers());
    assertEquals("Something failed", state.getError());
  }

  @Test
  void listsAreCopiedAndCannotBeChanged() {
    final List<String> tickers = new ArrayList<>(List.of("KO"));
    final StrategiesState state = new StrategiesState();
    state.setTickers(tickers);

    tickers.set(0, "PEP");

    assertEquals(List.of("KO"), state.getTickers());
    assertThrows(UnsupportedOperationException.class, () -> state.getTickers().add("PEP"));
  }
}
