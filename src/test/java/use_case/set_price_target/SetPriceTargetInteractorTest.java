package use_case.set_price_target;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import data_access.InMemoryPriceSimulationDataAccessObject;
import entity.AlertCondition;
import entity.PriceHistory;
import entity.PricePoint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.PriceSimulation;
import use_case.SimulationStatus;
import use_case.StockDataUnavailableException;

/** Unit tests with a fake history source and a fake presenter: no network, no Swing. */
class SetPriceTargetInteractorTest {

  private static final LocalDate FIRST_DAY = LocalDate.of(2026, 8, 3);

  /** Three days of AAPL, one day of SHORT, and a failure for anything else. */
  private static class FakeHistory implements PriceHistoryDataAccessInterface {
    final List<String> requested = new ArrayList<>();

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      requested.add(symbol);
      if (symbol.equals("AAPL")) {
        return new PriceHistory("AAPL", List.of(day(0, 170.25), day(1, 172.00), day(2, 175.50)));
      }
      if (symbol.equals("SHORT")) {
        return new PriceHistory("SHORT", List.of(day(0, 10)));
      }
      throw new StockDataUnavailableException("No prices found for " + symbol);
    }

    private static PricePoint day(int offset, double close) {
      return new PricePoint(FIRST_DAY.plusDays(offset), close, close, close, close, 1000);
    }
  }

  /** Remembers what the interactor reported. */
  private static class RecordingPresenter implements SetPriceTargetOutputBoundary {
    SetPriceTargetOutputData success;
    String error;

    @Override
    public void prepareSuccessView(SetPriceTargetOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }

  private FakeHistory history;
  private InMemoryPriceSimulationDataAccessObject simulations;
  private RecordingPresenter presenter;
  private SetPriceTargetInteractor interactor;

  @BeforeEach
  void setUp() {
    history = new FakeHistory();
    simulations = new InMemoryPriceSimulationDataAccessObject();
    presenter = new RecordingPresenter();
    interactor = new SetPriceTargetInteractor(history, simulations, presenter);
  }

  private void set(String symbol, double target, AlertCondition condition) {
    interactor.execute(new SetPriceTargetInputData(symbol, target, condition));
  }

  @Test
  void validTargetStartsReplayOnFirstDay() {
    set("AAPL", 180, AlertCondition.FROM_BELOW);

    assertNull(presenter.error);
    SetPriceTargetOutputData out = presenter.success;
    assertEquals("AAPL", out.getSymbol());
    assertEquals(180, out.getTargetPrice());
    assertEquals(AlertCondition.FROM_BELOW, out.getCondition());
    assertEquals(FIRST_DAY, out.getStartDate());
    assertEquals(170.25, out.getStartClose());
    assertEquals(3, out.getTotalDays());

    PriceSimulation saved = simulations.get();
    assertEquals(180, saved.getTarget().getTargetPrice());
    assertEquals(1, saved.getDayNumber());
    assertEquals(SimulationStatus.RUNNING, saved.getStatus());
  }

  @Test
  void symbolIsTrimmedAndUpperCased() {
    set("  aapl ", 165.5, AlertCondition.FROM_ABOVE);

    assertEquals(List.of("AAPL"), history.requested);
    assertEquals("AAPL", presenter.success.getSymbol());
    assertEquals(165.5, presenter.success.getTargetPrice());
  }

  @Test
  void emptySymbolFailsWithoutFetching() {
    set("  ", 180, AlertCondition.FROM_BELOW);

    assertEquals(SetPriceTargetInteractor.MISSING_SYMBOL, presenter.error);
    assertEquals(List.of(), history.requested);
    assertNull(simulations.get());
  }

  @Test
  void nonPositiveAndNonNumberTargetsFail() {
    for (double target : new double[] {0, -5, Double.NaN, Double.POSITIVE_INFINITY}) {
      presenter.error = null;
      set("AAPL", target, AlertCondition.FROM_BELOW);
      assertEquals(SetPriceTargetInteractor.INVALID_TARGET, presenter.error, "target " + target);
    }
    assertNull(presenter.success);
    assertNull(simulations.get());
  }

  @Test
  void missingDirectionFails() {
    set("AAPL", 180, null);

    assertEquals(SetPriceTargetInteractor.MISSING_CONDITION, presenter.error);
    assertNull(simulations.get());
  }

  @Test
  void unavailableHistoryShowsItsMessage() {
    set("NOPE", 180, AlertCondition.FROM_BELOW);

    assertEquals("No prices found for NOPE", presenter.error);
    assertNull(simulations.get());
  }

  @Test
  void historyTooShortToReplayFails() {
    set("SHORT", 12, AlertCondition.FROM_BELOW);

    assertEquals("Not enough price history to replay SHORT.", presenter.error);
    assertNull(simulations.get());
  }

  @Test
  void newTargetReplacesEarlierReplay() {
    set("AAPL", 180, AlertCondition.FROM_BELOW);
    PriceSimulation first = simulations.get();

    set("AAPL", 160, AlertCondition.FROM_ABOVE);

    PriceSimulation second = simulations.get();
    assertNotSame(first, second);
    assertEquals(160, second.getTarget().getTargetPrice());
    assertEquals(AlertCondition.FROM_ABOVE, second.getTarget().getCondition());
  }

  @Test
  void failedTargetKeepsEarlierReplay() {
    set("AAPL", 180, AlertCondition.FROM_BELOW);
    PriceSimulation first = simulations.get();

    set("AAPL", -1, AlertCondition.FROM_BELOW);

    assertSame(first, simulations.get());
  }
}
