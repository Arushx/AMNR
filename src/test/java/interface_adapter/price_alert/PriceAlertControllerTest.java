package interface_adapter.price_alert;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.AlertCondition;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.set_price_target.SetPriceTargetInputData;
import use_case.simulate_price.SimulatePriceAction;

/** Checks that both controllers build the right input data. */
class PriceAlertControllerTest {

  private final List<SetPriceTargetInputData> targets = new ArrayList<>();
  private final List<SimulatePriceAction> actions = new ArrayList<>();
  private final SetPriceTargetController setTarget = new SetPriceTargetController(targets::add);
  private final SimulatePriceController simulate =
      new SimulatePriceController(input -> actions.add(input.getAction()));

  @Test
  void risingTargetIsParsedAndFromBelow() {
    setTarget.execute("AAPL", " 180.50 ", true);

    SetPriceTargetInputData input = targets.get(0);
    assertEquals("AAPL", input.getSymbol());
    assertEquals(180.50, input.getTargetPrice());
    assertEquals(AlertCondition.FROM_BELOW, input.getCondition());
  }

  @Test
  void fallingTargetIsFromAbove() {
    setTarget.execute("AAPL", "150", false);

    assertEquals(AlertCondition.FROM_ABOVE, targets.get(0).getCondition());
  }

  @Test
  void textThatIsNotANumberIsPassedAsNaN() {
    setTarget.execute("AAPL", "abc", true);
    setTarget.execute("AAPL", "", true);
    setTarget.execute("AAPL", null, true);

    for (SetPriceTargetInputData input : targets) {
      assertTrue(Double.isNaN(input.getTargetPrice()));
    }
  }

  @Test
  void simulateButtonsSendTheirActions() {
    simulate.advance();
    simulate.pause();
    simulate.resume();

    assertEquals(
        List.of(SimulatePriceAction.ADVANCE, SimulatePriceAction.PAUSE, SimulatePriceAction.RESUME),
        actions);
  }
}
