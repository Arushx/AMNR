package use_case.pairanalysis;

import entity.PriceHistory;
import entity.StockDirectory;
import entity.StockListing;
import entity.backtesting.analysis.Pair;
import java.util.ArrayList;
import java.util.List;
import use_case.PriceHistoryDataAccessInterface;
import use_case.RelatedStockFinder;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;
import use_case.StockSuggestions;

/**
 * Computes the correlation of daily returns for two stocks over their fetched price histories.
 *
 * <p>Before fetching any prices it checks both symbols against the list of known stocks, so a typo
 * costs no API request and the user is told exactly which symbol is wrong. For a field that isn't
 * a symbol it suggests stocks to pick instead, the same way as the Watchlist search: company-name
 * matches ("coca cola"), or, when no name matches, semantic-search matches from a {@link
 * RelatedStockFinder} ("big oil companies").
 *
 * <p>Depends only on abstractions: it gets data through {@link StockListingDataAccessInterface}
 * and {@link PriceHistoryDataAccessInterface} and reports through {@link
 * PairAnalysisOutputBoundary}, so it never knows where the data comes from or how the result is
 * displayed.
 */
public class PairAnalysisInteractor implements PairAnalysisInputBoundary {

  /** How many stocks to suggest for a field that isn't a symbol. */
  static final int MAX_SUGGESTIONS = 5;

  private final StockListingDataAccessInterface listingDataAccess;
  private final PriceHistoryDataAccessInterface priceHistoryDataAccess;
  private final PairAnalysisOutputBoundary presenter;
  private final RelatedStockFinder relatedStockFinder;
  private StockDirectory directory;

  /**
   * Creates the interactor.
   *
   * @param listingDataAccess provides every known stock, used to check the symbols exist
   * @param priceHistoryDataAccess provides each stock's daily price history
   * @param presenter receives the result
   */
  public PairAnalysisInteractor(
      StockListingDataAccessInterface listingDataAccess,
      PriceHistoryDataAccessInterface priceHistoryDataAccess,
      PairAnalysisOutputBoundary presenter) {
    this(listingDataAccess, priceHistoryDataAccess, presenter, null);
  }

  /**
   * Creates the interactor with semantic-search suggestions for fields that aren't symbols.
   *
   * @param listingDataAccess provides every known stock, used to check the symbols exist
   * @param priceHistoryDataAccess provides each stock's daily price history
   * @param presenter receives the result
   * @param relatedStockFinder suggests stocks for text that matches no company name; may be null
   */
  public PairAnalysisInteractor(
      StockListingDataAccessInterface listingDataAccess,
      PriceHistoryDataAccessInterface priceHistoryDataAccess,
      PairAnalysisOutputBoundary presenter,
      RelatedStockFinder relatedStockFinder) {
    this.listingDataAccess = listingDataAccess;
    this.priceHistoryDataAccess = priceHistoryDataAccess;
    this.presenter = presenter;
    this.relatedStockFinder = relatedStockFinder;
  }

  @Override
  public void execute(PairAnalysisInputData inputData) {
    final String firstTicker = normalize(inputData.getFirstTicker());
    final String secondTicker = normalize(inputData.getSecondTicker());

    if (firstTicker.isEmpty() && secondTicker.isEmpty()) {
      presenter.prepareFailView("Enter two ticker symbols.");
      return;
    }

    try {
      final StockDirectory stocks = getDirectory();
      final StockListing firstListing = stocks.findBySymbol(firstTicker);
      final StockListing secondListing = stocks.findBySymbol(secondTicker);
      // A filled field that isn't a symbol gets suggestions even while the other one is empty.
      final boolean firstUnknown = !firstTicker.isEmpty() && firstListing == null;
      final boolean secondUnknown = !secondTicker.isEmpty() && secondListing == null;
      if (firstUnknown || secondUnknown) {
        final List<StockListing> firstSuggestions =
            firstUnknown ? suggest(stocks, inputData.getFirstTicker()) : List.of();
        final List<StockListing> secondSuggestions =
            secondUnknown ? suggest(stocks, inputData.getSecondTicker()) : List.of();
        presenter.prepareUnknownSymbolView(
            new PairAnalysisUnknownSymbolOutputData(
                firstTicker,
                secondTicker,
                firstUnknown,
                secondUnknown,
                symbols(firstSuggestions),
                names(firstSuggestions),
                symbols(secondSuggestions),
                names(secondSuggestions)));
        return;
      }
      if (firstListing == null || secondListing == null) {
        presenter.prepareFailView("Enter two ticker symbols.");
        return;
      }
      if (firstTicker.equals(secondTicker)) {
        presenter.prepareFailView("Choose two different stocks.");
        return;
      }

      final PriceHistory firstHistory = priceHistoryDataAccess.getDailyHistory(firstTicker);
      final PriceHistory secondHistory = priceHistoryDataAccess.getDailyHistory(secondTicker);
      final Pair pair = new Pair(firstHistory, secondHistory);

      final double correlation = pair.getReturnsCorrelation();
      presenter.prepareSuccessView(
          new PairAnalysisOutputData(
              pair.getFirstTicker(),
              firstListing.getName(),
              pair.getSecondTicker(),
              secondListing.getName(),
              correlation,
              pair.getSharedReturnCount(),
              pair.getSharedDates(),
              pair.getFirstNormalized(),
              pair.getSecondNormalized(),
              pair.getSpreadScores(),
              pair.getFirstReturns(),
              pair.getSecondReturns()));
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
    } catch (IllegalStateException e) {
      presenter.prepareFailView(
          "Cannot compare " + firstTicker + " and " + secondTicker
              + ": their price histories don't overlap enough to measure a correlation.");
    }
  }

  /** Finds stocks the user may have meant by text that isn't a symbol. */
  private List<StockListing> suggest(StockDirectory stocks, String text) {
    final String query = text.trim();
    return StockSuggestions.of(
        stocks.searchByName(query, MAX_SUGGESTIONS), relatedStockFinder, query, MAX_SUGGESTIONS);
  }

  private static List<String> symbols(List<StockListing> listings) {
    final List<String> symbols = new ArrayList<>();
    for (StockListing listing : listings) {
      symbols.add(listing.getSymbol());
    }
    return symbols;
  }

  private static List<String> names(List<StockListing> listings) {
    final List<String> names = new ArrayList<>();
    for (StockListing listing : listings) {
      names.add(listing.getName());
    }
    return names;
  }

  /** Loads the list of known stocks on first use and keeps it for later requests. */
  private StockDirectory getDirectory() throws StockDataUnavailableException {
    if (directory == null) {
      directory = new StockDirectory(listingDataAccess.getListings());
    }
    return directory;
  }

  private static String normalize(String ticker) {
    if (ticker == null) {
      return "";
    }
    return ticker.trim().toUpperCase();
  }
}
