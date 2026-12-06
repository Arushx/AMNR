package use_case.explain_movement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import entity.StockListing;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;

/**
 * Checks how a ticker and a range become the explain-movement use case's input, with fakes for
 * the stock list, the prices, the existing use case and the presenter.
 */
class ExplainRecentMoveInteractorTest {

  // Trading days: Thu Mar 26 to Wed Apr 29, 2026, skipping weekends.
  private static final LocalDate FIRST = LocalDate.of(2026, 3, 26);
  private static final LocalDate LAST = LocalDate.of(2026, 4, 29);

  private FakeListings listings;
  private FakePrices prices;
  private RecordingExplainMovement explainMovement;
  private RecordingPresenter presenter;
  private FakeSource source;
  private ExplainRecentMoveInteractor interactor;

  private static PriceHistory weekdays(String symbol, LocalDate from, LocalDate to) {
    List<PricePoint> points = new ArrayList<>();
    double close = 100;
    for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
      if (day.getDayOfWeek().getValue() <= 5) {
        points.add(new PricePoint(day, close, close, close, close, 100));
        close++;
      }
    }
    return new PriceHistory(symbol, points);
  }

  @BeforeEach
  void setUp() {
    listings = new FakeListings(List.of(new StockListing("ACME", "Acme Corp", "NYSE")));
    prices = new FakePrices(weekdays("ACME", FIRST, LAST));
    explainMovement = new RecordingExplainMovement();
    presenter = new RecordingPresenter();
    source = new FakeSource();
    interactor =
        new ExplainRecentMoveInteractor(listings, prices, explainMovement, presenter, source);
  }

  @Test
  void oneMonthStartsFromTheCloseBeforeTheRange() {
    interactor.execute(new ExplainRecentMoveInputData(" acme ", Period.ofMonths(1)));

    ExplainMovementInputData sent = explainMovement.received;
    assertEquals("ACME", sent.getSymbol());
    assertEquals("Acme Corp", sent.getCompanyName());
    // One month before Wed Apr 29 is Sun Mar 29, so the range starts from Fri Mar 27's close.
    assertEquals(LocalDate.of(2026, 3, 27), sent.getStart());
    assertEquals(LAST, sent.getEnd());
  }

  @Test
  void oneDayOnAMondayComparesWithFriday() {
    prices = new FakePrices(weekdays("ACME", FIRST, LocalDate.of(2026, 4, 27)));
    interactor =
        new ExplainRecentMoveInteractor(listings, prices, explainMovement, presenter, source);

    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofDays(1)));

    assertEquals(LocalDate.of(2026, 4, 24), explainMovement.received.getStart());
    assertEquals(LocalDate.of(2026, 4, 27), explainMovement.received.getEnd());
  }

  @Test
  void noRangeMeansTheWholeHistory() {
    interactor.execute(new ExplainRecentMoveInputData("ACME", null));

    assertEquals(FIRST, explainMovement.received.getStart());
    assertEquals(LAST, explainMovement.received.getEnd());
  }

  @Test
  void rangeLongerThanTheHistoryStartsAtTheFirstDay() {
    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofYears(1)));

    assertEquals(LAST.minusYears(1), explainMovement.received.getStart());
  }

  @Test
  void reportsWhichSentimentMethodWasUsed() {
    source.nextSource = "FinBERT";

    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));

    assertEquals(1, source.clears);
    assertEquals("FinBERT", presenter.sentimentSource);
  }

  @Test
  void noSentimentSourceWhenNothingWasLabeled() {
    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));

    assertNull(presenter.sentimentSource);
  }

  @Test
  void worksWithoutASentimentReporter() {
    interactor =
        new ExplainRecentMoveInteractor(listings, prices, explainMovement, presenter, null);

    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));

    assertEquals("ACME", explainMovement.received.getSymbol());
  }

  @Test
  void blankTickerFails() {
    interactor.execute(new ExplainRecentMoveInputData("  ", Period.ofMonths(1)));

    assertEquals("Search for a stock first.", presenter.failure);
    assertNull(explainMovement.received);
  }

  @Test
  void unknownTickerFailsWithoutAskingForPrices() {
    interactor.execute(new ExplainRecentMoveInputData("NOPE", Period.ofMonths(1)));

    assertEquals("No US stock or ETF has the ticker NOPE.", presenter.failure);
    assertEquals(0, prices.requests);
    assertNull(explainMovement.received);
  }

  @Test
  void priceAndListErrorsAreShown() {
    prices.failure = "daily limit reached";
    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));
    assertEquals("daily limit reached", presenter.failure);

    listings.failure = "Could not download the stock list";
    interactor =
        new ExplainRecentMoveInteractor(listings, prices, explainMovement, presenter, source);
    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));
    assertEquals("Could not download the stock list", presenter.failure);
    assertNull(explainMovement.received);
  }

  @Test
  void emptyHistoryFails() {
    prices = new FakePrices(new PriceHistory("ACME", List.of()));
    interactor =
        new ExplainRecentMoveInteractor(listings, prices, explainMovement, presenter, source);

    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));

    assertEquals("No price data for ACME.", presenter.failure);
  }

  @Test
  void stockListIsLoadedOnlyOnce() {
    interactor.execute(new ExplainRecentMoveInputData("ACME", Period.ofMonths(1)));
    interactor.execute(new ExplainRecentMoveInputData("NOPE", Period.ofMonths(1)));

    assertEquals(1, listings.loads);
    assertTrue(presenter.failure.contains("NOPE"));
  }

  /** Answers with a fixed list, counts loads, or fails. */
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

  /** Answers with one history, counts requests, or fails. */
  private static class FakePrices implements PriceHistoryDataAccessInterface {
    private final PriceHistory history;
    private int requests;
    private String failure;

    FakePrices(PriceHistory history) {
      this.history = history;
    }

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      requests++;
      if (failure != null) {
        throw new StockDataUnavailableException(failure);
      }
      return history;
    }
  }

  /** Stands in for the existing explain-movement use case and remembers its input. */
  private class RecordingExplainMovement implements ExplainMovementInputBoundary {
    private ExplainMovementInputData received;

    @Override
    public void execute(ExplainMovementInputData inputData) {
      received = inputData;
      if (source.nextSource != null) {
        source.last = source.nextSource;
      }
    }
  }

  /** A sentiment reporter whose answer the test sets. */
  private static class FakeSource implements SentimentSourceReporter {
    private String nextSource;
    private String last = "";
    private int clears;

    @Override
    public void clearLastSource() {
      clears++;
      last = "";
    }

    @Override
    public String getLastSource() {
      return last;
    }
  }

  /** Keeps what it was given. */
  private static class RecordingPresenter implements ExplainRecentMoveOutputBoundary {
    private String failure;
    private String sentimentSource;

    @Override
    public void prepareSuccessView(ExplainMovementOutputData outputData) {}

    @Override
    public void prepareFailView(String errorMessage) {
      failure = errorMessage;
    }

    @Override
    public void prepareSentimentSource(String name) {
      sentimentSource = name;
    }
  }
}
