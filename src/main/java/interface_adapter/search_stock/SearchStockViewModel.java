package interface_adapter.search_stock;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds the search view's current state and tells listening views when it changes (Observer).
 */
public class SearchStockViewModel {

  public static final String VIEW_NAME = "search stock";

  /**
   * The chart's range buttons, shortest first. The price history holds the last 100 trading days,
   * so "100D" is all of it.
   */
  public static final List<String> RANGE_LABELS = List.of("1D", "1W", "1M", "3M", "100D");
  /** The range shown after a new search. */
  public static final String DEFAULT_RANGE = "1M";

  // Search
  public static final String SEARCH_TOOLTIP =
      "Search by ticker, company name or description, e.g. AAPL, Coca-Cola or oil stocks";
  public static final String SEARCH_KEY_HINT = " ENTER ";
  public static final String SEARCHING_TEXT = "Searching…";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";
  /** Shown in the message line while there is no message, so the line keeps its height. */
  public static final String NO_MESSAGE = " ";

  // Stock detail
  public static final String DETAIL_EMPTY_TEXT =
      "Search for a stock by ticker or company name, or describe one, like \"biggest banks\".<br>"
          + "Its latest quote and price history appear here.";
  public static final String ADD_TO_WATCHLIST_LABEL = "★ ADD TO WATCHLIST";
  public static final String ADD_TO_WATCHLIST_TOOLTIP = "Arrives with the Watchlist use case";
  public static final String COMPARE_LABEL = "COMPARE IN RESEARCH";
  public static final String RANGE_CHANGE_CAPTION = "RANGE";
  public static final String HIGH_CAPTION = "HIGH";
  public static final String LOW_CAPTION = "LOW";
  public static final String CHART_EMPTY = "No prices in this range";

  // Watchlist sidebar, not built yet
  public static final String WATCHLIST_TITLE = "My watchlist";
  public static final String WATCHLIST_COUNT_TEXT = "0 STOCKS";
  public static final String WATCHLIST_EMPTY_TEXT =
      "Your saved stocks will<br>appear here once the<br>Watchlist use case is added.";

  // Explain movement panel, not built yet
  public static final String EXPLAIN_TITLE = "Why did it move?";
  public static final String EXPLAIN_EMPTY_TEXT =
      "News explanations for peaks and dips arrive<br>with the Explain Movement use case.";

  // Price alert panel, not built yet
  public static final String ALERT_TITLE = "Price alert";
  public static final String ALERT_ABOVE_CAPTION = "Rises above";
  public static final String ALERT_BELOW_CAPTION = "Falls below";
  public static final String ALERT_BUTTON_LABEL = "SET ALERT";
  public static final String ALERT_TOOLTIP = "Price alerts are coming soon";

  private final List<SearchStockViewModelListener> listeners = new ArrayList<>();
  private SearchStockState state = new SearchStockState();

  public SearchStockState getState() {
    return state;
  }

  public void setState(SearchStockState state) {
    this.state = state;
  }

  /**
   * Registers a view to be told about state changes.
   *
   * @param listener the view to notify
   */
  public void addListener(SearchStockViewModelListener listener) {
    listeners.add(listener);
  }

  /** Tells every listening view that the state changed, so it redraws. */
  public void notifyStateChanged() {
    for (SearchStockViewModelListener listener : listeners) {
      listener.stateChanged();
    }
  }
}
