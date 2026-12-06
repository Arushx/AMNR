package interface_adapter.explain_movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.explain_movement.ExplainRecentMoveInputData;

class ExplainMovementControllerTest {

  private final List<ExplainRecentMoveInputData> received = new ArrayList<>();
  private final ExplainMovementController controller =
      new ExplainMovementController(received::add);

  @Test
  void rangeButtonsBecomePeriods() {
    controller.execute("ACME", "1D");
    controller.execute("ACME", "1W");
    controller.execute("ACME", "1M");
    controller.execute("ACME", "3M");

    assertEquals(Period.ofDays(1), received.get(0).getRange());
    assertEquals(Period.ofWeeks(1), received.get(1).getRange());
    assertEquals(Period.ofMonths(1), received.get(2).getRange());
    assertEquals(Period.ofMonths(3), received.get(3).getRange());
    assertEquals("ACME", received.get(0).getSymbol());
  }

  @Test
  void hundredDaysMeansTheWholeHistory() {
    controller.execute("ACME", "100D");

    assertNull(received.get(0).getRange());
  }
}
