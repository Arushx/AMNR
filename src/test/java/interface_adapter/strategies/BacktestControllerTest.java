package interface_adapter.strategies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.backtest.BacktestInputBoundary;
import use_case.backtest.BacktestInputData;

class BacktestControllerTest {

  @Test
  void passesStrategyAndTickersToUseCaseUnchanged() {
    final RecordingUseCase useCase = new RecordingUseCase();
    final BacktestController controller = new BacktestController(useCase);

    controller.execute("pair_trading", List.of(" ko ", "PEP"));

    assertNotNull(useCase.received);
    assertEquals("pair_trading", useCase.received.getStrategyId());
    assertEquals(List.of(" ko ", "PEP"), useCase.received.getTickers());
  }

  /** Remembers the input it was given. */
  private static class RecordingUseCase implements BacktestInputBoundary {
    private BacktestInputData received;

    @Override
    public void execute(BacktestInputData inputData) {
      received = inputData;
    }
  }
}
