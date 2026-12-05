package use_case.backtest;

import entity.PriceHistory;
import entity.StockDirectory;
import entity.StockListing;
import entity.backtesting.BacktestResult;
import entity.backtesting.TradingStrategy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;
import use_case.strategy.StrategyFactory;

/**
 * Runs the chosen strategy over its stocks' recent daily prices (paper trading: one share at a
 * time, no budget) and reports its return next to buying and holding.
 *
 * <p>It handles every strategy the same way: the strategy's {@link StrategyFactory} says how many
 * stocks it needs, and this class checks, looks up and fetches one ticker per stock. Before
 * fetching any prices it checks the symbols against the list of known stocks, so a typo costs no
 * API request and the user is told exactly which symbol is wrong.
 *
 * <p>Depends only on abstractions: it gets data through {@link StockListingDataAccessInterface}
 * and {@link PriceHistoryDataAccessInterface} and reports through {@link BacktestOutputBoundary}.
 */
public class BacktestInteractor implements BacktestInputBoundary {

  private final Map<String, StrategyFactory> strategies;
  private final StockListingDataAccessInterface listingDataAccess;
  private final PriceHistoryDataAccessInterface priceHistoryDataAccess;
  private final BacktestOutputBoundary presenter;
  private StockDirectory directory;

  /**
   * Creates the interactor.
   *
   * @param strategies the strategies the user can choose from, keyed by their ids
   * @param listingDataAccess provides every known stock, used to check the symbols exist
   * @param priceHistoryDataAccess provides each stock's daily price history
   * @param presenter receives the result
   */
  public BacktestInteractor(
      Map<String, StrategyFactory> strategies,
      StockListingDataAccessInterface listingDataAccess,
      PriceHistoryDataAccessInterface priceHistoryDataAccess,
      BacktestOutputBoundary presenter) {
    this.strategies = Map.copyOf(strategies);
    this.listingDataAccess = listingDataAccess;
    this.priceHistoryDataAccess = priceHistoryDataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(BacktestInputData inputData) {
    final String strategyId = inputData.getStrategyId();
    final StrategyFactory factory = strategyId == null ? null : strategies.get(strategyId);

    if (factory == null) {
      presenter.prepareFailView("Choose a strategy to backtest.");
      return;
    }

    final List<String> labels = factory.getStockLabels();
    final List<String> tickers = normalize(inputData.getTickers());
    if (tickers.size() != labels.size()) {
      presenter.prepareFailView("Enter one ticker symbol for each stock.");
      return;
    }
    for (int i = 0; i < tickers.size(); i++) {
      if (tickers.get(i).isEmpty()) {
        presenter.prepareFailView(
            "Enter a ticker symbol for the " + labels.get(i).toLowerCase(Locale.ROOT) + ".");
        return;
      }
    }
    if (new HashSet<>(tickers).size() != tickers.size()) {
      presenter.prepareFailView("Choose different stocks.");
      return;
    }

    try {
      final List<StockListing> listings = lookUp(tickers);
      if (listings.contains(null)) {
        final List<Boolean> unknown = new ArrayList<>();
        for (StockListing listing : listings) {
          unknown.add(listing == null);
        }
        presenter.prepareUnknownSymbolView(new BacktestUnknownSymbolOutputData(tickers, unknown));
        return;
      }

      final List<PriceHistory> histories = new ArrayList<>();
      for (String ticker : tickers) {
        histories.add(priceHistoryDataAccess.getDailyHistory(ticker));
      }
      final TradingStrategy strategy = factory.create(histories);
      final List<Double> closes = strategy.getCloses();
      if (closes.size() < 2) {
        presenter.prepareFailView(
            "Not enough price history to backtest " + String.join(" and ", tickers) + ".");
        return;
      }
      final BacktestResult result =
          new BacktestResult(strategy.getTrades(), closes.get(0), closes.get(closes.size() - 1));
      final List<String> names = new ArrayList<>();
      for (StockListing listing : listings) {
        names.add(listing.getName());
      }
      final List<LocalDate> dates = strategy.getDates();
      presenter.prepareSuccessView(
          new BacktestOutputData(
              factory.getId(),
              factory.getName(),
              tickers,
              names,
              dates.get(0),
              dates.get(dates.size() - 1),
              dates.size(),
              result.getTotalReturn(),
              result.getBuyAndHoldReturn(),
              result.getTradeCount(),
              result.getWinningTradeCount(),
              result.getWinRate()));
    } catch (StockDataUnavailableException e) {
      presenter.prepareFailView(e.getMessage());
    } catch (IllegalArgumentException | IllegalStateException e) {
      presenter.prepareFailView(
          "Cannot backtest " + String.join(" and ", tickers) + ": " + e.getMessage());
    }
  }

  /** Finds each ticker's stock; an unknown ticker gives null in its place. */
  private List<StockListing> lookUp(List<String> tickers) throws StockDataUnavailableException {
    final StockDirectory stocks = getDirectory();
    final List<StockListing> listings = new ArrayList<>();
    for (String ticker : tickers) {
      listings.add(stocks.findBySymbol(ticker));
    }
    return listings;
  }

  /** Loads the list of known stocks on first use and keeps it for later requests. */
  private StockDirectory getDirectory() throws StockDataUnavailableException {
    if (directory == null) {
      directory = new StockDirectory(listingDataAccess.getListings());
    }
    return directory;
  }

  private static List<String> normalize(List<String> tickers) {
    final List<String> result = new ArrayList<>();
    for (String ticker : tickers) {
      result.add(ticker.trim().toUpperCase(Locale.ROOT));
    }
    return result;
  }
}
