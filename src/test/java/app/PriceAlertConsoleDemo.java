package app;

import data_access.AlphaVantageClient;
import data_access.AlphaVantageParser;
import data_access.AlphaVantageStockDataAccessObject;
import data_access.CachingPriceHistoryDataAccessObject;
import data_access.FileStockListingDataAccessObject;
import data_access.InMemoryPriceSimulationDataAccessObject;
import entity.PriceHistory;
import entity.PricePoint;
import interface_adapter.price_alert.PriceAlertState;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SetPriceTargetPresenter;
import interface_adapter.price_alert.SimulatePriceController;
import interface_adapter.price_alert.SimulatePricePresenter;
import interface_adapter.ViewManagerModel;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockPresenter;
import interface_adapter.search_stock.SearchStockState;
import interface_adapter.search_stock.SearchStockViewModel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.search_stock.SearchStockInteractor;
import use_case.set_price_target.SetPriceTargetInteractor;
import use_case.simulate_price.SimulatePriceInteractor;

/**
 * A developer tool for trying the price target notification before the Swing view exists.
 *
 * <p>It builds the real engine for Search Stock, Set Price Target and Simulate Price, with the
 * shared history cache between them, and stands in for the view: it reads commands from the
 * keyboard and prints the view models' state. A background clock plays the role of the Swing
 * timer: it calls {@code advance()} once per tick while the replay is running.
 *
 * <ul>
 *   <li>With ALPHA_VANTAGE_API_KEY set: real data. Each search uses 2 of the 25 daily requests;
 *       setting a target afterwards uses none, because the history comes from the cache.
 *   <li>Without it: offline mode. "Searching" a symbol makes up a 100-day history for it (the
 *       same one every run), so there is something long enough to replay.
 * </ul>
 *
 * <p>Optional argument: milliseconds per replayed day (default 1000).
 *
 * <p>Lives in src/test so it never ships with the app.
 */
public class PriceAlertConsoleDemo {

  private static final Object LOCK = new Object();

  public static void main(String[] args) {
    final long msPerDay = args.length > 0 ? Long.parseLong(args[0]) : 1000;
    final String apiKey = System.getenv("ALPHA_VANTAGE_API_KEY");
    final boolean online = apiKey != null && !apiKey.isBlank();

    // Search stores each history it fetches in this cache; Set Price Target reads it back.
    final CachingPriceHistoryDataAccessObject historyCache;
    final SearchStockViewModel searchViewModel = new SearchStockViewModel();
    final SearchStockController searchController;
    if (online) {
      final AlphaVantageClient client = new AlphaVantageClient(apiKey);
      final AlphaVantageParser parser = new AlphaVantageParser();
      final AlphaVantageStockDataAccessObject stockData =
          new AlphaVantageStockDataAccessObject(client, parser);
      historyCache = new CachingPriceHistoryDataAccessObject(stockData);
      searchController =
          new SearchStockController(
              new SearchStockInteractor(
                  new FileStockListingDataAccessObject(
                      Path.of("data", "listing_status.csv"), client, parser),
                  stockData,
                  historyCache,
                  new SearchStockPresenter(
                    searchViewModel, new ViewManagerModel(), new PairAnalysisViewModel())));
      searchViewModel.addPropertyChangeListener(event -> printSearch(searchViewModel.getState()));
    } else {
      historyCache = new CachingPriceHistoryDataAccessObject(new MadeUpHistory());
      searchController = null;
    }

    // Price alert engine, as AppBuilder.addPriceAlertUseCase() will build it.
    final PriceAlertViewModel alertViewModel = new PriceAlertViewModel();
    final InMemoryPriceSimulationDataAccessObject simulations =
        new InMemoryPriceSimulationDataAccessObject();
    final SetPriceTargetController targetController =
        new SetPriceTargetController(
            new SetPriceTargetInteractor(
                historyCache, simulations, new SetPriceTargetPresenter(alertViewModel)));
    final SimulatePriceController simulateController =
        new SimulatePriceController(
            new SimulatePriceInteractor(simulations, new SimulatePricePresenter(alertViewModel)));
    alertViewModel.addPropertyChangeListener(event -> printAlert(alertViewModel.getState()));

    // Stand-in for the Swing timer: advance one day per tick while the replay is running.
    final ScheduledExecutorService clock = Executors.newSingleThreadScheduledExecutor(r -> {
      final Thread thread = new Thread(r, "replay-clock");
      thread.setDaemon(true);
      return thread;
    });
    clock.scheduleAtFixedRate(
        () -> {
          synchronized (LOCK) {
            if (alertViewModel.getState().isRunning()) {
              simulateController.advance();
            }
          }
        },
        msPerDay,
        msPerDay,
        TimeUnit.MILLISECONDS);

    System.out.println(online
        ? "ONLINE: real Alpha Vantage data (2 requests per search, none per target)."
        : "OFFLINE: no API key set, so each symbol gets a made-up 100-day history.");
    printHelp(msPerDay);

    final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8);
    String symbol = "";
    while (in.hasNextLine()) {
      final String[] words = in.nextLine().trim().split("\\s+");
      final String command = words[0].toLowerCase(Locale.ROOT);
      synchronized (LOCK) {
        switch (command) {
          case "s":
          case "search":
            if (words.length < 2) {
              System.out.println("  usage: s AAPL");
              break;
            }
            symbol = words[1].toUpperCase(Locale.ROOT);
            if (online) {
              searchController.execute(symbol);
              symbol = searchViewModel.getState().getSymbol();
            } else {
              printMadeUp(historyCache, symbol);
            }
            break;
          case "up":
          case "down":
            if (words.length < 2) {
              System.out.println("  usage: " + command + " 110");
              break;
            }
            targetController.execute(symbol, words[1], command.equals("up"));
            break;
          case "p":
            simulateController.pause();
            break;
          case "r":
            simulateController.resume();
            break;
          case "n":
            // Step one day by hand: resume, advance, and pause again if still running.
            simulateController.resume();
            simulateController.advance();
            if (alertViewModel.getState().isRunning()) {
              simulateController.pause();
            }
            break;
          case "q":
          case "quit":
            clock.shutdownNow();
            return;
          case "":
            break;
          default:
            printHelp(msPerDay);
        }
      }
    }
    clock.shutdownNow();
  }

  private static void printHelp(long msPerDay) {
    System.out.println("Commands:");
    System.out.println("  s AAPL     search a stock (its history is cached for the target)");
    System.out.println("  up 110     alert when the searched stock rises to $110");
    System.out.println("  down 90    alert when it falls to $90");
    System.out.println("  p / r      pause / resume the replay");
    System.out.println("  n          step one day while paused");
    System.out.println("  q          quit");
    System.out.println("The replay advances one day every " + msPerDay + " ms while running.");
  }

  private static void printSearch(SearchStockState state) {
    if (state.getError() != null) {
      System.out.println("  ERROR: " + state.getError());
      return;
    }
    if (!state.getMatchLabels().isEmpty()) {
      System.out.println("  That's a name search; search a ticker instead, e.g. one of:");
      for (String label : state.getMatchLabels()) {
        System.out.println("    " + label);
      }
      return;
    }
    System.out.println("  " + state.getSymbol() + "  " + state.getPriceText()
        + "  (" + state.getAsOfText() + ")");
    printRange(state.getChartDateLabels(), state.getChartCloses());
  }

  private static void printMadeUp(PriceHistoryDataAccessInterface history, String symbol) {
    try {
      final PriceHistory prices = history.getDailyHistory(symbol);
      final List<LocalDate> dates = new ArrayList<>();
      final List<Double> closes = new ArrayList<>();
      for (PricePoint point : prices.getPoints()) {
        dates.add(point.getDate());
        closes.add(point.getClose());
      }
      System.out.println("  " + symbol + "  (made-up history)");
      printRange(dates, closes);
    } catch (StockDataUnavailableException e) {
      System.out.println("  ERROR: " + e.getMessage());
    }
  }

  private static void printRange(List<?> dates, List<Double> closes) {
    final int n = closes.size();
    System.out.printf(
        Locale.US,
        "  %d days, %s to %s. Replay starts at close %.2f; lowest %.2f, highest %.2f.%n",
        n,
        dates.get(0),
        dates.get(n - 1),
        closes.get(0),
        Collections.min(closes),
        Collections.max(closes));
    System.out.println("  Now set a target: 'up <price>' or 'down <price>'.");
  }

  private static void printAlert(PriceAlertState state) {
    if (state.getError() != null) {
      System.out.println("  ERROR: " + state.getError());
      return;
    }
    if (state.getRangeText().isEmpty()) {
      // A new target: the replay sits on its starting day.
      System.out.println("  " + state.getTargetText());
    }
    System.out.printf(
        "  %-14s %-13s close %-10s %-42s %-9s %s%n",
        state.getDayText(),
        state.getDateText(),
        state.getCloseText(),
        state.getRangeText(),
        state.getStatusText(),
        state.getHitCountText());
    if (state.getNotification() != null) {
      System.out.println();
      System.out.println("  *** ALERT: " + state.getNotification() + " ***");
      if (!state.isFinished()) {
        System.out.println("  Replay paused. Type 'r' to resume.");
      }
      System.out.println();
    } else if (state.isFinished()) {
      System.out.println("  Replay finished. Set a new target with 'up' or 'down'.");
    }
  }

  /**
   * Makes up 100 trading days for any symbol: a random walk starting at $100, with an occasional
   * overnight jump so gap hits happen too. The same symbol always gets the same history.
   */
  private static class MadeUpHistory implements PriceHistoryDataAccessInterface {

    @Override
    public PriceHistory getDailyHistory(String symbol) {
      final String key = symbol.trim().toUpperCase(Locale.ROOT);
      final Random random = new Random(key.hashCode());
      final List<LocalDate> dates = tradingDays(100);
      final List<PricePoint> points = new ArrayList<>();
      double previousClose = 100;
      for (LocalDate date : dates) {
        final double gap = random.nextDouble() < 0.1 ? random.nextGaussian() * 0.04 : 0;
        final double open = round(previousClose * (1 + gap + random.nextGaussian() * 0.003));
        final double close = round(open * (1 + random.nextGaussian() * 0.015));
        final double high = round(Math.max(open, close) * (1 + random.nextDouble() * 0.01));
        final double low = round(Math.min(open, close) * (1 - random.nextDouble() * 0.01));
        points.add(new PricePoint(date, open, high, low, close, 1_000_000));
        previousClose = close;
      }
      return new PriceHistory(key, points);
    }

    private static List<LocalDate> tradingDays(int count) {
      final List<LocalDate> days = new ArrayList<>();
      LocalDate day = LocalDate.of(2026, 11, 13);
      while (days.size() < count) {
        if (day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
          days.add(0, day);
        }
        day = day.minusDays(1);
      }
      return days;
    }

    private static double round(double price) {
      return Math.round(price * 100) / 100.0;
    }
  }
}
