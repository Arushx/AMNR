package interface_adapter.strategies;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.backtest.BacktestOutputBoundary;
import use_case.backtest.BacktestOutputData;
import use_case.backtest.BacktestUnknownSymbolOutputData;

/**
 * Turns the backtest output data into strings to display. Each outcome (a result, a message per
 * unknown symbol, or an error) is written into a copy of the current {@link StrategiesState},
 * which then replaces it in the view model.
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
    final StrategiesState state = new StrategiesState(viewModel.getState());
    state.setResultTitle(outputData.getStrategyName() + " · " + String.join(" vs ", stocks));
    state.setPeriodText(
        DATE_FORMAT.format(outputData.getStartDate()).toUpperCase(Locale.US)
            + " – "
            + DATE_FORMAT.format(outputData.getEndDate()).toUpperCase(Locale.US)
            + " · "
            + outputData.getTradingDays()
            + " trading days");
    state.setTotalReturnText(percent(outputData.getTotalReturn()));
    state.setBuyAndHoldText("Buy & hold " + percent(outputData.getBuyAndHoldReturn()));
    state.setVersusBuyAndHoldText(
        String.format(
            Locale.US,
            "%+.2f pts",
            (outputData.getTotalReturn() - outputData.getBuyAndHoldReturn()) * 100));
    state.setTradesText(Integer.toString(outputData.getTradeCount()));
    if (outputData.getTradeCount() == 0) {
      state.setWinRateText(StrategiesViewModel.NO_VALUE);
      state.setWinDetailText("No trades");
    } else {
      state.setWinRateText(String.format(Locale.US, "%.0f%%", outputData.getWinRate() * 100));
      state.setWinDetailText(
          outputData.getWinningTradeCount()
              + " of "
              + outputData.getTradeCount()
              + " trades in profit");
    }
    state.setStockErrors(List.of());
    state.setSuggestions(List.of(), List.of());
    state.setError(null);
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareUnknownSymbolView(BacktestUnknownSymbolOutputData outputData) {
    final List<String> errors = new ArrayList<>();
    final List<List<String>> labels = new ArrayList<>();
    final List<List<String>> symbols = new ArrayList<>();
    for (int i = 0; i < outputData.getSymbols().size(); i++) {
      final List<String> suggested = outputData.getSuggestedSymbols(i);
      if (outputData.isUnknown(i)) {
        final String error = "No stock with symbol \"" + outputData.getSymbols().get(i) + "\"";
        errors.add(suggested.isEmpty() ? error : error + ". Pick one from the list.");
      } else {
        errors.add("");
      }
      final List<String> fieldLabels = new ArrayList<>();
      for (int j = 0; j < suggested.size(); j++) {
        fieldLabels.add(suggested.get(j) + "  " + outputData.getSuggestedNames(i).get(j));
      }
      labels.add(fieldLabels);
      symbols.add(suggested);
    }
    final StrategiesState state = new StrategiesState(viewModel.getState());
    state.clearResult();
    state.setStockErrors(errors);
    state.setSuggestions(labels, symbols);
    state.setError(null);
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    final StrategiesState state = new StrategiesState(viewModel.getState());
    state.clearResult();
    state.setStockErrors(List.of());
    state.setSuggestions(List.of(), List.of());
    state.setError(errorMessage);
    viewModel.setState(state);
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
