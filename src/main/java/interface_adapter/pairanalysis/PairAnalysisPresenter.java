package interface_adapter.pairanalysis;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import use_case.pairanalysis.PairAnalysisOutputBoundary;
import use_case.pairanalysis.PairAnalysisOutputData;
import use_case.pairanalysis.PairAnalysisUnknownSymbolOutputData;

/**
 * Turns the pair analysis output data into strings to display and updates the view model with
 * them.
 */
public class PairAnalysisPresenter implements PairAnalysisOutputBoundary {

  /** How the charts show dates under their x axis, e.g. "20 NOV 2026". */
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.US);

  private final PairAnalysisViewModel viewModel;

  /**
   * Creates the presenter.
   *
   * @param viewModel where the display information goes
   */
  public PairAnalysisPresenter(PairAnalysisViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(PairAnalysisOutputData outputData) {
    viewModel.setPairText(
        describe(outputData.getFirstTicker(), outputData.getFirstName())
            + " & "
            + describe(outputData.getSecondTicker(), outputData.getSecondName()));
    viewModel.setCorrelationText(String.format(Locale.US, "%.4f", outputData.getCorrelation()));
    viewModel.setDetailText(
        "Based on "
            + outputData.getSharedReturnCount()
            + " daily returns on trading days both stocks share");
    final String first = outputData.getFirstTicker();
    final String second = outputData.getSecondTicker();
    viewModel.setChartLabels(
        "━ " + first, "┅ " + second, "→ " + first + " return    ↑ " + second + " return");
    final List<String> dateLabels = new ArrayList<>();
    for (LocalDate date : outputData.getSharedDates()) {
      dateLabels.add(DATE_FORMAT.format(date).toUpperCase(Locale.US));
    }
    viewModel.setCharts(
        dateLabels,
        outputData.getFirstNormalized(),
        outputData.getSecondNormalized(),
        outputData.getSpreadScores(),
        outputData.getFirstReturns(),
        outputData.getSecondReturns());
    viewModel.setFirstSuggestions(List.of(), List.of());
    viewModel.setSecondSuggestions(List.of(), List.of());
    viewModel.setError(null);
    viewModel.setFirstSymbolError(null);
    viewModel.setSecondSymbolError(null);
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareUnknownSymbolView(PairAnalysisUnknownSymbolOutputData outputData) {
    clearResult();
    viewModel.setError(null);
    viewModel.setFirstSymbolError(
        outputData.isFirstUnknown()
            ? unknownSymbolMessage(
                outputData.getFirstSymbol(), !outputData.getFirstSuggestedSymbols().isEmpty())
            : null);
    viewModel.setSecondSymbolError(
        outputData.isSecondUnknown()
            ? unknownSymbolMessage(
                outputData.getSecondSymbol(), !outputData.getSecondSuggestedSymbols().isEmpty())
            : null);
    viewModel.setFirstSuggestions(
        labels(outputData.getFirstSuggestedSymbols(), outputData.getFirstSuggestedNames()),
        outputData.getFirstSuggestedSymbols());
    viewModel.setSecondSuggestions(
        labels(outputData.getSecondSuggestedSymbols(), outputData.getSecondSuggestedNames()),
        outputData.getSecondSuggestedSymbols());
    viewModel.firePropertyChanged();
  }

  @Override
  public void prepareFailView(String errorMessage) {
    clearResult();
    viewModel.setError(errorMessage);
    viewModel.setFirstSymbolError(null);
    viewModel.setSecondSymbolError(null);
    viewModel.firePropertyChanged();
  }

  /** Clears the previous result so it isn't mistaken for the answer to a request that failed. */
  private void clearResult() {
    viewModel.setFirstSuggestions(List.of(), List.of());
    viewModel.setSecondSuggestions(List.of(), List.of());
    viewModel.setPairText("");
    viewModel.setCorrelationText("");
    viewModel.setDetailText("");
    viewModel.setChartLabels("", "", "");
    viewModel.setCharts(List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
  }

  /** Formats one stock as "KO (Coca-Cola Co)", or just "KO" if the name is unknown. */
  private static String describe(String ticker, String name) {
    if (name == null || name.isEmpty()) {
      return ticker;
    }
    return ticker + " (" + name + ")";
  }

  private static String unknownSymbolMessage(String symbol, boolean hasSuggestions) {
    final String message = "No stock with symbol \"" + symbol + "\"";
    return hasSuggestions ? message + ". Pick one from the list." : message;
  }

  /** Formats each suggestion as "KO  Coca-Cola Co". */
  private static List<String> labels(List<String> symbols, List<String> names) {
    final List<String> labels = new ArrayList<>();
    for (int i = 0; i < symbols.size(); i++) {
      labels.add(symbols.get(i) + "  " + names.get(i));
    }
    return labels;
  }
}
