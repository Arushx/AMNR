package view;

import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SimulatePriceController;
import interface_adapter.search_stock.SearchStockController;
import interface_adapter.search_stock.SearchStockState;
import interface_adapter.search_stock.SearchStockViewModel;
import interface_adapter.search_stock.SearchStockViewModelListener;
import interface_adapter.watchlist.WatchlistController;
import interface_adapter.watchlist.WatchlistViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import view.tui.LineChart;
import view.tui.Shortcuts;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Tab 1: the watchlist and stock search. The user types a ticker or company name; a single
 * match shows its quote and price chart, several matches open a list to pick from.
 *
 * <p>The sidebar lists the logged-in user's saved stocks; clicking one shows it, and the detail
 * card's star button adds or removes the shown stock. The price alert panel
 * ({@link PriceAlertPanel}) replays the shown stock against a target, which is drawn on the chart
 * as a dashed line. The news explanation is laid out but empty until its use case exists. The view
 * only reads {@link SearchStockViewModel}, {@link WatchlistViewModel}, {@link LoggedInViewModel}
 * and {@link PriceAlertViewModel}, and calls the controllers.
 */
public class WatchlistView extends JPanel
    implements SearchStockViewModelListener, PropertyChangeListener {

  /** The card name of this tab. */
  public static final String VIEW_NAME = "watchlist";

  private static final String CARD_EMPTY = "empty";
  private static final String CARD_STOCK = "stock";

  private final SearchStockController controller;
  private final SearchStockViewModel viewModel;
  private final Consumer<String> openInResearch;
  private final WatchlistController watchlistController;
  private final WatchlistViewModel watchlistViewModel;
  private final LoggedInViewModel loggedInViewModel;

  private final JLabel watchlistCount = Theme.label("", 12f, false, Theme.MUTED);
  private final CardLayout watchlistCards = new CardLayout();
  private final JPanel watchlistBody = new JPanel(watchlistCards);
  private final JPanel watchlistRows = new JPanel();
  private final JLabel watchlistMessage =
      Theme.label(WatchlistViewModel.NO_MESSAGE, 12f, false, Theme.MUTED);
  private final JLabel signedInLabel = Theme.label("", 12f, false, Theme.MUTED);
  private final TuiButton watchButton =
      new TuiButton(WatchlistViewModel.ADD_LABEL, TuiButton.Style.GHOST);

  private final JTextField searchField = new JTextField();
  private final JPanel searchBox = new JPanel(new BorderLayout(10, 0));
  private final JLabel searchMessage =
      Theme.label(SearchStockViewModel.NO_MESSAGE, 12f, false, Theme.MUTED);
  private final JPopupMenu matchesMenu = new JPopupMenu();

  private final CardLayout detailCards = new CardLayout();
  private final JPanel detail = new JPanel(detailCards);
  private final JLabel symbolLabel = Theme.label("", 24f, true, Theme.TEXT);
  private final JLabel priceLabel = Theme.label("", 34f, false, Theme.TEXT);
  private final JLabel changeLabel = Theme.label("", 15f, false, Theme.UP);
  private final JLabel asOfLabel = Theme.label("", 12f, false, Theme.MUTED);

  private final Map<String, TuiButton> pills = new LinkedHashMap<>();
  private final JLabel rangeChange = Theme.label("", 12f, false, Theme.TEXT);
  private final JLabel highLabel = Theme.label("", 12f, false, Theme.TEXT);
  private final JLabel lowLabel = Theme.label("", 12f, false, Theme.TEXT);
  private final LineChart chart = new LineChart(SearchStockViewModel.CHART_EMPTY);
  private final PriceAlertPanel priceAlertPanel;

  /** The range button the user last chose; new searches show this range too. */
  private String selectedRange = SearchStockViewModel.DEFAULT_RANGE;
  private boolean running;
  /** The "Why did it move?" box, kept so another use case can fill it (setExplainContent). */
  private TuiPanel explainBox;

  /**
   * Creates the tab and registers it with its view model.
   *
   * @param controller starts a stock search
   * @param viewModel the search result to display
   * @param openInResearch called with a ticker when the user wants to compare it in Research
   * @param watchlistController adds, removes and loads saved stocks
   * @param watchlistViewModel the logged-in user's saved stocks
   * @param loggedInViewModel who is logged in; the watchlist reloads when it changes
   * @param logout called when the user presses LOG OUT
   * @param setTargetController starts a price alert replay
   * @param simulateController advances, pauses and resumes the replay
   * @param priceAlertViewModel the replay to display
   */
  public WatchlistView(
      SearchStockController controller,
      SearchStockViewModel viewModel,
      Consumer<String> openInResearch,
      WatchlistController watchlistController,
      WatchlistViewModel watchlistViewModel,
      LoggedInViewModel loggedInViewModel,
      Runnable logout,
      SetPriceTargetController setTargetController,
      SimulatePriceController simulateController,
      PriceAlertViewModel priceAlertViewModel) {
    super(new BorderLayout(16, 16));
    this.controller = controller;
    this.viewModel = viewModel;
    this.openInResearch = openInResearch;
    this.watchlistController = watchlistController;
    this.watchlistViewModel = watchlistViewModel;
    this.loggedInViewModel = loggedInViewModel;
    viewModel.addListener(this);
    watchlistViewModel.addPropertyChangeListener(this);
    loggedInViewModel.addPropertyChangeListener(this);
    priceAlertPanel =
        new PriceAlertPanel(
            setTargetController,
            simulateController,
            priceAlertViewModel,
            () -> viewModel.getState().getSymbol(),
            this::showAlertOnChart);

    setBackground(Theme.BG);
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildWatchlist(logout), BorderLayout.WEST);

    final JPanel main = new JPanel(new BorderLayout(0, 16));
    main.setOpaque(false);
    main.add(buildSearch(), BorderLayout.NORTH);
    main.add(buildDetail(), BorderLayout.CENTER);
    main.add(buildBottomRow(), BorderLayout.SOUTH);
    add(main, BorderLayout.CENTER);

    bindSlashToSearch();
  }

  private JComponent buildWatchlist(Runnable logout) {
    final TuiPanel panel = new TuiPanel(WatchlistViewModel.TITLE, watchlistCount);
    watchlistCount.setText(watchlistViewModel.getCountText());

    final JPanel empty = new JPanel(new BorderLayout());
    empty.setOpaque(false);
    empty.add(TuiPanel.emptyState(WatchlistViewModel.EMPTY_TEXT), BorderLayout.NORTH);
    watchlistRows.setOpaque(false);
    watchlistRows.setLayout(new BoxLayout(watchlistRows, BoxLayout.Y_AXIS));
    final JPanel rowsHolder = new JPanel(new BorderLayout());
    rowsHolder.setOpaque(false);
    rowsHolder.add(watchlistRows, BorderLayout.NORTH);
    final JScrollPane scroll = new JScrollPane(rowsHolder);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    watchlistBody.setOpaque(false);
    watchlistBody.add(empty, CARD_EMPTY);
    watchlistBody.add(scroll, CARD_STOCK);
    panel.getContent().add(watchlistBody, BorderLayout.CENTER);

    final TuiButton logoutButton =
        new TuiButton(WatchlistViewModel.LOGOUT_LABEL, TuiButton.Style.GHOST);
    logoutButton.addActionListener(event -> logout.run());
    final JPanel account = new JPanel(new BorderLayout(8, 0));
    account.setOpaque(false);
    account.add(signedInLabel, BorderLayout.CENTER);
    account.add(logoutButton, BorderLayout.EAST);
    final JPanel footer = new JPanel(new BorderLayout(0, 8));
    footer.setOpaque(false);
    footer.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(10, 16, 12, 16)));
    footer.add(watchlistMessage, BorderLayout.NORTH);
    footer.add(account, BorderLayout.CENTER);
    panel.getContent().add(footer, BorderLayout.SOUTH);

    panel.setPreferredSize(new Dimension(300, 10));
    return panel;
  }

  private JComponent buildSearch() {
    searchBox.setBackground(Theme.PANEL);
    searchBox.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER),
            BorderFactory.createEmptyBorder(0, 14, 0, 10)));
    searchField.setFont(Theme.font(15f, false));
    searchField.setForeground(Theme.TEXT);
    searchField.setCaretColor(Theme.TEXT);
    searchField.setBackground(Theme.PANEL);
    searchField.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
    searchField.setToolTipText(SearchStockViewModel.SEARCH_TOOLTIP);
    searchField.addActionListener(event -> runSearch(searchField.getText()));
    searchBox.add(searchField, BorderLayout.CENTER);
    final JLabel enter = Theme.label(SearchStockViewModel.SEARCH_KEY_HINT, 11f, false, Theme.MUTED);
    enter.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    searchBox.add(enter, BorderLayout.EAST);

    final JPanel column = new JPanel(new BorderLayout(0, 6));
    column.setOpaque(false);
    column.add(searchBox, BorderLayout.CENTER);
    column.add(searchMessage, BorderLayout.SOUTH);
    return column;
  }

  private JComponent buildDetail() {
    final TuiPanel panel = new TuiPanel();
    detail.setOpaque(false);
    detail.add(
        TuiPanel.emptyState(SearchStockViewModel.DETAIL_EMPTY_TEXT),
        CARD_EMPTY);
    detail.add(buildStockCard(), CARD_STOCK);
    panel.getContent().add(detail, BorderLayout.CENTER);
    return panel;
  }

  private JComponent buildStockCard() {
    final JPanel card = new JPanel(new BorderLayout(0, 16));
    card.setOpaque(false);
    card.setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));

    final JPanel quote = new JPanel();
    quote.setOpaque(false);
    quote.setLayout(new BoxLayout(quote, BoxLayout.Y_AXIS));
    final JPanel priceRow = TuiPanel.row(12, priceLabel, changeLabel);
    for (JComponent part : new JComponent[] {symbolLabel, priceRow, asOfLabel}) {
      part.setAlignmentX(Component.LEFT_ALIGNMENT);
      quote.add(part);
      quote.add(Box.createVerticalStrut(4));
    }

    watchButton.setToolTipText(WatchlistViewModel.ADD_TOOLTIP);
    watchButton.addActionListener(event -> toggleWatched());
    final TuiButton compare =
        new TuiButton(SearchStockViewModel.COMPARE_LABEL, TuiButton.Style.GHOST);
    compare.addActionListener(event -> openInResearch.accept(symbolLabel.getText()));
    final JPanel actions = TuiPanel.row(8, watchButton, compare);
    final JPanel actionsHolder = new JPanel(new BorderLayout());
    actionsHolder.setOpaque(false);
    actionsHolder.add(actions, BorderLayout.SOUTH);

    final JPanel header = new JPanel(new BorderLayout(32, 0));
    header.setOpaque(false);
    header.add(quote, BorderLayout.WEST);
    header.add(actionsHolder, BorderLayout.EAST);
    card.add(header, BorderLayout.NORTH);

    final JPanel chartArea = new JPanel(new BorderLayout(0, 12));
    chartArea.setOpaque(false);
    chartArea.add(buildRangeRow(), BorderLayout.NORTH);
    chart.setMarkExtremes(true);
    chartArea.add(chart, BorderLayout.CENTER);
    card.add(chartArea, BorderLayout.CENTER);
    return card;
  }

  private JComponent buildRangeRow() {
    final JPanel group = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
    group.setBackground(Theme.BG);
    group.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    for (String range : SearchStockViewModel.RANGE_LABELS) {
      final TuiButton pill = new TuiButton(range, TuiButton.Style.PILL);
      pill.setActive(range.equals(selectedRange));
      pill.addActionListener(event -> selectRange(range));
      pills.put(range, pill);
      group.add(pill);
    }

    final JPanel stats =
        TuiPanel.row(
            16,
            Theme.label(SearchStockViewModel.RANGE_CHANGE_CAPTION, 12f, false, Theme.MUTED),
            rangeChange,
            Theme.label(SearchStockViewModel.HIGH_CAPTION, 12f, false, Theme.MUTED),
            highLabel,
            Theme.label(SearchStockViewModel.LOW_CAPTION, 12f, false, Theme.MUTED),
            lowLabel);

    final JPanel row = new JPanel(new BorderLayout(12, 0));
    row.setOpaque(false);
    row.add(group, BorderLayout.WEST);
    row.add(stats, BorderLayout.EAST);
    return row;
  }

  private JComponent buildBottomRow() {
    final TuiPanel why = new TuiPanel(SearchStockViewModel.EXPLAIN_TITLE, null);
    explainBox = why;
    why.getContent().add(
        TuiPanel.emptyState(SearchStockViewModel.EXPLAIN_EMPTY_TEXT),
        BorderLayout.CENTER);

    // The alert panel keeps a fixed width on the right; the explanation takes the rest.
    final JPanel row = new JPanel(new BorderLayout(16, 0));
    row.setOpaque(false);
    row.add(why, BorderLayout.CENTER);
    row.add(priceAlertPanel, BorderLayout.EAST);
    row.setPreferredSize(new Dimension(10, 270));
    return row;
  }

  /** Lets the user press "/" anywhere in the tab to jump to the search field. */
  private void bindSlashToSearch() {
    Shortcuts.bindOutsideText(
        this, KeyStroke.getKeyStroke(KeyEvent.VK_SLASH, 0), "focusSearch", () -> {
          if (isShowing()) {
            searchField.requestFocusInWindow();
            searchField.selectAll();
          }
        });
  }

  /** Runs the search off the Swing thread, since it may wait on network requests. */
  private void runSearch(String query) {
    if (query == null || query.isBlank()) {
      return;
    }
    final String range = selectedRange;
    run(() -> controller.execute(query, range));
  }

  /**
   * Highlights the chosen range button and, if a stock is shown, asks for its prices over that
   * range. The use case works out the dates; this only passes the button's label on. Ignored
   * while a request is running, so the highlight always matches what is asked for.
   */
  private void selectRange(String range) {
    if (running || range.equals(selectedRange)) {
      return;
    }
    selectedRange = range;
    for (Map.Entry<String, TuiButton> pill : pills.entrySet()) {
      pill.getValue().setActive(pill.getKey().equals(range));
    }
    final String symbol = viewModel.getState().getSymbol();
    if (!symbol.isEmpty()) {
      run(() -> controller.execute(symbol, range));
    }
  }

  /** Runs a request off the Swing thread, one at a time, since it may wait on the network. */
  private void run(Runnable request) {
    if (running) {
      return;
    }
    running = true;
    TuiPanel.show(searchMessage, SearchStockViewModel.SEARCHING_TEXT, Theme.MUTED);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        request.run();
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
          TuiPanel.show(
              searchMessage,
              SearchStockViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage(),
              Theme.DOWN);
        }
      }
    }.execute();
  }

  @Override
  public void stateChanged() {
    // The presenter runs on the background worker thread; Swing must be updated on the EDT.
    SwingUtilities.invokeLater(this::refresh);
  }

  /** Copies the view model onto the screen. */
  private void refresh() {
    final SearchStockState state = viewModel.getState();
    if (state.getError() != null) {
      TuiPanel.show(searchMessage, state.getError(), Theme.DOWN);
      return;
    }
    TuiPanel.show(searchMessage, SearchStockViewModel.NO_MESSAGE, Theme.MUTED);

    if (!state.getMatchLabels().isEmpty()) {
      showMatches(state.getMatchLabels(), state.getMatchSymbols());
      return;
    }
    if (state.getSymbol().isEmpty()) {
      return;
    }
    symbolLabel.setText(state.getSymbol());
    priceLabel.setText(state.getPriceText());
    TuiPanel.show(changeLabel, state.getChangeText(), state.isUp() ? Theme.UP : Theme.DOWN);
    asOfLabel.setText(state.getAsOfText());
    detailCards.show(detail, CARD_STOCK);

    chart.setSeries(
        state.getChartDateLabels(),
        state.getChartCloses(),
        state.isRangeUp() ? Theme.UP : Theme.DOWN);
    TuiPanel.show(
        rangeChange, state.getRangeChangeText(), state.isRangeUp() ? Theme.UP : Theme.DOWN);
    highLabel.setText(state.getHighText());
    lowLabel.setText(state.getLowText());
    priceAlertPanel.shownSymbolChanged();
    showAlertOnChart();
    refreshWatchlist();
  }

  /**
   * Draws the price alert on the chart, if the replay is on the shown stock: the target as a
   * dashed line, and a dot on the day the replay has reached. The dot is placed by date, so it
   * sits on the chart's own close for that day; it is left out if that day is outside the range.
   */
  private void showAlertOnChart() {
    final SearchStockState state = viewModel.getState();
    final Double target = priceAlertPanel.targetFor(state.getSymbol());
    chart.setTargetLine(target, target == null ? "" : priceAlertPanel.targetTag());
    final String day = priceAlertPanel.replayDayFor(state.getSymbol());
    final int index = day == null ? -1 : state.getChartDateLabels().indexOf(day);
    chart.setCursor(index, priceAlertPanel.replayDayTag(), priceAlertPanel.replayDayColour());
  }

  private void showMatches(List<String> labels, List<String> symbols) {
    matchesMenu.removeAll();
    for (int i = 0; i < labels.size(); i++) {
      final String symbol = symbols.get(i);
      final JMenuItem item = new JMenuItem(labels.get(i));
      item.setFont(Theme.font(13f, false));
      item.setPreferredSize(new Dimension(searchBox.getWidth(), 36));
      item.addActionListener(event -> {
        searchField.setText(symbol);
        runSearch(symbol);
      });
      matchesMenu.add(item);
    }
    matchesMenu.show(searchBox, 0, searchBox.getHeight() + 2);
  }

  /** Adds the shown stock to the watchlist, or removes it if it is already saved. */
  private void toggleWatched() {
    final String symbol = viewModel.getState().getSymbol();
    if (symbol.isEmpty()) {
      return;
    }
    final String username = loggedInViewModel.getUsername();
    if (watchlistViewModel.getSymbols().contains(symbol)) {
      watchlistController.remove(username, symbol);
    } else {
      watchlistController.add(username, symbol);
    }
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    // Run later, so a login finishes before the watchlist use case starts.
    if (event.getSource() == loggedInViewModel) {
      SwingUtilities.invokeLater(this::userChanged);
    } else {
      SwingUtilities.invokeLater(this::refreshWatchlist);
    }
  }

  /** Shows who is logged in and loads their saved stocks. */
  private void userChanged() {
    final String username = loggedInViewModel.getUsername();
    signedInLabel.setText(
        username.isEmpty() ? "" : WatchlistViewModel.SIGNED_IN_PREFIX + username);
    if (!username.isEmpty()) {
      watchlistController.view(username);
    }
  }

  /** Copies the watchlist view model onto the sidebar and the star button. */
  private void refreshWatchlist() {
    final List<String> symbols = watchlistViewModel.getSymbols();
    final String shown = viewModel.getState().getSymbol();
    watchlistCount.setText(watchlistViewModel.getCountText());
    watchlistRows.removeAll();
    for (String symbol : symbols) {
      watchlistRows.add(watchlistRow(symbol, symbol.equals(shown)));
    }
    watchlistCards.show(watchlistBody, symbols.isEmpty() ? CARD_EMPTY : CARD_STOCK);
    watchlistRows.revalidate();
    watchlistRows.repaint();

    if (watchlistViewModel.getError() != null) {
      TuiPanel.show(watchlistMessage, watchlistViewModel.getError(), Theme.DOWN);
    } else if (watchlistViewModel.getMessage() != null) {
      TuiPanel.show(watchlistMessage, watchlistViewModel.getMessage(), Theme.MUTED);
    } else {
      TuiPanel.show(watchlistMessage, WatchlistViewModel.NO_MESSAGE, Theme.MUTED);
    }

    final boolean saved = symbols.contains(shown);
    watchButton.setText(
        saved ? WatchlistViewModel.REMOVE_FROM_LABEL : WatchlistViewModel.ADD_LABEL);
    watchButton.setToolTipText(
        saved ? WatchlistViewModel.REMOVE_FROM_TOOLTIP : WatchlistViewModel.ADD_TOOLTIP);
  }

  /** One sidebar row: the ticker, which shows the stock, and a remove button. */
  private JComponent watchlistRow(String symbol, boolean shown) {
    final TuiButton open = new TuiButton(symbol, TuiButton.Style.PLAIN);
    open.setHorizontalAlignment(SwingConstants.LEFT);
    open.setActive(shown);
    open.setToolTipText(WatchlistViewModel.OPEN_TOOLTIP);
    open.addActionListener(event -> {
      searchField.setText(symbol);
      runSearch(symbol);
    });
    final TuiButton remove =
        new TuiButton(WatchlistViewModel.REMOVE_LABEL, TuiButton.Style.PLAIN);
    remove.setToolTipText(WatchlistViewModel.REMOVE_TOOLTIP);
    remove.addActionListener(
        event -> watchlistController.remove(loggedInViewModel.getUsername(), symbol));

    final JPanel row = new JPanel(new BorderLayout());
    row.setOpaque(false);
    row.setAlignmentX(Component.LEFT_ALIGNMENT);
    row.add(open, BorderLayout.CENTER);
    row.add(remove, BorderLayout.EAST);
    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, open.getPreferredSize().height));
    return row;
  }

  /**
   * Puts content in the "Why did it move?" box in place of its placeholder text, e.g. the
   * explain-movement section. Until this is called, the box shows the placeholder as before.
   *
   * @param content what the box should show
   */
  public void setExplainContent(JComponent content) {
    explainBox.getContent().removeAll();
    explainBox.getContent().add(content, BorderLayout.CENTER);
    explainBox.revalidate();
    explainBox.repaint();
  }

  /**
   * Returns the range button currently chosen, e.g. "1M", so other parts of the tab can use the
   * same range as the chart.
   *
   * @return the chosen range's label
   */
  public String getSelectedRange() {
    return selectedRange;
  }
}
