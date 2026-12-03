package interface_adapter.strategies;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.backtest.BacktestOutputBoundary;
import use_case.backtest.BacktestOutputData;
import use_case.backtest.BacktestUnknownSymbolOutputData;

/**
 * Turns the backtest output data into strings to display and updates the view model with them.
 */
public class BacktestPresenter implements BacktestOutputBoundary {

  /** How dates are shown, e.g. "20 NOV 2026". */
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.US);

  private final StrategiesViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the display information goes
   */
  public BacktestPresenter(StrategiesViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(BacktestOutputData outputData) {
    final List<String> stocks = new ArrayList<>();
    for (int i = 0; i < outputData.getTickers().size(); i++) {
      stocks.add(describe(outputData.getTickers().get(i), outputData.getCompanyNames().get(i)));
    }
    viewModel.setResultTitle(outputData.getStrategyName() + " · " + String.join(" vs ", stocks));
    viewModel.setPeriodText(
        DATE_FORMAT.format(outputData.getStartDate()).toUpperCase(Locale.US)
            + " – "
            + DATE_FORMAT.format(outputData.getEndDate()).toUpperCase(Locale.US)
            + " · "
            + outputData.getTradingDays()
            + " trading days");
    viewModel.setTotalReturnText(percent(outputData.getTotalReturn()));
    viewModel.setBuyAndHoldText("Buy & hold " + percent(outputData.getBuyAndHoldReturn()));
    viewModel.setVersusBuyAndHoldText(
        String.format(
            Locale.US,
            "%+.2f pts",
            (outputData.getTotalReturn() - outputData.getBuyAndHoldReturn()) * 100));
    viewModel.setTradesText(Integer.toString(outputData.getTradeCount()));
    if (outputData.getTradeCount() == 0) {
      viewModel.setWinRateText(StrategiesViewModel.NO_VALUE);
      viewModel.setWinDetailText("No trades");
    } else {
      viewModel.setWinRateText(
          String.format(Locale.US, "%.0f%%", outputData.getWinRate() * 100));
      viewModel.setWinDetailText(
          outputData.getWinningTradeCount()
              + " of "
              + outputData.getTradeCount()
              + " trades in profit");
    }
    viewModel.setStockErrors(List.of());
    viewModel.setError(null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareUnknownSymbolView(BacktestUnknownSymbolOutputData outputData) {
    final List<String> errors = new ArrayList<>();
    for (int i = 0; i < outputData.getSymbols().size(); i++) {
      if (outputData.isUnknown(i)) {
        errors.add("No stock with symbol \"" + outputData.getSymbols().get(i) + "\"");
      } else {
        errors.add("");
      }
    }
    viewModel.clearResult();
    viewModel.setStockErrors(errors);
    viewModel.setError(null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    viewModel.clearResult();
    viewModel.setStockErrors(List.of());
    viewModel.setError(errorMessage);
    viewModel.firePropertyChanged();
  }

  /** Formats one stock as "KO (Coca-Cola Co)", or just "KO" if the name is unknown. */
  private static String describe(String ticker, String name) {
    if (name == null || name.isEmpty()) {
      return ticker;
    }
    return ticker + " (" + name + ")";
  }

  /** Formats a return as a signed percentage, e.g. 0.045 as "+4.50%". */
  private static String percent(double value) {
    return String.format(Locale.US, "%+.2f%%", value * 100);
  }
}
