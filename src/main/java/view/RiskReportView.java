package view;

import interface_adapter.risk_report.RiskReportController;
import interface_adapter.risk_report.RiskReportViewModel;
import interface_adapter.search_stock.SearchStockViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.HierarchyEvent;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import view.tui.LineChart;
import view.tui.Theme;
import view.tui.TuiPanel;

/**
 * The Risk subtab of Research (Use Case 8): how bumpy and risky the stock shown on the Watchlist
 * tab has been over its last 100 trading days.
 *
 * <p>It has no search of its own. When it comes on screen, it reads the stock shown on the
 * Watchlist tab from {@link SearchStockViewModel} (only listening, never changing it) and, if that
 * stock hasn't been analyzed yet, runs the use case on a background thread. Opening it again for
 * the same stock costs no API request. With no stock chosen, every tile shows "—".
 *
 * <p>Layout, top to bottom: a status line; three headline tiles (level, volatility, period);
 * eight metric tiles; the daily close and drawdown charts. All text comes from {@link
 * RiskReportViewModel}.
 */
public class RiskReportView extends JPanel {

  private final RiskReportController controller;
  private final RiskReportViewModel viewModel;
  private final SearchStockViewModel searchViewModel;

  private final JLabel statusLabel = Theme.label(" ", 13f, false, Theme.MUTED);

  private final JLabel levelValue = value();
  private final JLabel volatilityValue = value();
  private final JLabel periodValue = value();
  private final JLabel periodDetail = detail();
  private final JLabel volatilityDetail = detail();
  private final JLabel levelDetail = detail();

  private final JLabel maxDrawdownValue = value();
  private final JLabel maxDrawdownDetail = detail();
  private final JLabel currentDrawdownValue = value();
  private final JLabel currentDrawdownDetail = detail();
  private final JLabel underwaterValue = value();
  private final JLabel underwaterDetail = detail();
  private final JLabel valueAtRiskValue = value();
  private final JLabel valueAtRiskDetail = detail();
  private final JLabel bestDayValue = value();
  private final JLabel bestDayDetail = detail();
  private final JLabel worstDayValue = value();
  private final JLabel worstDayDetail = detail();
  private final JLabel upStreakValue = value();
  private final JLabel upStreakDetail = detail();
  private final JLabel downStreakValue = value();
  private final JLabel downStreakDetail = detail();

  private final LineChart priceChart = new LineChart(RiskReportViewModel.PRICE_CHART_EMPTY);
  private final LineChart drawdownChart =
      new LineChart(RiskReportViewModel.DRAWDOWN_CHART_EMPTY);

  private boolean running;
  /** The ticker whose report is shown or loading; null when none, or the last attempt failed. */
  private String analyzedSymbol;

  /**
   * Creates the subtab.
   *
   * @param controller runs the risk report use case
   * @param viewModel where the report arrives
   * @param searchViewModel the Watchlist tab's search result, to know which stock is shown
   */
  public RiskReportView(
      RiskReportController controller,
      RiskReportViewModel viewModel,
      SearchStockViewModel searchViewModel) {
    super(new BorderLayout(0, 16));
    this.controller = controller;
    this.viewModel = viewModel;
    this.searchViewModel = searchViewModel;
    setBackground(Theme.BG);
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

    final JPanel top = new JPanel(new BorderLayout(0, 16));
    top.setOpaque(false);
    top.add(buildStatusRow(), BorderLayout.NORTH);
    top.add(buildHeadlineTiles(), BorderLayout.CENTER);
    top.add(buildMetricTiles(), BorderLayout.SOUTH);
    add(top, BorderLayout.NORTH);
    add(buildCharts(), BorderLayout.CENTER);

    viewModel.addPropertyChangeListener(event -> SwingUtilities.invokeLater(this::refresh));
    searchViewModel.addListener(() -> SwingUtilities.invokeLater(this::analyzeIfShowing));
    // Fires whenever this view comes on screen: when its Research subtab is chosen, or when the
    // Research tab is opened with this subtab already chosen.
    addHierarchyListener(event -> {
      if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing()) {
        analyzeShownStock();
      }
    });
    refresh();
  }

  /**
   * Returns the name this subtab is registered under in the Research tab.
   *
   * @return the view name
   */
  public String getViewName() {
    return RiskReportViewModel.VIEW_NAME;
  }

  private JComponent buildStatusRow() {
    final TuiPanel panel = new TuiPanel();
    statusLabel.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
    panel.getContent().add(statusLabel, BorderLayout.CENTER);
    return panel;
  }

  private JComponent buildHeadlineTiles() {
    final JPanel tiles = new JPanel(new GridLayout(1, 3, 16, 0));
    tiles.setOpaque(false);
    levelDetail.setText(RiskReportViewModel.LEVEL_KEY_TEXT);
    volatilityDetail.setText(RiskReportViewModel.VOLATILITY_DETAIL);
    tiles.add(TuiPanel.tile(RiskReportViewModel.LEVEL_TITLE, levelValue, levelDetail));
    tiles.add(
        TuiPanel.tile(RiskReportViewModel.VOLATILITY_TITLE, volatilityValue, volatilityDetail));
    tiles.add(TuiPanel.tile(RiskReportViewModel.PERIOD_TITLE, periodValue, periodDetail));
    return tiles;
  }

  private JComponent buildMetricTiles() {
    final JPanel tiles = new JPanel(new GridLayout(2, 4, 16, 16));
    tiles.setOpaque(false);
    tiles.add(tile(RiskReportViewModel.MAX_DRAWDOWN_TITLE, maxDrawdownValue, maxDrawdownDetail));
    tiles.add(tile(RiskReportViewModel.CURRENT_DRAWDOWN_TITLE, currentDrawdownValue,
        currentDrawdownDetail));
    tiles.add(tile(RiskReportViewModel.DAYS_UNDERWATER_TITLE, underwaterValue, underwaterDetail));
    tiles.add(tile(RiskReportViewModel.VALUE_AT_RISK_TITLE, valueAtRiskValue, valueAtRiskDetail));
    tiles.add(tile(RiskReportViewModel.BEST_DAY_TITLE, bestDayValue, bestDayDetail));
    tiles.add(tile(RiskReportViewModel.WORST_DAY_TITLE, worstDayValue, worstDayDetail));
    tiles.add(tile(RiskReportViewModel.UP_STREAK_TITLE, upStreakValue, upStreakDetail));
    tiles.add(tile(RiskReportViewModel.DOWN_STREAK_TITLE, downStreakValue, downStreakDetail));
    return tiles;
  }

  private JComponent buildCharts() {
    priceChart.setMarkExtremes(true);
    priceChart.setPreferredSize(new Dimension(600, 220));
    drawdownChart.setReferenceLines(List.of(0.0));
    drawdownChart.setPreferredSize(new Dimension(600, 220));
    final TuiPanel price = new TuiPanel(RiskReportViewModel.PRICE_CHART_TITLE, null);
    price.getContent().add(padded(priceChart), BorderLayout.CENTER);
    final TuiPanel drawdown =
        new TuiPanel(
            RiskReportViewModel.DRAWDOWN_CHART_TITLE,
            Theme.label(RiskReportViewModel.DRAWDOWN_CHART_NOTE, 11f, false, Theme.MUTED));
    drawdown.getContent().add(padded(drawdownChart), BorderLayout.CENTER);
    final JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0));
    charts.setOpaque(false);
    charts.add(price);
    charts.add(drawdown);
    return charts;
  }

  /** Runs the report again only if this subtab is the one on screen. */
  private void analyzeIfShowing() {
    if (isShowing()) {
      analyzeShownStock();
    }
  }

  /**
   * Analyzes the stock shown on the Watchlist tab, unless it is already shown or loading here.
   * Runs the use case off the Swing thread, since it contacts the stock API.
   */
  private void analyzeShownStock() {
    final String symbol = watchlistSymbol();
    if (running || symbol.isEmpty() || symbol.equals(analyzedSymbol)) {
      refresh();
      return;
    }
    running = true;
    analyzedSymbol = symbol;
    showStatus(String.format(RiskReportViewModel.ANALYZING_TEXT, symbol), Theme.MUTED);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(symbol);
        return null;
      }

      @Override
      protected void done() {
        running = false;
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          analyzedSymbol = null;
          showStatus(RiskReportViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage(),
              Theme.DOWN);
          return;
        }
        if (viewModel.getError() != null) {
          // Try again the next time the subtab is opened, e.g. after the rate limit passes.
          analyzedSymbol = null;
        }
        refresh();
        // The Watchlist may have moved on to another stock while this one loaded. A failed stock
        // is not retried here, only the next time the subtab is opened.
        if (!symbol.equals(watchlistSymbol())) {
          analyzeIfShowing();
        }
      }
    }.execute();
  }

  /** Redraws everything from the view model. */
  private void refresh() {
    if (running) {
      return;
    }
    if (viewModel.getError() != null) {
      showStatus(viewModel.getError(), Theme.DOWN);
    } else if (!viewModel.getStatusText().isEmpty()) {
      showStatus(viewModel.getStatusText(), Theme.MUTED);
    } else {
      showStatus(RiskReportViewModel.NO_STOCK_TEXT, Theme.MUTED);
    }

    levelValue.setText(viewModel.getLevelText());
    levelValue.setForeground(levelColor(viewModel.getLevelKey()));
    volatilityValue.setText(viewModel.getVolatilityText());
    periodValue.setText(viewModel.getPeriodText());
    periodDetail.setText(blankAsSpace(viewModel.getPeriodDetail()));

    show(maxDrawdownValue, maxDrawdownDetail, viewModel.getMaxDrawdownText(),
        viewModel.getMaxDrawdownDetail());
    show(currentDrawdownValue, currentDrawdownDetail, viewModel.getCurrentDrawdownText(),
        viewModel.getCurrentDrawdownDetail());
    show(underwaterValue, underwaterDetail, viewModel.getDaysUnderwaterText(),
        viewModel.getDaysUnderwaterDetail());
    show(valueAtRiskValue, valueAtRiskDetail, viewModel.getValueAtRiskText(),
        viewModel.getValueAtRiskDetail());
    show(bestDayValue, bestDayDetail, viewModel.getBestDayText(), viewModel.getBestDayDetail());
    show(worstDayValue, worstDayDetail, viewModel.getWorstDayText(),
        viewModel.getWorstDayDetail());
    show(upStreakValue, upStreakDetail, viewModel.getUpStreakText(), viewModel.getStreakDetail());
    show(downStreakValue, downStreakDetail, viewModel.getDownStreakText(),
        viewModel.getStreakDetail());
    upStreakValue.setForeground(hasValue(viewModel.getUpStreakText()) ? Theme.UP : Theme.TEXT);
    downStreakValue.setForeground(
        hasValue(viewModel.getDownStreakText()) ? Theme.DOWN : Theme.TEXT);

    priceChart.setSeries(viewModel.getChartDateLabels(), viewModel.getCloses(), Theme.ACCENT);
    drawdownChart.setSeries(viewModel.getChartDateLabels(), viewModel.getDrawdowns(), Theme.DOWN);
  }

  private String watchlistSymbol() {
    final String symbol = searchViewModel.getState().getSymbol();
    return symbol == null ? "" : symbol.trim();
  }

  private void showStatus(String text, Color color) {
    statusLabel.setText(text);
    statusLabel.setForeground(color);
  }

  /** Sets a tile's value and detail; losses are red and gains green. */
  private static void show(JLabel value, JLabel detail, String valueText, String detailText) {
    value.setText(valueText);
    value.setForeground(
        valueText.startsWith("-") ? Theme.DOWN : valueText.startsWith("+") ? Theme.UP
            : Theme.TEXT);
    detail.setText(blankAsSpace(detailText));
  }

  private static boolean hasValue(String text) {
    return !text.isEmpty() && !RiskReportViewModel.NO_VALUE.equals(text);
  }

  private static Color levelColor(String levelKey) {
    switch (levelKey) {
      case "LOW":
        return Theme.UP;
      case "MODERATE":
        return Theme.SERIES_B;
      case "HIGH":
        return Theme.DOWN;
      default:
        return Theme.TEXT;
    }
  }

  /** An empty label collapses; a space keeps every tile the same height. */
  private static String blankAsSpace(String text) {
    return text == null || text.isEmpty() ? " " : text;
  }

  private static TuiPanel tile(String title, JLabel value, JLabel detail) {
    return TuiPanel.tile(title, value, detail);
  }

  private static JLabel value() {
    return Theme.label(RiskReportViewModel.NO_VALUE, 22f, false, Theme.TEXT);
  }

  private static JLabel detail() {
    return Theme.label(" ", 11.5f, false, Theme.MUTED);
  }

  private static JComponent padded(JComponent chart) {
    final JPanel box = new JPanel(new BorderLayout());
    box.setOpaque(false);
    box.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
    box.add(chart, BorderLayout.CENTER);
    return box;
  }
}
