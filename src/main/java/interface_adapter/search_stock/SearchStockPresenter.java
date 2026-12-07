package interface_adapter.search_stock;

import interface_adapter.ViewManagerModel;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.search_stock.SearchStockMatchesOutputData;
import use_case.search_stock.SearchStockOutputBoundary;
import use_case.search_stock.SearchStockOutputData;

/**
 * Formats the search result for display and puts it in the view model. When the user wants to
 * compare the shown stock, it fills Pair Analysis's Stock A and switches to that view.
 */
public class SearchStockPresenter implements SearchStockOutputBoundary {

  private static final DateTimeFormatter AS_OF_FORMAT =
      DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);
  /** How the chart shows dates under its x axis, e.g. "20 NOV 2026". */
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.US);

  /** Shown for the range stats when the range has fewer than two days. */
  private static final String NO_VALUE = "—";

  private final SearchStockViewModel viewModel;
  private final ViewManagerModel viewManagerModel;
  private final PairAnalysisViewModel pairAnalysisViewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the formatted result goes
   * @param viewManagerModel switches the active view
   * @param pairAnalysisViewModel what the pair analysis view shows
   */
  public SearchStockPresenter(
      SearchStockViewModel viewModel,
      ViewManagerModel viewManagerModel,
      PairAnalysisViewModel pairAnalysisViewModel) {
    this.viewModel = viewModel;
    this.viewManagerModel = viewManagerModel;
    this.pairAnalysisViewModel = pairAnalysisViewModel;
  }

  @Override
  public void prepareSuccessView(SearchStockOutputData outputData) {
    final SearchStockState state = new SearchStockState();
    state.setSymbol(outputData.getSymbol());
    state.setPriceText(String.format(Locale.US, "$%,.2f", outputData.getPrice()));
    state.setChangeText(
        String.format(
            Locale.US,
            "%+.2f (%+.2f%%)",
            outputData.getChange(),
            outputData.getChangePercent()));
    state.setAsOfText("As of " + AS_OF_FORMAT.format(outputData.getLatestTradingDay()));
    state.setUp(outputData.getChange() >= 0);
    final List<String> dateLabels = new ArrayList<>();
    for (LocalDate date : outputData.getDates()) {
      dateLabels.add(DATE_FORMAT.format(date).toUpperCase(Locale.US));
    }
    state.setChartDateLabels(dateLabels);
    state.setChartCloses(new ArrayList<>(outputData.getCloses()));
    if (outputData.hasRangeStats()) {
      state.setRangeChangeText(
          String.format(Locale.US, "%+.2f%%", outputData.getRangeChangePercent()));
      state.setHighText(String.format(Locale.US, "$%,.2f", outputData.getRangeHigh()));
      state.setLowText(String.format(Locale.US, "$%,.2f", outputData.getRangeLow()));
      state.setRangeUp(outputData.getRangeChangePercent() >= 0);
    } else {
      state.setRangeChangeText(NO_VALUE);
      state.setHighText(NO_VALUE);
      state.setLowText(NO_VALUE);
      state.setRangeUp(true);
    }
    state.setError(null);

    viewModel.setState(state);
    viewModel.notifyStateChanged();
  }

  @Override
  public void prepareMatchesView(SearchStockMatchesOutputData outputData) {
    final List<String> labels = new ArrayList<>();
    for (int i = 0; i < outputData.getSymbols().size(); i++) {
      String label = outputData.getSymbols().get(i) + "  " + outputData.getNames().get(i);
      if (!outputData.getExchanges().get(i).isEmpty()) {
        label += "  (" + outputData.getExchanges().get(i) + ")";
      }
      labels.add(label);
    }
    final SearchStockState state = new SearchStockState();
    state.setMatchLabels(labels);
    state.setMatchSymbols(new ArrayList<>(outputData.getSymbols()));
    state.setError(null);

    viewModel.setState(state);
    viewModel.notifyStateChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    final SearchStockState state = viewModel.getState();
    state.setError(errorMessage);
    viewModel.notifyStateChanged();
  }

  @Override
  public void switchToPairAnalysisView(String symbol) {
    pairAnalysisViewModel.setFirstTicker(symbol);
    pairAnalysisViewModel.fireFirstTickerChanged();

    viewManagerModel.setActiveView(PairAnalysisViewModel.VIEW_NAME);
    viewManagerModel.firePropertyChange();
  }
}
