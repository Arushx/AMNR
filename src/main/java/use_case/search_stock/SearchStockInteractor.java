package use_case.search_stock;

import entity.PriceHistory;
import entity.PriceMovement;
import entity.PricePoint;
import entity.Quote;
import entity.StockDirectory;
import entity.StockListing;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import use_case.PriceHistoryDataAccessInterface;
import use_case.QuoteDataAccessInterface;
import use_case.RelatedStockFinder;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;

/**
 * The Search Stock use case: find a stock by ticker or company name and show its latest quote and
 * recent price history.
 *
 * <ul>
 *   <li>A known ticker ("AAPL") goes straight to its quote and history.
 *   <li>Anything else ("apple") is searched as a company name, and the top matches are shown for
 *       the user to pick from. Picking one searches again with its ticker.
 *   <li>A sentence that matches no company name ("best selling oil stocks") is passed to a
 *       {@link RelatedStockFinder} (semantic search), and its results are offered the same way.
 * </ul>
 *
 * <p>When the input data has a range, such as one month, only the prices from that far back
 * before the latest price, plus the close just before them, are returned, with the range's
 * change, high and low. Changing the range runs the use case again with the same ticker.
 *
 * <p>It only knows the data access interfaces, never where the data comes from.
 */
public class SearchStockInteractor implements SearchStockInputBoundary {

  /** How many company-name matches to offer. */
  static final int MAX_MATCHES = 5;

  /** Letters, digits, '.' or '-', 1 to 10 characters (e.g. "AAPL", "BRK.B", "RDS-A"). */
  private static final String TICKER_PATTERN = "[A-Z0-9.\\-]{1,10}";

  private final StockListingDataAccessInterface listingDataAccess;
  private final QuoteDataAccessInterface quoteDataAccess;
  private final PriceHistoryDataAccessInterface historyDataAccess;
  private final SearchStockOutputBoundary presenter;
  private final RelatedStockFinder relatedStockFinder;

  /**
   * Creates the interactor without related-stock suggestions.
   *
   * @param listingDataAccess provides the list of every stock, for ticker and name lookup
   * @param quoteDataAccess provides the latest quote
   * @param historyDataAccess provides the daily price history
   * @param presenter receives the result
   */
  public SearchStockInteractor(
      StockListingDataAccessInterface listingDataAccess,
      QuoteDataAccessInterface quoteDataAccess,
      PriceHistoryDataAccessInterface historyDataAccess,
      SearchStockOutputBoundary presenter) {
    this(listingDataAccess, quoteDataAccess, historyDataAccess, presenter, null);
  }

  /**
   * Creates the interactor.
   *
   * @param listingDataAccess provides the list of every stock, for ticker and name lookup
   * @param quoteDataAccess provides the latest quote
   * @param historyDataAccess provides the daily price history
   * @param presenter receives the result
   * @param relatedStockFinder suggests stocks for sentences that match no name; may be null
   */
  public SearchStockInteractor(
      StockListingDataAccessInterface listingDataAccess,
      QuoteDataAccessInterface quoteDataAccess,
      PriceHistoryDataAccessInterface historyDataAccess,
      SearchStockOutputBoundary presenter,
      RelatedStockFinder relatedStockFinder) {
    this.listingDataAccess = listingDataAccess;
    this.quoteDataAccess = quoteDataAccess;
    this.historyDataAccess = historyDataAccess;
    this.presenter = presenter;
    this.relatedStockFinder = relatedStockFinder;
  }

  @Override
  public void execute(SearchStockInputData inputData) {
    final String query = inputData.getQuery() == null ? "" : inputData.getQuery().trim();
    if (query.isEmpty()) {
      presenter.prepareFailView("Please enter a ticker symbol or company name.");
      return;
    }
    final Period range = inputData.getRange();
    final String upper = query.toUpperCase();
    final boolean looksLikeTicker = upper.matches(TICKER_PATTERN);

    final StockDirectory directory;
    try {
      directory = new StockDirectory(listingDataAccess.getListings());
    } catch (StockDataUnavailableException e) {
      // Without the stock list we can still try a ticker directly, but not a name search.
      if (looksLikeTicker) {
        showStock(upper, range);
      } else {
        presenter.prepareFailView(e.getMessage());
      }
      return;
    }

    if (looksLikeTicker && directory.findBySymbol(upper) != null) {
      showStock(upper, range);
      return;
    }

    final List<StockListing> matches = directory.searchByName(query, MAX_MATCHES);
    if (!matches.isEmpty()) {
      showMatches(query, matches);
    } else if (looksLikeTicker) {
      // Not in our US list and no name matches: it may still be a valid ticker elsewhere.
      showStock(upper, range);
    } else {
      showRelatedOrFail(query);
    }
  }

  /** Offers stocks related to a sentence, or reports that nothing matched. */
  private void showRelatedOrFail(String query) {
    final String noMatch = "No stocks match \"" + query + "\".";
    if (relatedStockFinder == null) {
      presenter.prepareFailView(noMatch);
      return;
    }
    final List<StockListing> related;
    try {
      related = relatedStockFinder.findRelated(query, MAX_MATCHES);
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(noMatch);
      return;
    }
    if (related.isEmpty()) {
      presenter.prepareFailView(noMatch);
    } else {
      showMatches(query, related);
    }
  }

  /** Gets the quote and history for a ticker and reports them. */
  private void showStock(String ticker, Period range) {
    final Quote quote;
    final PriceHistory history;
    // TODO Every date-range change on the Watchlist runs this again, re-fetching the quote and
    //  the whole daily history (2 Alpha Vantage calls, of ~25 a day on the free tier). Wrap the
    //  price-history data access in a caching DAO, like CachingNewsDataAccessObject, so a range
    //  change reuses the history already fetched.
    try {
      quote = quoteDataAccess.getQuote(ticker);
      history = historyDataAccess.getDailyHistory(ticker);
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
      return;
    }

    // The range counts back from the latest price, e.g. the last month of prices.
    PriceHistory shown = history;
    if (range != null && !history.isEmpty()) {
      final LocalDate end = history.getLatest().getDate();
      shown = history.between(baselineDate(history, end.minus(range)), end);
    }
    final List<LocalDate> dates = new ArrayList<>();
    final List<Double> closes = new ArrayList<>();
    for (PricePoint point : shown.getPoints()) {
      dates.add(point.getDate());
      closes.add(point.getClose());
    }

    // A change needs a first and a last day, so the stats need at least two days in the range.
    final boolean hasRangeStats = shown.getPoints().size() >= 2;
    final double rangeChangePercent =
        hasRangeStats ? PriceMovement.of(shown).getChangePercent() : 0;
    final double rangeHigh = hasRangeStats ? shown.getHighestClose().getClose() : 0;
    final double rangeLow = hasRangeStats ? shown.getLowestClose().getClose() : 0;

    presenter.prepareSuccessView(
        new SearchStockOutputData(
            quote.getSymbol(),
            quote.getPrice(),
            quote.getChange(),
            quote.getChangePercent(),
            quote.getLatestTradingDay(),
            dates,
            closes,
            hasRangeStats,
            rangeChangePercent,
            rangeHigh,
            rangeLow));
  }

  /**
   * Returns the last trading day on or before {@code start}, so the range's change is measured
   * from the close before it. Without this a one-day range on a Monday would start on Sunday and
   * hold only Monday's close. Falls back to {@code start} if the history begins after it.
   */
  private static LocalDate baselineDate(PriceHistory history, LocalDate start) {
    LocalDate baseline = start;
    for (PricePoint point : history.getPoints()) {
      if (point.getDate().isAfter(start)) {
        break;
      }
      baseline = point.getDate();
    }
    return baseline;
  }

  private void showMatches(String query, List<StockListing> matches) {
    final List<String> symbols = new ArrayList<>();
    final List<String> names = new ArrayList<>();
    final List<String> exchanges = new ArrayList<>();
    for (StockListing match : matches) {
      symbols.add(match.getSymbol());
      names.add(match.getName());
      exchanges.add(match.getExchange());
    }
    presenter.prepareMatchesView(
        new SearchStockMatchesOutputData(query, symbols, names, exchanges));
  }
}
