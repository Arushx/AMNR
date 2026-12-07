package interface_adapter.price_alert;

import entity.AlertCondition;
import entity.HitType;
import use_case.SimulationStatus;
import use_case.simulate_price.SimulatePriceDayOutputData;
import use_case.simulate_price.SimulatePriceOutputBoundary;

/** Shows the day the replay is on, and the notification when that day hit the target. */
public class SimulatePricePresenter implements SimulatePriceOutputBoundary {

  private final PriceAlertViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the formatted result goes
   */
  public SimulatePricePresenter(PriceAlertViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareDayView(SimulatePriceDayOutputData outputData) {
    final PriceAlertState state = viewModel.getState();
    state.setDayText(
        PriceAlertFormat.dayText(outputData.getDayNumber(), outputData.getTotalDays()));
    state.setDateText(PriceAlertFormat.date(outputData.getDate()));
    state.setChartDateText(PriceAlertFormat.chartDate(outputData.getDate()));
    state.setCloseText(PriceAlertFormat.money(outputData.getClose()));
    state.setRangeText(
        "Open "
            + PriceAlertFormat.money(outputData.getOpen())
            + "  High "
            + PriceAlertFormat.money(outputData.getHigh())
            + "  Low "
            + PriceAlertFormat.money(outputData.getLow()));
    state.setStatusText(statusText(outputData.getStatus()));
    state.setHitCountText(PriceAlertFormat.hitCountText(outputData.getHitCount()));
    state.setRunning(outputData.getStatus() == SimulationStatus.RUNNING);
    state.setFinished(outputData.getStatus() == SimulationStatus.FINISHED);
    state.setNotification(outputData.isHit() ? notification(outputData) : null);
    state.setError(null);
    viewModel.firePropertyChange();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    final PriceAlertState state = viewModel.getState();
    state.setError(errorMessage);
    state.setNotification(null);
    state.setRunning(false);
    viewModel.firePropertyChange();
  }

  /**
   * Writes the hit message, e.g. "AAPL rose to your target of $110.00 on Aug 5, 2026." or, for a
   * gap, "AAPL opened at $112.00 on Aug 5, 2026, already above your target of $110.00."
   */
  static String notification(SimulatePriceDayOutputData day) {
    final boolean rising = day.getCondition() == AlertCondition.FROM_BELOW;
    final String symbol = day.getSymbol();
    final String date = PriceAlertFormat.date(day.getDate());
    final String target = PriceAlertFormat.money(day.getTargetPrice());
    if (day.getHitType() == HitType.GAP) {
      return symbol
          + " opened at "
          + PriceAlertFormat.money(day.getOpen())
          + " on "
          + date
          + ", already "
          + (rising ? "above" : "below")
          + " your target of "
          + target
          + ".";
    }
    return symbol + " " + (rising ? "rose" : "fell") + " to your target of " + target + " on "
        + date + ".";
  }

  private static String statusText(SimulationStatus status) {
    switch (status) {
      case PAUSED:
        return PriceAlertFormat.PAUSED;
      case FINISHED:
        return PriceAlertFormat.FINISHED;
      default:
        return PriceAlertFormat.RUNNING;
    }
  }
}
