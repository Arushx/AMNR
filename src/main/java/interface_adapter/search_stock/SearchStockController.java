package interface_adapter.search_stock;

import java.time.Period;
import java.util.Map;
import use_case.search_stock.SearchStockInputBoundary;
import use_case.search_stock.SearchStockInputData;

/** Turns the user's search into input data and starts the Search Stock use case. */
public class SearchStockController {

  /**
   * How far back each range button reaches. "100D" is missing on purpose: the history holds the
   * last 100 trading days, so it means everything.
   */
  private static final Map<String, Period> RANGES =
      Map.of(
          "1D", Period.ofDays(1),
          "1W", Period.ofWeeks(1),
          "1M", Period.ofMonths(1),
          "3M", Period.ofMonths(3));

  private final SearchStockInputBoundary interactor;

  /**
   * Creates the controller.
   *
   * @param interactor the use case to start
   */
  public SearchStockController(SearchStockInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Searches for a stock and shows its default range, {@link SearchStockViewModel#DEFAULT_RANGE}.
   *
   * <p>This contacts the stock data API, so the view must call it off the Swing Event Dispatch
   * Thread (for example from a {@code SwingWorker}).
   *
   * @param query the text the user typed (a ticker or company name), or a chosen match's ticker
   */
  public void execute(String query) {
    execute(query, SearchStockViewModel.DEFAULT_RANGE);
  }

  /**
   * Searches for a stock and shows the chosen range of its prices. Also used when the user picks
   * one of the name matches (the view passes that match's ticker) or a new range for the stock
   * already shown. Like {@link #execute(String)}, call it off the Swing Event Dispatch Thread.
   *
   * @param query the text the user typed, or the ticker of the stock to show
   * @param rangeLabel one of {@link SearchStockViewModel#RANGE_LABELS}; "100D" shows everything
   */
  public void execute(String query, String rangeLabel) {
    interactor.execute(new SearchStockInputData(query, RANGES.get(rangeLabel)));
  }

  /**
   * Opens Pair Analysis with the shown stock as Stock A.
   *
   * @param symbol the ticker of the stock being shown
   */
  public void switchToPairAnalysis(String symbol) {
    interactor.switchToPairAnalysis(symbol);
  }
}
