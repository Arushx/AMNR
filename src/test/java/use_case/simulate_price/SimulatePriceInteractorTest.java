package use_case.simulate_price;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import data_access.InMemoryPriceSimulationDataAccessObject;
import entity.AlertCondition;
import entity.HitType;
import entity.PriceHistory;
import entity.PricePoint;
import entity.PriceTarget;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.PriceSimulation;
import use_case.SimulationStatus;

/** Unit tests with a real replay in the in-memory store and a fake presenter: no Swing, no timer. */
class SimulatePriceInteractorTest {

  private static final LocalDate FIRST_DAY = LocalDate.of(2026, 8, 3);

  /** Remembers every view the interactor sent, in order. */
  private static class RecordingPresenter implements SimulatePriceOutputBoundary {
    final List<String> calls = new ArrayList<>();
    SimulatePriceDayOutputData day;
    String error;

    @Override
    public void prepareDayView(SimulatePriceDayOutputData outputData) {
      calls.add("day");
      day = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      calls.add("fail");
      error = errorMessage;
    }
  }

  private InMemoryPriceSimulationDataAccessObject simulations;
  private RecordingPresenter presenter;
  private SimulatePriceInteractor interactor;

  @BeforeEach
  void setUp() {
    simulations = new InMemoryPriceSimulationDataAccessObject();
    presenter = new RecordingPresenter();
    interactor = new SimulatePriceInteractor(simulations, presenter);
  }

  /** Saves a replay where day i opens at the previous close and moves straight to closes[i]. */
  private void start(double target, double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    double previous = closes[0];
    for (int i = 0; i < closes.length; i++) {
      final double open = previous;
      final double close = closes[i];
      points.add(
          new PricePoint(
              FIRST_DAY.plusDays(i), open, Math.max(open, close), Math.min(open, close), close,
              1000));
      previous = close;
    }
    simulations.save(
        new PriceSimulation(
            new PriceHistory("AAPL", points),
            new PriceTarget("AAPL", target, AlertCondition.FROM_BELOW)));
  }

  private void send(SimulatePriceAction action) {
    presenter.calls.clear();
    interactor.execute(new SimulatePriceInputData(action));
  }

  @Test
  void withoutReplayFails() {
    send(SimulatePriceAction.ADVANCE);

    assertEquals(List.of("fail"), presenter.calls);
    assertEquals(SimulatePriceInteractor.NO_SIMULATION, presenter.error);
  }

  @Test
  void advanceShowsTheNextDay() {
    start(110, 100, 101, 102);

    send(SimulatePriceAction.ADVANCE);

    assertEquals(List.of("day"), presenter.calls);
    SimulatePriceDayOutputData day = presenter.day;
    assertEquals("AAPL", day.getSymbol());
    assertEquals(FIRST_DAY.plusDays(1), day.getDate());
    assertEquals(2, day.getDayNumber());
    assertEquals(3, day.getTotalDays());
    assertEquals(100, day.getOpen());
    assertEquals(101, day.getHigh());
    assertEquals(100, day.getLow());
    assertEquals(101, day.getClose());
    assertEquals(110, day.getTargetPrice());
    assertEquals(AlertCondition.FROM_BELOW, day.getCondition());
    assertFalse(day.isHit());
    assertNull(day.getHitType());
    assertEquals(SimulationStatus.RUNNING, day.getStatus());
    assertEquals(0, day.getHitCount());
  }

  @Test
  void crossingIsMarkedAsHitAndPauses() {
    start(110, 100, 105, 111, 112);
    send(SimulatePriceAction.ADVANCE);

    send(SimulatePriceAction.ADVANCE);

    assertEquals(List.of("day"), presenter.calls);
    assertTrue(presenter.day.isHit());
    assertEquals(FIRST_DAY.plusDays(2), presenter.day.getDate());
    assertEquals(SimulationStatus.PAUSED, presenter.day.getStatus());
    assertEquals(1, presenter.day.getHitCount());
  }

  @Test
  void crossingDuringTheDayIsIntraday() {
    start(110, 100, 105, 111, 112);
    send(SimulatePriceAction.ADVANCE);

    send(SimulatePriceAction.ADVANCE);

    assertEquals(HitType.INTRADAY, presenter.day.getHitType());
    assertEquals(105, presenter.day.getOpen());
  }

  @Test
  void openingPastTheTargetIsGap() {
    // Day 2 closes at 105; day 3 opens at 112, already past 110.
    final List<PricePoint> points =
        List.of(
            new PricePoint(FIRST_DAY, 100, 100, 100, 100, 1000),
            new PricePoint(FIRST_DAY.plusDays(1), 100, 105, 100, 105, 1000),
            new PricePoint(FIRST_DAY.plusDays(2), 112, 114, 111, 113, 1000),
            new PricePoint(FIRST_DAY.plusDays(3), 113, 114, 112, 113, 1000));
    simulations.save(
        new PriceSimulation(
            new PriceHistory("AAPL", points),
            new PriceTarget("AAPL", 110, AlertCondition.FROM_BELOW)));
    send(SimulatePriceAction.ADVANCE);

    send(SimulatePriceAction.ADVANCE);

    assertEquals(HitType.GAP, presenter.day.getHitType());
    assertEquals(112, presenter.day.getOpen());
  }

  @Test
  void hitIsOnlyMarkedOnTheDayItHappens() {
    start(110, 100, 105, 111, 112);
    send(SimulatePriceAction.ADVANCE);
    send(SimulatePriceAction.ADVANCE);

    send(SimulatePriceAction.ADVANCE);
    assertFalse(presenter.day.isHit(), "advance while paused");
    send(SimulatePriceAction.RESUME);
    assertFalse(presenter.day.isHit(), "resume");
    assertEquals(1, presenter.day.getHitCount());
  }

  @Test
  void advanceWhilePausedStaysOnTheSameDay() {
    start(110, 100, 101, 102);
    send(SimulatePriceAction.PAUSE);

    send(SimulatePriceAction.ADVANCE);

    assertEquals(List.of("day"), presenter.calls);
    assertEquals(1, presenter.day.getDayNumber());
    assertEquals(SimulationStatus.PAUSED, presenter.day.getStatus());
  }

  @Test
  void pauseThenResumeLetsTheReplayMoveAgain() {
    start(110, 100, 101, 102);

    send(SimulatePriceAction.PAUSE);
    assertEquals(SimulationStatus.PAUSED, presenter.day.getStatus());
    send(SimulatePriceAction.RESUME);
    assertEquals(SimulationStatus.RUNNING, presenter.day.getStatus());
    send(SimulatePriceAction.ADVANCE);

    assertEquals(2, presenter.day.getDayNumber());
  }

  @Test
  void actionsAfterTheLastDayChangeNothing() {
    start(110, 100, 101, 102);
    send(SimulatePriceAction.ADVANCE);
    send(SimulatePriceAction.ADVANCE);
    assertEquals(SimulationStatus.FINISHED, presenter.day.getStatus());

    for (SimulatePriceAction action : SimulatePriceAction.values()) {
      send(action);
      assertEquals(List.of("day"), presenter.calls, action.name());
      assertEquals(3, presenter.day.getDayNumber(), action.name());
      assertEquals(SimulationStatus.FINISHED, presenter.day.getStatus(), action.name());
    }
  }

  @Test
  void hitOnTheLastDayReportsFinished() {
    start(110, 100, 105, 111);
    send(SimulatePriceAction.ADVANCE);

    send(SimulatePriceAction.ADVANCE);

    assertTrue(presenter.day.isHit());
    assertEquals(SimulationStatus.FINISHED, presenter.day.getStatus());
  }

  @Test
  void replayKeepsItsPlaceBetweenCalls() {
    start(110, 100, 101, 102, 103);

    send(SimulatePriceAction.ADVANCE);
    send(SimulatePriceAction.ADVANCE);

    assertEquals(3, simulations.get().getDayNumber());
    assertEquals(3, presenter.day.getDayNumber());
  }
}
