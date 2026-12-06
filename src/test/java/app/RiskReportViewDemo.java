package app;

import entity.PriceHistory;
import entity.PricePoint;
import entity.StockListing;
import interface_adapter.risk_report.RiskReportController;
import interface_adapter.risk_report.RiskReportPresenter;
import interface_adapter.risk_report.RiskReportViewModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import use_case.PriceHistoryDataAccessInterface;
import use_case.StockDataUnavailableException;
import use_case.StockListingDataAccessInterface;
import use_case.risk_report.RiskReportInteractor;
import view.RiskReportView;
import view.tui.Theme;

/**
 * Opens the Risk subtab on its own, without an API key, to try its layout and behaviour by hand.
 *
 * <p>The real presenter and interactor run on a fake stock list and made-up prices (100 trading
 * days of a seeded random walk), so every number on screen is consistent. Type ACME, CALM or WILD
 * and press Analyze. NOPE is not a known ticker and TINY has too little data, to see the error
 * line. Not a test; run its {@code main} method.
 */
public final class RiskReportViewDemo {

  private RiskReportViewDemo() {
  }

  /**
   * Opens the demo window.
   *
   * @param args unused
   */
  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> show().setVisible(true));
  }

  static JFrame show() {
    Theme.install();
    final RiskReportViewModel viewModel = new RiskReportViewModel();
    final RiskReportController controller =
        new RiskReportController(
            new RiskReportInteractor(
                new FakeListings(), new FakePrices(), new RiskReportPresenter(viewModel)));

    final JFrame frame = new JFrame("Risk subtab demo");
    frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    frame.getContentPane().add(new RiskReportView(controller, viewModel), BorderLayout.CENTER);
    frame.setPreferredSize(new Dimension(1440, 900));
    frame.pack();
    frame.setLocationRelativeTo(null);
    return frame;
  }

  /** Builds weekday closes from a seeded random walk with the given daily swing (in %). */
  private static PriceHistory walk(String symbol, int days, double start, double swing, long seed) {
    final Random random = new Random(seed);
    final List<PricePoint> points = new ArrayList<>();
    LocalDate day = LocalDate.of(2026, 7, 13);
    double close = start;
    while (points.size() < days) {
      if (day.getDayOfWeek() != DayOfWeek.SATURDAY && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
        points.add(new PricePoint(day, close, close, close, close, 1_000_000));
        close *= 1 + (random.nextGaussian() * swing + 0.05) / 100;
      }
      day = day.plusDays(1);
    }
    return new PriceHistory(symbol, points);
  }

  /** A short stock list instead of the downloaded CSV. */
  private static final class FakeListings implements StockListingDataAccessInterface {
    @Override
    public List<StockListing> getListings() {
      return List.of(
          new StockListing("ACME", "Acme Corp", "NYSE"),
          new StockListing("CALM", "Calm Utilities Inc", "NYSE"),
          new StockListing("WILD", "Wild Biotech Inc", "NASDAQ"),
          new StockListing("TINY", "Tiny Inc", "NASDAQ"));
    }
  }

  /** Made-up prices; waits half a second so the "Analyzing" line can be seen. */
  private static final class FakePrices implements PriceHistoryDataAccessInterface {
    @Override
    public PriceHistory getDailyHistory(String symbol) throws StockDataUnavailableException {
      try {
        Thread.sleep(500);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
      switch (symbol) {
        case "ACME":
          return walk(symbol, 100, 182.40, 1.8, 7);
        case "CALM":
          return walk(symbol, 100, 64.10, 0.6, 11);
        case "WILD":
          return walk(symbol, 100, 23.75, 4.2, 3);
        case "TINY":
          return walk(symbol, 12, 5.00, 2.0, 5);
        default:
          throw new StockDataUnavailableException("No prices for " + symbol);
      }
    }
  }
}
