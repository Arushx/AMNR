package app;

import interface_adapter.explain_movement.ExplainMovementController;
import interface_adapter.explain_movement.ExplainMovementPresenter;
import interface_adapter.explain_movement.ExplainMovementViewModel;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SimulatePriceController;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockState;
import interface_adapter.search_stock.SearchStockViewModel;
import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import use_case.explain_movement.ExplainMovementOutputData;
import use_case.search_stock.SearchStockInputBoundary;
import use_case.search_stock.SearchStockInputData;
import use_case.watchlist.WatchlistInputBoundary;
import use_case.watchlist.WatchlistInputData;
import view.ExplainMovementSection;
import view.WatchlistView;
import view.tui.Theme;

/**
 * Shows the Watchlist tab with the "Why did it move?" box filled in, using made-up data, so the
 * Use Case 4 UI can be seen without API keys. Run it like {@code Main}. Click "Explain this move":
 * the fake use case answers after one second with a made-up company "ACME".
 */
public final class ExplainMovementSectionDemo {

  /** The demo has no logged-in user, so the watchlist use case is never needed. */
  private static final WatchlistInputBoundary NO_WATCHLIST =
      new WatchlistInputBoundary() {
        @Override
        public void add(WatchlistInputData inputData) {}

        @Override
        public void remove(WatchlistInputData inputData) {}

        @Override
        public void view(WatchlistInputData inputData) {}
      };

  private ExplainMovementSectionDemo() {}

  /**
   * Opens the demo window.
   *
   * @param args unused
   */
  public static void main(String[] args) {
    SwingUtilities.invokeLater(ExplainMovementSectionDemo::show);
  }

  /** Search does nothing here; the demo shows a made-up stock instead. */
  private static final SearchStockInputBoundary NO_SEARCH =
      new SearchStockInputBoundary() {
        @Override
        public void execute(SearchStockInputData inputData) {
        }

        @Override
        public void switchToPairAnalysis(String symbol) {
        }
      };

  static JFrame show() {
    Theme.install();
    final SearchStockViewModel searchViewModel = new SearchStockViewModel();
    final WatchlistView watchlist =
        new WatchlistView(
            new SearchStockController(NO_SEARCH),
            searchViewModel,
            new WatchlistController(NO_WATCHLIST),
            new WatchlistViewModel(),
            new LoggedInViewModel(),
            new LogoutController(input -> { }),
            new SetPriceTargetController(input -> { }),
            new SimulatePriceController(input -> { }),
            new PriceAlertViewModel());

    final ExplainMovementViewModel viewModel = new ExplainMovementViewModel();
    final ExplainMovementPresenter presenter = new ExplainMovementPresenter(viewModel);
    final ExplainMovementController controller =
        new ExplainMovementController(input -> {
          sleep(1000);
          presenter.prepareSuccessView(madeUpResult());
          presenter.prepareSentimentSource("FinBERT");
        });
    watchlist.setExplainContent(
        new ExplainMovementSection(
            controller, viewModel, searchViewModel, watchlist::getSelectedRange));

    searchViewModel.setState(madeUpStock());
    searchViewModel.notifyStateChanged();

    final JFrame frame = new JFrame("Explain movement demo (made-up data)");
    frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    frame.setContentPane(watchlist);
    frame.setPreferredSize(new Dimension(1440, 900));
    frame.pack();
    frame.setLocationRelativeTo(null);
    frame.setVisible(true);
    return frame;
  }

  private static SearchStockState madeUpStock() {
    final SearchStockState state = new SearchStockState();
    state.setSymbol("ACME");
    state.setPriceText("$91.60");
    state.setChangeText("-1.20 (-1.29%)");
    state.setAsOfText("As of Nov 27, 2026");
    state.setUp(false);
    final List<String> dates = new ArrayList<>();
    final List<Double> closes = new ArrayList<>();
    double close = 100;
    for (int i = 0; i < 21; i++) {
      dates.add(LocalDate.of(2026, 10, 30).plusDays(i * 7 / 5).toString());
      close += i == 3 ? -6 : (i % 3 == 0 ? 0.8 : -0.4);
      closes.add(close);
    }
    state.setChartDateLabels(dates);
    state.setChartCloses(closes);
    state.setRangeChangeText("-8.40%");
    state.setHighText("$100.80");
    state.setLowText("$91.20");
    state.setRangeUp(false);
    return state;
  }

  private static ExplainMovementOutputData madeUpResult() {
    return new ExplainMovementOutputData(
        "ACME", "Acme Corp", LocalDate.of(2026, 10, 30), LocalDate.of(2026, 11, 27),
        100, 91.6, -8.4, "DOWN",
        "Acme Corp (ACME) fell 8.4% between Oct 30, 2026 and Nov 27, 2026, likely related to: "
            + "\"Acme shares slide after regulators open accounting probe\" [1] (Example Wire, "
            + "Nov 3) and \"Acme cuts full-year outlook as demand weakens\" [2] (Example News, "
            + "Nov 4). News in this period was mostly negative (7 of 11 articles).",
        List.of(
            new ExplainMovementOutputData.Source(
                "Acme shares slide after regulators open accounting probe", "Example Wire",
                "https://example.com/acme-probe", LocalDateTime.of(2026, 11, 3, 8, 15),
                "NEGATIVE"),
            new ExplainMovementOutputData.Source(
                "Acme cuts full-year outlook as demand weakens", "Example News",
                "https://example.com/acme-outlook", LocalDateTime.of(2026, 11, 4, 16, 40),
                "NEGATIVE")),
        "");
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
