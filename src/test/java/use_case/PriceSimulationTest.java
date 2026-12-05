package use_case;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import entity.AlertCondition;
import entity.PriceHistory;
import entity.PricePoint;
import entity.PriceTarget;
import entity.TargetHit;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PriceSimulationTest {

  private static final LocalDate FIRST_DAY = LocalDate.of(2026, 8, 3);

  /** Builds a history where day i opens at the previous close and moves straight to closes[i]. */
  private static PriceHistory history(double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    double previous = closes[0];
    for (int i = 0; i < closes.length; i++) {
      final double close = closes[i];
      final double open = previous;
      points.add(
          new PricePoint(
              FIRST_DAY.plusDays(i), open, Math.max(open, close), Math.min(open, close), close,
              1000));
      previous = close;
    }
    return new PriceHistory("AAPL", points);
  }

  private static PriceTarget fromBelow(double price) {
    return new PriceTarget("AAPL", price, AlertCondition.FROM_BELOW);
  }

  private static PriceTarget fromAbove(double price) {
    return new PriceTarget("AAPL", price, AlertCondition.FROM_ABOVE);
  }

  @Test
  void startsRunningOnTheFirstDay() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101, 102), fromBelow(110));

    assertEquals(SimulationStatus.RUNNING, simulation.getStatus());
    assertEquals(1, simulation.getDayNumber());
    assertEquals(3, simulation.getTotalDays());
    assertSame(simulation.getStartDay(), simulation.getCurrentDay());
    assertEquals(0, simulation.getHitCount());
  }

  @Test
  void advanceMovesOneDayWithoutHit() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101, 102), fromBelow(110));

    assertNull(simulation.advance());
    assertEquals(2, simulation.getDayNumber());
    assertEquals(FIRST_DAY.plusDays(1), simulation.getCurrentDay().getDate());
    assertEquals(SimulationStatus.RUNNING, simulation.getStatus());
  }

  @Test
  void hitPausesTheReplay() {
    PriceSimulation simulation = new PriceSimulation(history(100, 105, 111, 112), fromBelow(110));

    assertNull(simulation.advance());
    TargetHit hit = simulation.advance();

    assertNotNull(hit);
    assertEquals(FIRST_DAY.plusDays(2), hit.getDate());
    assertEquals(SimulationStatus.PAUSED, simulation.getStatus());
    assertEquals(1, simulation.getHitCount());
  }

  @Test
  void advanceWhilePausedIsRejected() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101, 102), fromBelow(110));
    simulation.pause();

    assertThrows(IllegalStateException.class, simulation::advance);
    assertEquals(1, simulation.getDayNumber());
  }

  @Test
  void resumeContinuesAfterPause() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101, 102), fromBelow(110));
    simulation.pause();
    simulation.resume();

    simulation.advance();

    assertEquals(2, simulation.getDayNumber());
  }

  @Test
  void staysAboveTargetWithoutAlertingAgain() {
    PriceSimulation simulation =
        new PriceSimulation(history(100, 111, 115, 113, 114), fromBelow(110));

    assertNotNull(simulation.advance());
    simulation.resume();
    assertNull(simulation.advance());
    assertNull(simulation.advance());

    assertEquals(1, simulation.getHitCount());
  }

  @Test
  void alertsAgainAfterClosingBackBelowTarget() {
    PriceSimulation simulation =
        new PriceSimulation(history(100, 111, 105, 112, 113), fromBelow(110));

    assertNotNull(simulation.advance());
    simulation.resume();
    assertNull(simulation.advance());
    assertNotNull(simulation.advance());

    assertEquals(2, simulation.getHitCount());
  }

  @Test
  void finishesAfterTheLastDay() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101, 102), fromBelow(110));

    simulation.advance();
    simulation.advance();

    assertEquals(SimulationStatus.FINISHED, simulation.getStatus());
    assertEquals(3, simulation.getDayNumber());
    assertThrows(IllegalStateException.class, simulation::advance);
  }

  @Test
  void hitOnTheLastDayFinishesInsteadOfPausing() {
    PriceSimulation simulation = new PriceSimulation(history(100, 105, 111), fromBelow(110));

    simulation.advance();
    assertNotNull(simulation.advance());

    assertEquals(SimulationStatus.FINISHED, simulation.getStatus());
    assertEquals(1, simulation.getHitCount());
  }

  @Test
  void pauseAndResumeAreRejectedWhenFinished() {
    PriceSimulation simulation = new PriceSimulation(history(100, 101), fromBelow(110));
    simulation.advance();

    assertThrows(IllegalStateException.class, simulation::pause);
    assertThrows(IllegalStateException.class, simulation::resume);
  }

  @Test
  void historyWithFewerThanTwoDaysIsRejected() {
    assertThrows(
        IllegalArgumentException.class, () -> new PriceSimulation(history(100), fromBelow(110)));
  }

  @Test
  void fromAboveAlertsWhenPriceFallsToTarget() {
    PriceSimulation simulation = new PriceSimulation(history(100, 95, 89, 92), fromAbove(90));

    assertNull(simulation.advance());
    TargetHit hit = simulation.advance();

    assertNotNull(hit);
    assertEquals(SimulationStatus.PAUSED, simulation.getStatus());
  }

  @Test
  void targetAlreadyPassedAtStartWaitsForPriceToComeBack() {
    // From below at 110, but day 1 already closed at 120: no alert until it drops under 110.
    PriceSimulation simulation =
        new PriceSimulation(history(120, 115, 108, 111, 112), fromBelow(110));

    assertNull(simulation.advance());
    assertNull(simulation.advance());
    assertNotNull(simulation.advance());
  }
}
