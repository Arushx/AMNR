package use_case.risk_report;

import entity.PriceHistory;
import entity.RiskMetrics;
import entity.StockDirectory;
import entity.StockListing;
import java.util.Locale;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;

/**
 * Makes a volatility and drawdown risk report for one stock from its recent daily prices.
 *
 * <ol>
 *   <li>Check the ticker against the list of known stocks, so a typo costs no API request (the
 *       list is loaded once and kept, as in pair analysis).
 *   <li>Get the daily price history (the last 100 trading days from Alpha Vantage).
 *   <li>Compute the metrics with {@link RiskMetrics} and pass them on as plain data.
 * </ol>
 *
 * <p>Depends only on abstractions: the two data access interfaces and {@link
 * RiskReportOutputBoundary}.
 */
public class RiskReportInteractor implements RiskReportInputBoundary {

  private final StockListingDataAccessInterface listingDataAccess;
  private final PriceHistoryDataAccessInterface priceHistoryDataAccess;
  private final RiskReportOutputBoundary presenter;
  private StockDirectory directory;

  /**
   * Creates the interactor.
   *
   * @param listingDataAccess provides every known stock, used to check the ticker exists
   * @param priceHistoryDataAccess provides the stock's daily price history
   * @param presenter receives the result
   */
  public RiskReportInteractor(
      StockListingDataAccessInterface listingDataAccess,
      PriceHistoryDataAccessInterface priceHistoryDataAccess,
      RiskReportOutputBoundary presenter) {
    this.listingDataAccess = listingDataAccess;
    this.priceHistoryDataAccess = priceHistoryDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(RiskReportInputData inputData) {
    final String symbol =
        inputData.getSymbol() == null ? "" : inputData.getSymbol().trim().toUpperCase(Locale.ROOT);
    if (symbol.isEmpty()) {
      presenter.prepareFailView("Enter a ticker symbol.");
      return;
    }

    try {
      final StockListing listing = getDirectory().findBySymbol(symbol);
      if (listing == null) {
        presenter.prepareFailView("No US stock or ETF has the ticker " + symbol + ".");
        return;
      }
      final PriceHistory history = priceHistoryDataAccess.getDailyHistory(symbol);
      final RiskMetrics metrics = RiskMetrics.of(history);
      presenter.prepareSuccessView(toOutput(listing, metrics));
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
    } catch (IllegalArgumentException e) {
      presenter.prepareFailView(
          "Not enough price data for " + symbol + " to measure risk (needs at least "
              + RiskMetrics.MIN_TRADING_DAYS + " trading days).");
    }
  }

  /** Loads the list of known stocks on first use and keeps it for later requests. */
  private StockDirectory getDirectory() throws StockDataUnavailableException {
    if (directory == null) {
      directory = new StockDirectory(listingDataAccess.getListings());
    }
    return directory;
  }

  private static RiskReportOutputData toOutput(StockListing listing, RiskMetrics m) {
    return RiskReportOutputData.builder()
        .stock(m.getSymbol(), listing.getName())
        .period(m.getStart(), m.getEnd(), m.getTradingDays())
        .volatility(m.getAnnualizedVolatilityPercent(), m.getVolatilityLevel().name())
        .maxDrawdown(
            m.getMaxDrawdownPercent(), m.getMaxDrawdownPeakDate(), m.getMaxDrawdownTroughDate())
        .currentDrawdown(m.getCurrentDrawdownPercent(), m.getHighDate())
        .days(m.getDaysUnderwater(), m.getLongestUpStreak(), m.getLongestDownStreak())
        .extremeDays(
            m.getBestDay().getPercent(), m.getBestDay().getDate(),
            m.getWorstDay().getPercent(), m.getWorstDay().getDate())
        .valueAtRisk95(m.getValueAtRisk95Percent())
        .series(m.getDates(), m.getCloses(), m.getDrawdownSeries())
        .build();
  }
}
