package use_case.risk_report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import entity.StockListing;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;

/** Runs the use case with a fake stock list, fake prices and a presenter that records results. */
class RiskReportInteractorTest {

  private static final LocalDate DAY0 = LocalDate.of(2026, 3, 2);
  private static final double TOLERANCE = 1e-9;

  // 21 days: 100, up to 110, down to 99 (a 10% drawdown), then rising to 126.
  private static final double[] DIP_THEN_RALLY = {
    100, 110, 99, 105, 108, 111, 112, 113, 114, 115, 116, 117, 118, 119, 120, 121, 122, 123, 124,
    125, 126
  };

  private FakeListings listings;
  private FakePrices prices;
  private RecordingPresenter presenter;
  private RiskReportInteractor interactor;

  private static PriceHistory history(String symbol, double... closes) {
    List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      points.add(new PricePoint(DAY0.plusDays(i), closes[i], closes[i], closes[i], closes[i], 100));
    }
    return new PriceHistory(symbol, points);
  }

  @BeforeEach
  void setUp() {
    listings =
        new FakeListings(
            List.of(
                new StockListing("ACME", "Acme Corp", "NYSE"),
                new StockListing("TINY", "Tiny Inc", "NASDAQ")));
    prices = new FakePrices();
    prices.histories.add(history("ACME", DIP_THEN_RALLY));
    prices.histories.add(history("TINY", 10, 11, 12));
    presenter = new RecordingPresenter();
    interactor = new RiskReportInteractor(listings, prices, presenter);
  }

  @Test
  void reportsEveryMetric() {
    interactor.execute(new RiskReportInputData("ACME"));

    RiskReportOutputData out = presenter.success;
    assertEquals("ACME", out.getSymbol());
    assertEquals("Acme Corp", out.getCompanyName());
    assertEquals(DAY0, out.getStart());
    assertEquals(DAY0.plusDays(20), out.getEnd());
    assertEquals(21, out.getTradingDays());
    assertEquals("HIGH", out.getVolatilityLevel());
    assertTrue(out.getAnnualizedVolatilityPercent() > 40);
    assertEquals(10.0, out.getMaxDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), out.getMaxDrawdownPeakDate());
    assertEquals(DAY0.plusDays(2), out.getMaxDrawdownTroughDate());
    assertEquals(0.0, out.getCurrentDrawdownPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(20), out.getHighDate());
    assertEquals(3, out.getDaysUnderwater());
    assertEquals(18, out.getLongestUpStreak());
    assertEquals(1, out.getLongestDownStreak());
    assertEquals(10.0, out.getBestDayPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(1), out.getBestDayDate());
    assertEquals(-10.0, out.getWorstDayPercent(), TOLERANCE);
    assertEquals(DAY0.plusDays(2), out.getWorstDayDate());
    assertEquals(-10.0, out.getValueAtRisk95Percent(), TOLERANCE);
    assertEquals(21, out.getDates().size());
    assertEquals(21, out.getCloses().size());
    assertEquals(10.0, out.getDrawdowns().get(2), TOLERANCE);
    assertNull(presenter.failure);
  }

  @Test
  void acceptsLowerCaseAndSpaces() {
    interactor.execute(new RiskReportInputData("  acme "));

    assertEquals("ACME", presenter.success.getSymbol());
    assertEquals(List.of("ACME"), prices.requested);
  }

  @Test
  void blankTickerFails() {
    interactor.execute(new RiskReportInputData("  "));
    assertEquals("Enter a ticker symbol.", presenter.failure);

    interactor.execute(new RiskReportInputData(null));
    assertEquals("Enter a ticker symbol.", presenter.failure);
    assertTrue(prices.requested.isEmpty());
  }

  @Test
  void unknownTickerFailsWithoutAskingForPrices() {
    interactor.execute(new RiskReportInputData("NOPE"));

    assertEquals("No US stock or ETF has the ticker NOPE.", presenter.failure);
    assertTrue(prices.requested.isEmpty());
    assertNull(presenter.success);
  }

  @Test
  void priceErrorIsShown() {
    prices.failure = "Could not get price history for ACME: daily limit reached";

    interactor.execute(new RiskReportInputData("ACME"));

    assertEquals("Could not get price history for ACME: daily limit reached", presenter.failure);
  }

  @Test
  void tooFewDaysFails() {
    interactor.execute(new RiskReportInputData("TINY"));

    assertEquals(
        "Not enough price data for TINY to measure risk (need at least 21 trading days, got 3).",
        presenter.failure);
  }

  @Test
  void stockListIsLoadedOnlyOnce() {
    interactor.execute(new RiskReportInputData("ACME"));
    interactor.execute(new RiskReportInputData("NOPE"));
    interactor.execute(new RiskReportInputData("TINY"));

    assertEquals(1, listings.loads);
  }

  @Test
  void stockListErrorIsShown() {
    listings.failure = "Could not download the stock list";

    interactor.execute(new RiskReportInputData("ACME"));

    assertEquals("Could not download the stock list", presenter.failure);
    assertTrue(prices.requested.isEmpty());
  }

  /** Answers with a fixed list, counts how often it was asked, or fails. */
  private static class FakeListings implements StockListingDataAccessInterface {
    private final List<StockListing> listings;
    private int loads;
    private String failure;

    FakeListings(List<StockListing> listings) {
      this.listings = listings;
    }

    @Override
    public List<StockListing> getListings() throws StockDataUnavailableException {
      loads++;
      if (failure != null) {
        throw new StockDataUnavailableException(failure);
      }
      return listings;
    }
  }

  /** Answers with the matching saved history, remembers what was asked, or fails. */
  private static class FakePrices implements PriceHistoryDataAccessInterface {
    private final List<PriceHistory> histories = new ArrayList<>();
    private final List<String> requested = new ArrayList<>();
    private String failure;

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      requested.add(symbol);
      if (failure != null) {
        throw new StockDataUnavailableException(failure);
      }
      for (PriceHistory history : histories) {
        if (history.getSymbol().equals(symbol)) {
          return history;
        }
      }
      throw new StockDataUnavailableException("no data for " + symbol);
    }
  }

  /** Keeps the last result it was given. */
  private static class RecordingPresenter implements RiskReportOutputBoundary {
    private RiskReportOutputData success;
    private String failure;

    @Override
    public void prepareSuccessView(RiskReportOutputData outputData) {
      success = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      failure = errorMessage;
    }
  }
}
