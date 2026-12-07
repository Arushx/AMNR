package interface_adapter.price_alert;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.AlertCondition;
import entity.HitType;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import use_case.SimulationStatus;
import use_case.set_price_target.SetPriceTargetOutputData;
import use_case.simulate_price.SimulatePriceDayOutputData;

/** Checks how both presenters format the replay into the shared view model. */
class PriceAlertPresenterTest {

  private static final LocalDate START = LocalDate.of(2026, 8, 3);
  private static final LocalDate HIT_DAY = LocalDate.of(2026, 8, 5);

  private final PriceAlertViewModel viewModel = new PriceAlertViewModel();
  private final SetPriceTargetPresenter targetPresenter = new SetPriceTargetPresenter(viewModel);
  private final SimulatePricePresenter simulatePresenter = new SimulatePricePresenter(viewModel);
  private int notifications;

  PriceAlertPresenterTest() {
    viewModel.addPropertyChangeListener(event -> notifications++);
  }

  private void setTarget(AlertCondition condition, double target) {
    targetPresenter.prepareSuccessView(
        new SetPriceTargetOutputData("AAPL", target, condition, START, 1234.5, 100));
  }

  private static SimulatePriceDayOutputData day(
      AlertCondition condition, HitType hitType, SimulationStatus status, int hitCount) {
    return new SimulatePriceDayOutputData(
        "AAPL", HIT_DAY, 3, 100, 112, 115, 104, 113, 110, condition, hitType, status, hitCount);
  }

  @Test
  void settingTargetShowsStartingDayAndRuns() {
    setTarget(AlertCondition.FROM_BELOW, 110);

    PriceAlertState state = viewModel.getState();
    assertEquals("AAPL", state.getSymbol());
    assertEquals("Alert when AAPL rises to $110.00", state.getTargetText());
    assertEquals("Day 1 of 100", state.getDayText());
    assertEquals("Aug 3, 2026", state.getDateText());
    assertEquals("03 AUG 2026", state.getChartDateText());
    assertEquals("$1,234.50", state.getCloseText());
    assertEquals("", state.getRangeText());
    assertEquals("Running", state.getStatusText());
    assertEquals("0 hits", state.getHitCountText());
    assertTrue(state.isReady());
    assertTrue(state.isRunning());
    assertNull(state.getNotification());
    assertNull(state.getError());
    assertEquals(1, notifications);
  }

  @Test
  void fallingTargetSaysFalls() {
    setTarget(AlertCondition.FROM_ABOVE, 90);

    assertEquals("Alert when AAPL falls to $90.00", viewModel.getState().getTargetText());
  }

  @Test
  void settingTargetFailureKeepsReplayAndShowsError() {
    setTarget(AlertCondition.FROM_BELOW, 110);

    targetPresenter.prepareFailView("Enter a positive target price.");

    PriceAlertState state = viewModel.getState();
    assertEquals("Enter a positive target price.", state.getError());
    assertEquals("Alert when AAPL rises to $110.00", state.getTargetText());
    assertEquals(2, notifications);
  }

  @Test
  void ordinaryDayUpdatesPricesWithoutNotification() {
    setTarget(AlertCondition.FROM_BELOW, 110);

    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, null, SimulationStatus.RUNNING, 0));

    PriceAlertState state = viewModel.getState();
    assertEquals("Day 3 of 100", state.getDayText());
    assertEquals("Aug 5, 2026", state.getDateText());
    assertEquals("05 AUG 2026", state.getChartDateText());
    assertEquals("$113.00", state.getCloseText());
    assertEquals("Open $112.00  High $115.00  Low $104.00", state.getRangeText());
    assertEquals("Running", state.getStatusText());
    assertTrue(state.isRunning());
    assertNull(state.getNotification());
    assertEquals("Alert when AAPL rises to $110.00", state.getTargetText());
    assertEquals(2, notifications);
  }

  @Test
  void intradayHitRisingNotifiesAndStopsRunning() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, HitType.INTRADAY, SimulationStatus.PAUSED, 1));

    PriceAlertState state = viewModel.getState();
    assertEquals("AAPL rose to your target of $110.00 on Aug 5, 2026.", state.getNotification());
    assertEquals("Paused", state.getStatusText());
    assertEquals("1 hit", state.getHitCountText());
    assertFalse(state.isRunning());
    assertFalse(state.isFinished());
  }

  @Test
  void intradayHitFallingSaysFell() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_ABOVE, HitType.INTRADAY, SimulationStatus.PAUSED, 1));

    assertEquals(
        "AAPL fell to your target of $110.00 on Aug 5, 2026.",
        viewModel.getState().getNotification());
  }

  @Test
  void gapHitSaysItOpenedPastTheTarget() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, HitType.GAP, SimulationStatus.PAUSED, 1));

    assertEquals(
        "AAPL opened at $112.00 on Aug 5, 2026, already above your target of $110.00.",
        viewModel.getState().getNotification());
  }

  @Test
  void gapHitFallingSaysBelow() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_ABOVE, HitType.GAP, SimulationStatus.PAUSED, 1));

    assertTrue(viewModel.getState().getNotification().contains("already below"));
  }

  @Test
  void notificationClearsOnTheNextDay() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, HitType.INTRADAY, SimulationStatus.PAUSED, 1));

    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, null, SimulationStatus.RUNNING, 1));

    assertNull(viewModel.getState().getNotification());
  }

  @Test
  void finishedStopsRunning() {
    simulatePresenter.prepareDayView(
        day(AlertCondition.FROM_BELOW, null, SimulationStatus.FINISHED, 2));

    PriceAlertState state = viewModel.getState();
    assertEquals("Finished", state.getStatusText());
    assertEquals("2 hits", state.getHitCountText());
    assertFalse(state.isRunning());
    assertTrue(state.isFinished());
  }

  @Test
  void simulateFailureShowsErrorAndStopsRunning() {
    simulatePresenter.prepareFailView("Set a price target first.");

    PriceAlertState state = viewModel.getState();
    assertEquals("Set a price target first.", state.getError());
    assertFalse(state.isRunning());
    assertEquals(1, notifications);
  }
}
