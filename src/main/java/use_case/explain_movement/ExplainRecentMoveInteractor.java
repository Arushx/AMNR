package use_case.explain_movement;

import entity.PriceHistory;
import entity.PricePoint;
import entity.StockDirectory;
import entity.StockListing;
import java.time.LocalDate;
import java.util.Locale;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;

/**
 * Explains a stock's recent move from just a ticker and a range, as chosen on the stock screen,
 * by preparing the inputs for {@link ExplainMovementInteractor} and handing over to it.
 *
 * <ol>
 *   <li>Check the ticker against the list of known stocks and take the company's name from it (the
 *       name helps match headlines). A typo costs no API request.
 *   <li>Get the daily prices and turn the range into dates: from the close just before the range
 *       starts to the latest close, the same rule the stock screen uses for its chart.
 *   <li>Run the existing explain-movement use case with those dates, then report which sentiment
 *       method labeled the news.
 * </ol>
 *
 * <p>The existing use case fetches the prices again, so the price data access object should be a
 * short-lived cache (see {@code data_access.RecentPriceHistoryCache}) to avoid a second request.
 */
public class ExplainRecentMoveInteractor implements ExplainRecentMoveInputBoundary {

  private final StockListingDataAccessInterface listingDataAccess;
  private final PriceHistoryDataAccessInterface priceDataAccess;
  private final ExplainMovementInputBoundary explainMovement;
  private final ExplainRecentMoveOutputBoundary presenter;
  private final SentimentSourceReporter sentimentSource;
  private StockDirectory directory;

  /**
   * Creates the interactor.
   *
   * @param listingDataAccess every known stock, to check the ticker and find the company's name
   * @param priceDataAccess the daily prices, to work out the dates
   * @param explainMovement the existing explain-movement use case, which does the explaining
   * @param presenter receives this use case's failures and the sentiment method's name; the same
   *     object should be the explain-movement use case's presenter
   * @param sentimentSource tells which sentiment method was used; may be null
   */
  public ExplainRecentMoveInteractor(
      StockListingDataAccessInterface listingDataAccess,
      PriceHistoryDataAccessInterface priceDataAccess,
      ExplainMovementInputBoundary explainMovement,
      ExplainRecentMoveOutputBoundary presenter,
      SentimentSourceReporter sentimentSource) {
    this.listingDataAccess = listingDataAccess;
    this.priceDataAccess = priceDataAccess;
    this.explainMovement = explainMovement;
    this.presenter = presenter;
    this.sentimentSource = sentimentSource;
  }

  @Override
  public void execute(ExplainRecentMoveInputData inputData) {
    final String symbol =
        inputData.getSymbol() == null
            ? ""
            : inputData.getSymbol().trim().toUpperCase(Locale.ROOT);
    if (symbol.isEmpty()) {
      presenter.prepareFailView("Search for a stock first.");
      return;
    }

    final StockListing listing;
    final PriceHistory history;
    try {
      listing = getDirectory().findBySymbol(symbol);
      if (listing == null) {
        presenter.prepareFailView("No US stock or ETF has the ticker " + symbol + ".");
        return;
      }
      history = priceDataAccess.getDailyHistory(symbol);
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
      return;
    }
    if (history.isEmpty()) {
      presenter.prepareFailView("No price data for " + symbol + ".");
      return;
    }

    final LocalDate end = history.getLatest().getDate();
    final LocalDate start =
        inputData.getRange() == null
            ? history.getPoints().get(0).getDate()
            : baselineDate(history, end.minus(inputData.getRange()));

    if (sentimentSource != null) {
      sentimentSource.clearLastSource();
    }
    explainMovement.execute(
        new ExplainMovementInputData(symbol, listing.getName(), start, end));
    if (sentimentSource != null && !sentimentSource.getLastSource().isEmpty()) {
      presenter.prepareSentimentSource(sentimentSource.getLastSource());
    }
  }

  /**
   * Returns the last trading day on or before {@code start}, so the move is measured from the close
   * before the range (a one-day range on a Monday compares with Friday). Falls back to {@code
   * start} if the history begins after it.
   *
   * @param history the prices, oldest first
   * @param start the first day of the range
   * @return the day to measure from
   */
  static LocalDate baselineDate(PriceHistory history, LocalDate start) {
    LocalDate baseline = start;
    for (PricePoint point : history.getPoints()) {
      if (point.getDate().isAfter(start)) {
        break;
      }
      baseline = point.getDate();
    }
    return baseline;
  }

  /** Loads the list of known stocks on first use and keeps it for later requests. */
  private StockDirectory getDirectory() throws StockDataUnavailableException {
    if (directory == null) {
      directory = new StockDirectory(listingDataAccess.getListings());
    }
    return directory;
  }
}
