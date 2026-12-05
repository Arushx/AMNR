package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import use_case.select_strategy.SelectStrategyInputBoundary;
import use_case.select_strategy.SelectStrategyInputData;

class SelectStrategyControllerTest {

  @Test
  void passesStrategyIdToUseCaseUnchanged() {
    final RecordingUseCase useCase = new RecordingUseCase();
    final SelectStrategyController controller = new SelectStrategyController(useCase);

    controller.execute("momentum");

    assertNotNull(useCase.received);
    assertEquals("momentum", useCase.received.getStrategyId());
  }

  /** Remembers the input it was given. */
  private static class RecordingUseCase implements SelectStrategyInputBoundary {
    private SelectStrategyInputData received;

    @Override
    public void execute(SelectStrategyInputData inputData) {
      received = inputData;
    }
  }
}
