package interface_adapter.price_alert;

import entity.AlertCondition;
import use_case.set_price_target.SetPriceTargetOutputBoundary;
import use_case.set_price_target.SetPriceTargetOutputData;

/** Shows the new target and puts the replay on its starting day. */
public class SetPriceTargetPresenter implements SetPriceTargetOutputBoundary {

  private final PriceAlertViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the formatted result goes
   */
  public SetPriceTargetPresenter(PriceAlertViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(SetPriceTargetOutputData outputData) {
    final PriceAlertState state = new PriceAlertState();
    state.setSymbol(outputData.getSymbol());
    state.setTargetText(
        targetText(outputData.getSymbol(), outputData.getCondition(), outputData.getTargetPrice()));
    state.setDayText(PriceAlertFormat.dayText(1, outputData.getTotalDays()));
    state.setDateText(PriceAlertFormat.date(outputData.getStartDate()));
    state.setChartDateText(PriceAlertFormat.chartDate(outputData.getStartDate()));
    state.setCloseText(PriceAlertFormat.money(outputData.getStartClose()));
    state.setStatusText(PriceAlertFormat.RUNNING);
    state.setHitCountText(PriceAlertFormat.hitCountText(0));
    state.setReady(true);
    state.setRunning(true);

    viewModel.setState(state);
    viewModel.notifyStateChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    final PriceAlertState state = viewModel.getState();
    state.setError(errorMessage);
    state.setNotification(null);
    viewModel.notifyStateChanged();
  }

  static String targetText(String symbol, AlertCondition condition, double target) {
    final String verb = condition == AlertCondition.FROM_BELOW ? "rises" : "falls";
    return "Alert when " + symbol + " " + verb + " to " + PriceAlertFormat.money(target);
  }
}
