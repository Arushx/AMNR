package use_case.backtest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.PriceHistory;
import entity.PricePoint;
import entity.StockListing;
import entity.backtesting.MomentumStrategy;
import entity.backtesting.TradingStrategy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;
import use_case.strategy.AfterHoursStrategyFactory;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;
import use_case.strategy.StrategyFactory;

class BacktestInteractorTest {

  private static final double DELTA = 1e-9;
  private static final LocalDate NOV1 = LocalDate.of(2026, 11, 1);

  private FakeListingDataAccess listingDataAccess;
  private FakePriceHistoryDataAccess priceDataAccess;
  private ScriptedRandom random;
  private ThreeStockFactory threeStocks;
  private RecordingPresenter presenter;
  private BacktestInteractor interactor;

  @BeforeEach
  void setUp() {
    listingDataAccess =
        new FakeListingDataAccess(
            List.of(
                new StockListing("KO", "Coca-Cola Co", "NYSE"),
                new StockListing("PEP", "PepsiCo Inc", "NASDAQ"),
                new StockListing("IBM", "International Business Machines", "NYSE")));
    priceDataAccess = new FakePriceHistoryDataAccess();
    random = new ScriptedRandom();
    threeStocks = new ThreeStockFactory();
    presenter = new RecordingPresenter();
    final Map<String, StrategyFactory> strategies =
        byId(
            new PairTradingStrategyFactory(),
            new AfterHoursStrategyFactory(),
            new MomentumStrategyFactory(),
            new RandomStrategyFactory(random),
            threeStocks);
    interactor =
        new BacktestInteractor(strategies, listingDataAccess, priceDataAccess, presenter);
  }

  private static Map<String, StrategyFactory> byId(StrategyFactory... factories) {
    final Map<String, StrategyFactory> result = new HashMap<>();
    for (StrategyFactory factory : factories) {
      result.put(factory.getId(), factory);
    }
    return result;
  }

  /** A history whose closes run on consecutive days from Nov 1; each open equals its close. */
  private static PriceHistory history(String symbol, double... closes) {
    final List<PricePoint> points = new ArrayList<>();
    for (int i = 0; i < closes.length; i++) {
      final double close = closes[i];
      points.add(new PricePoint(NOV1.plusDays(i), close, close, close, close, 100));
    }
    return new PriceHistory(symbol, points);
  }

  private static PricePoint point(int index, double open, double close) {
    return new PricePoint(
        NOV1.plusDays(index), open, Math.max(open, close), Math.min(open, close), close, 100);
  }

  private static double[] flat(int days, double close) {
    final double[] closes = new double[days];
    for (int i = 0; i < days; i++) {
      closes[i] = close;
    }
    return closes;
  }

  private void run(String strategyId, String... tickers) {
    interactor.execute(new BacktestInputData(strategyId, List.of(tickers)));
  }

  @Test
  void afterHoursReportsReturnsTradesAndPeriod() {
    // Overnight: 10 -> 11 (+10%), then 12 -> 11.4 (-5%). Buy and hold: 10 -> 13.
    priceDataAccess.put(
        new PriceHistory("KO", List.of(point(0, 10, 10), point(1, 11, 12), point(2, 11.4, 13))));

    run(AfterHoursStrategyFactory.ID, " ko ");

    final BacktestOutputData output = presenter.output;
    assertNull(presenter.error);
    assertNotNull(output);
    assertEquals(AfterHoursStrategyFactory.ID, output.getStrategyId());
    assertEquals("After-hours hold", output.getStrategyName());
    assertEquals(List.of("KO"), output.getTickers());
    assertEquals(List.of("Coca-Cola Co"), output.getCompanyNames());
    assertEquals(NOV1, output.getStartDate());
    assertEquals(NOV1.plusDays(2), output.getEndDate());
    assertEquals(3, output.getTradingDays());
    assertEquals(1.1 * 0.95 - 1, output.getTotalReturn(), DELTA);
    assertEquals(0.3, output.getBuyAndHoldReturn(), DELTA);
    assertEquals(2, output.getTradeCount());
    assertEquals(1, output.getWinningTradeCount());
    assertEquals(0.5, output.getWinRate(), DELTA);
    assertEquals(1, priceDataAccess.requests);
  }

  @Test
  void momentumUsesItsDefaultLookback() {
    // Rising for 12 days: first buy on day 10 at 20, sold at the last close, 21.
    final double[] closes = new double[12];
    for (int i = 0; i < closes.length; i++) {
      closes[i] = 10 + i;
    }
    priceDataAccess.put(history("KO", closes));

    run(MomentumStrategyFactory.ID, "KO");

    assertEquals(1, presenter.output.getTradeCount());
    assertEquals(21.0 / 20 - 1, presenter.output.getTotalReturn(), DELTA);
  }

  @Test
  void randomUsesTheFactorysCoin() {
    // Hold after day 0, not after day 1: one trade 10 -> 11.
    random.flips = new boolean[] {true, false};
    priceDataAccess.put(history("KO", 10, 11, 12));

    run(RandomStrategyFactory.ID, "KO");

    assertEquals(1, presenter.output.getTradeCount());
    assertEquals(0.1, presenter.output.getTotalReturn(), DELTA);
  }

  @Test
  void pairTradingTradesTheFirstStockAgainstTheSecond() {
    // KO halves for one day after 20 flat days, then recovers: buy at 5, sell at 10.
    final double[] ko = flat(23, 10);
    ko[20] = 5;
    priceDataAccess.put(history("KO", ko));
    priceDataAccess.put(history("PEP", flat(23, 50)));

    run(PairTradingStrategyFactory.ID, "KO", "pep");

    final BacktestOutputData output = presenter.output;
    assertNull(presenter.error);
    assertEquals(List.of("KO", "PEP"), output.getTickers());
    assertEquals(List.of("Coca-Cola Co", "PepsiCo Inc"), output.getCompanyNames());
    assertEquals(1, output.getTradeCount());
    assertEquals(1.0, output.getTotalReturn(), DELTA);
    assertEquals(0.0, output.getBuyAndHoldReturn(), DELTA);
    assertEquals(2, priceDataAccess.requests);
  }

  @Test
  void anyNumberOfStocksIsFetchedInLabelOrder() {
    priceDataAccess.put(history("KO", 10, 11, 12));
    priceDataAccess.put(history("PEP", 10, 11, 12));
    priceDataAccess.put(history("IBM", 10, 11, 12));

    run(ThreeStockFactory.ID, "ibm", "KO", "PEP");

    assertNull(presenter.error);
    assertEquals(List.of("IBM", "KO", "PEP"), threeStocks.receivedSymbols);
    assertEquals(List.of("IBM", "KO", "PEP"), priceDataAccess.requestedSymbols);
  }

  @Test
  void unknownOrMissingStrategyFailsWithoutLookingAnythingUp() {
    run("buy_everything", "KO");
    assertEquals("Choose a strategy to backtest.", presenter.error);

    interactor.execute(new BacktestInputData(null, List.of("KO")));
    assertEquals("Choose a strategy to backtest.", presenter.error);

    assertEquals(0, listingDataAccess.requests);
    assertEquals(0, priceDataAccess.requests);
  }

  @Test
  void wrongNumberOfTickersFails() {
    run(PairTradingStrategyFactory.ID, "KO");
    assertEquals("Enter one ticker symbol for each stock.", presenter.error);

    run(MomentumStrategyFactory.ID, "KO", "PEP");
    assertEquals("Enter one ticker symbol for each stock.", presenter.error);

    assertEquals(0, listingDataAccess.requests);
  }

  @Test
  void blankTickerNamesTheStockThatIsMissing() {
    run(MomentumStrategyFactory.ID, "  ");
    assertEquals("Enter a ticker symbol for the stock.", presenter.error);

    run(PairTradingStrategyFactory.ID, "KO", " ");
    assertEquals("Enter a ticker symbol for the reference stock.", presenter.error);

    // The filled field is checked first (it may need suggestions), but no prices are fetched.
    assertEquals(0, priceDataAccess.requests);
  }

  @Test
  void sameStockTwiceFails() {
    run(PairTradingStrategyFactory.ID, "KO", " ko");

    assertEquals("Choose different stocks.", presenter.error);
    assertEquals(0, listingDataAccess.requests);
  }

  @Test
  void unknownSymbolIsReportedWithoutFetchingPrices() {
    run(PairTradingStrategyFactory.ID, "KO", "PEPP");

    final BacktestUnknownSymbolOutputData unknown = presenter.unknown;
    assertNotNull(unknown);
    assertEquals(List.of("KO", "PEPP"), unknown.getSymbols());
    assertFalse(unknown.isUnknown(0));
    assertTrue(unknown.isUnknown(1));
    assertNull(presenter.output);
    assertEquals(0, priceDataAccess.requests);
  }

  @Test
  void companyNameSuggestsNameMatches() {
    run(PairTradingStrategyFactory.ID, "KO", "pepsi");

    assertEquals(List.of(), presenter.unknown.getSuggestedSymbols(0));
    assertEquals(List.of("PEP"), presenter.unknown.getSuggestedSymbols(1));
    assertEquals(List.of("PepsiCo Inc"), presenter.unknown.getSuggestedNames(1));
  }

  @Test
  void descriptionSuggestsSemanticMatches() {
    final List<String> asked = new ArrayList<>();
    interactor =
        new BacktestInteractor(
            byId(new PairTradingStrategyFactory()),
            listingDataAccess,
            priceDataAccess,
            presenter,
            (query, limit) -> {
              asked.add(query);
              return List.of(new StockListing("PEP", "PepsiCo Inc", ""));
            });

    run(PairTradingStrategyFactory.ID, "KO", "soft drink makers");

    assertEquals(List.of("soft drink makers"), asked);
    assertEquals(List.of("PEP"), presenter.unknown.getSuggestedSymbols(1));
  }

  @Test
  void descriptionGetsSuggestionsWhileAnotherFieldIsEmpty() {
    interactor =
        new BacktestInteractor(
            byId(new PairTradingStrategyFactory()),
            listingDataAccess,
            priceDataAccess,
            presenter,
            (query, limit) -> List.of(new StockListing("PEP", "PepsiCo Inc", "")));

    run(PairTradingStrategyFactory.ID, "soft drink makers", "");

    assertEquals(List.of("PEP"), presenter.unknown.getSuggestedSymbols(0));
    assertFalse(presenter.unknown.isUnknown(1));
  }

  @Test
  void listingUnavailableFailsWithItsMessage() {
    listingDataAccess.failWith = "Could not load the stock list";

    run(MomentumStrategyFactory.ID, "KO");

    assertEquals("Could not load the stock list", presenter.error);
  }

  @Test
  void listingIsLoadedOnlyOnce() {
    priceDataAccess.put(history("KO", 10, 11, 12));

    run(MomentumStrategyFactory.ID, "KO");
    run(AfterHoursStrategyFactory.ID, "KO");

    assertEquals(1, listingDataAccess.requests);
  }

  @Test
  void unavailablePriceDataFailsWithItsMessage() {
    run(MomentumStrategyFactory.ID, "KO");

    assertEquals("no data for KO", presenter.error);
    assertNull(presenter.output);
  }

  @Test
  void tooLittleHistoryFails() {
    priceDataAccess.put(history("KO", 10));

    run(AfterHoursStrategyFactory.ID, "KO");

    assertEquals("Not enough price history to backtest KO.", presenter.error);
  }

  @Test
  void pairWithNoSharedDatesFails() {
    priceDataAccess.put(history("KO", 10, 11, 12));
    priceDataAccess.put(new PriceHistory("PEP", List.of()));

    run(PairTradingStrategyFactory.ID, "KO", "PEP");

    assertEquals("Not enough price history to backtest KO and PEP.", presenter.error);
  }

  @Test
  void strategyErrorFailsWithoutItsInternalMessage() {
    final BacktestInteractor failing =
        new BacktestInteractor(
            byId(new FailingFactory()), listingDataAccess, priceDataAccess, presenter);
    priceDataAccess.put(history("KO", 10, 11, 12));

    failing.execute(new BacktestInputData(FailingFactory.ID, List.of("KO")));

    assertEquals("Cannot backtest KO with the available price history.", presenter.error);
    assertNull(presenter.output);
  }

  /** A made-up strategy needing three stocks; it records which histories it was given. */
  private static class ThreeStockFactory implements StrategyFactory {
    static final String ID = "three_stocks";
    private final List<String> receivedSymbols = new ArrayList<>();

    @Override
    public String getId() {
      return ID;
    }

    @Override
    public String getName() {
      return "Three stocks";
    }

    @Override
    public String getDescription() {
      return "Trades the first using the other two.";
    }

    @Override
    public List<String> getStockLabels() {
      return List.of("Traded stock", "Signal one", "Signal two");
    }

    @Override
    public TradingStrategy create(List<PriceHistory> histories) {
      for (PriceHistory history : histories) {
        receivedSymbols.add(history.getSymbol());
      }
      return new MomentumStrategy(histories.get(0));
    }
  }

  /** A strategy that always fails while being built, as an entity rejecting its input would. */
  private static class FailingFactory implements StrategyFactory {
    static final String ID = "failing";

    @Override
    public String getId() {
      return ID;
    }

    @Override
    public String getName() {
      return "Failing";
    }

    @Override
    public String getDescription() {
      return "Always fails.";
    }

    @Override
    public List<String> getStockLabels() {
      return List.of("Traded stock");
    }

    @Override
    public TradingStrategy create(List<PriceHistory> histories) {
      throw new IllegalStateException("internal detail");
    }
  }

  /** In-memory stand-in for the stock list file. */
  private static class FakeListingDataAccess implements StockListingDataAccessInterface {
    private final List<StockListing> listings;
    private String failWith;
    private int requests;

    FakeListingDataAccess(List<StockListing> listings) {
      this.listings = listings;
    }

    @Override
    public List<StockListing> getListings() throws StockDataUnavailableException {
      requests++;
      if (failWith != null) {
        throw new StockDataUnavailableException(failWith);
      }
      return listings;
    }
  }

  /** In-memory stand-in for the Alpha Vantage data access object. */
  private static class FakePriceHistoryDataAccess implements PriceHistoryDataAccessInterface {
    private final Map<String, PriceHistory> histories = new HashMap<>();
    private final List<String> requestedSymbols = new ArrayList<>();
    private int requests;

    void put(PriceHistory history) {
      histories.put(history.getSymbol(), history);
    }

    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      requests++;
      requestedSymbols.add(symbol);
      final PriceHistory history = histories.get(symbol);
      if (history == null) {
        throw new StockDataUnavailableException("no data for " + symbol);
      }
      return history;
    }
  }

  /** Returns the given coin flips in order (all false once they run out). */
  private static class ScriptedRandom extends Random {
    private boolean[] flips = new boolean[0];
    private int used;

    @Override
    public boolean nextBoolean() {
      final boolean flip = used < flips.length && flips[used];
      used++;
      return flip;
    }
  }

  /** Remembers what the interactor sent so tests can check it. */
  private static class RecordingPresenter implements BacktestOutputBoundary {
    private BacktestOutputData output;
    private BacktestUnknownSymbolOutputData unknown;
    private String error;

    @Override
    public void prepareSuccessView(BacktestOutputData outputData) {
      output = outputData;
    }

    @Override
    public void prepareUnknownSymbolView(BacktestUnknownSymbolOutputData outputData) {
      unknown = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }
}
