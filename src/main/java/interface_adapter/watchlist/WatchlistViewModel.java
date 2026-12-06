package interface_adapter.watchlist;

import interface_adapter.ViewModel;
import java.util.List;

/** What the watchlist view shows: whose list it is, the saved symbols, and the last outcome. */
public class WatchlistViewModel extends ViewModel {

  public static final String VIEW_NAME = "watchlist";

  // Sidebar
  public static final String TITLE = "My watchlist";
  public static final String EMPTY_TEXT =
      "No saved stocks yet.<br>Search for one and press<br>★ ADD TO WATCHLIST.";
  public static final String REMOVE_LABEL = "✕";
  public static final String REMOVE_TOOLTIP = "Remove from watchlist";
  public static final String OPEN_TOOLTIP = "Show this stock";
  public static final String SIGNED_IN_PREFIX = "Signed in as ";
  public static final String LOGOUT_LABEL = "LOG OUT";
  /** Shown in the message line while there is no message, so the line keeps its height. */
  public static final String NO_MESSAGE = " ";

  // Button on the stock detail card
  public static final String ADD_LABEL = "★ ADD TO WATCHLIST";
  public static final String REMOVE_FROM_LABEL = "☆ REMOVE FROM WATCHLIST";
  public static final String ADD_TOOLTIP = "Save this stock to your watchlist";
  public static final String REMOVE_FROM_TOOLTIP = "Remove this stock from your watchlist";

  private String username = "";
  private List<String> symbols = List.of();
  private String message;
  private String error;

  /** Creates the view model with nothing loaded. */
  public WatchlistViewModel() {
    super(VIEW_NAME);
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  /**
   * Returns the saved symbols.
   *
   * @return the symbols in the order they were added; unmodifiable
   */
  public List<String> getSymbols() {
    return symbols;
  }

  /**
   * Replaces the displayed symbols with a copy of the given list.
   *
   * @param symbols the saved symbols, in the order they were added
   */
  public void setSymbols(List<String> symbols) {
    this.symbols = List.copyOf(symbols);
  }

  /**
   * Returns the sidebar's count, e.g. "3 STOCKS".
   *
   * @return the count text, singular for one stock
   */
  public String getCountText() {
    return symbols.size() + (symbols.size() == 1 ? " STOCK" : " STOCKS");
  }

  /**
   * Returns what just changed.
   *
   * @return e.g. "Added AAPL", or null for none
   */
  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  /**
   * Returns the message to show.
   *
   * @return the error, or null for none
   */
  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }
}
