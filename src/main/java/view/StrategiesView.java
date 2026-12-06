package view;

import interface_adapter.strategies.BacktestController;
import interface_adapter.strategies.SelectStrategyController;
import interface_adapter.strategies.StrategiesState;
import interface_adapter.strategies.StrategiesViewModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import view.tui.SuggestionMenu;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Tab 3: Strategies. The user picks a strategy, enters the stock (or stocks) it needs, and runs a
 * backtest over the last ~100 trading days to see its return next to buying and holding.
 *
 * <p>Picking a strategy asks the select strategy use case which stocks it needs, and the view
 * shows one ticker field per stock. A symbol that doesn't match any known stock gets a red outline
 * and a hint underneath. The view only reads {@link StrategiesViewModel} and calls the two
 * controllers; it holds no business logic.
 */
public class StrategiesView extends JPanel implements PropertyChangeListener {

  /** A single space: an empty JLabel collapses to zero height, so this keeps rows in place. */
  private static final String BLANK = " ";

  // The Clean Architecture pieces this view talks to: it calls a controller when the user acts and
  // reads everything it shows from the view model.
  private final SelectStrategyController selectStrategyController;
  private final BacktestController backtestController;
  private final StrategiesViewModel viewModel;

  // Strategy picker: one pill per strategy, and the chosen strategy's description below it.
  private final List<TuiButton> strategyButtons = new ArrayList<>();
  private final JTextArea descriptionText = Theme.paragraph(BLANK, 13f, Theme.MUTED);

  // Input form: one ticker field per stock the strategy needs (each with a red hint line under it
  // for "unknown symbol"), rebuilt when the strategy changes; then Run and a status line.
  private final JPanel fieldRow = TuiPanel.row(12);
  private final List<JTextField> tickerFields = new ArrayList<>();
  /** Lists the stocks to pick from when a ticker field held a name or description. */
  private final SuggestionMenu suggestionsMenu = new SuggestionMenu();
  private final List<JLabel> tickerHints = new ArrayList<>();
  private List<String> shownStockLabels = List.of();
  private final TuiButton runButton =
      new TuiButton(StrategiesViewModel.RUN_BUTTON_LABEL, TuiButton.Style.PRIMARY);
  private final JLabel statusLabel = Theme.label(BLANK, 12f, false, Theme.MUTED);
  private final JLabel errorLabel = Theme.label(BLANK, 13f, false, Theme.DOWN);

  // Results: what was backtested and over which period, then four metric tiles.
  private final JLabel resultTitleLabel =
      Theme.label(StrategiesViewModel.NO_RESULT_TEXT, 15f, true, Theme.TEXT);
  private final JLabel periodLabel = Theme.label(BLANK, 12f, false, Theme.MUTED);
  private final JLabel totalReturnLabel = metricLabel();
  private final JLabel versusLabel = metricLabel();
  private final JLabel buyAndHoldLabel = detailLabel();
  private final JLabel tradesLabel = metricLabel();
  private final JLabel winRateLabel = metricLabel();
  private final JLabel winDetailLabel = detailLabel();

  /** True while a backtest is running, so a second click or Enter doesn't start another. */
  private boolean running;

  /**
   * Creates the view, registers it with its view model and selects the first strategy.
   *
   * @param selectStrategyController chooses a strategy
   * @param backtestController runs a backtest
   * @param viewModel the information to display
   */
  public StrategiesView(
      SelectStrategyController selectStrategyController,
      BacktestController backtestController,
      StrategiesViewModel viewModel) {
    super(new BorderLayout(0, 16));
    this.selectStrategyController = selectStrategyController;
    this.backtestController = backtestController;
    this.viewModel = viewModel;
    viewModel.addPropertyChangeListener(this);

    // Layout, top to bottom: the strategy and stock form, then the results.
    setBackground(Theme.BG);
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildForm(), BorderLayout.NORTH);
    add(buildResults(), BorderLayout.CENTER);

    runButton.addActionListener(event -> runBacktest());
    // Start with the first strategy chosen, so there are ticker fields to type into.
    selectStrategyController.execute(StrategiesViewModel.STRATEGY_IDS.get(0));
  }

  public String getViewName() {
    return StrategiesViewModel.VIEW_NAME;
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    // The event carries the new state. The presenter may run on the background worker thread;
    // Swing must be updated on the EDT.
    final StrategiesState state = (StrategiesState) event.getNewValue();
    SwingUtilities.invokeLater(() -> refresh(state));
  }

  /** Builds the top panel: strategy pills, description, ticker fields, Run, and the error line. */
  private JComponent buildForm() {
    final TuiPanel panel = new TuiPanel();
    final JPanel body = new JPanel(new BorderLayout(0, 12));
    body.setOpaque(false);
    body.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));

    // The pills sit together in one outlined group; clicking one chooses that strategy. Choosing
    // needs no network, so it runs straight away on the Swing thread.
    final JPanel toggle = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
    toggle.setBackground(Theme.BG);
    toggle.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    for (int i = 0; i < StrategiesViewModel.STRATEGY_IDS.size(); i++) {
      final String strategyId = StrategiesViewModel.STRATEGY_IDS.get(i);
      final TuiButton button =
          new TuiButton(StrategiesViewModel.STRATEGY_BUTTON_LABELS.get(i), TuiButton.Style.PILL);
      button.addActionListener(event -> selectStrategyController.execute(strategyId));
      strategyButtons.add(button);
      toggle.add(button);
    }
    final JPanel top = new JPanel(new BorderLayout(0, 8));
    top.setOpaque(false);
    top.add(TuiPanel.row(0, toggle), BorderLayout.NORTH);
    top.add(descriptionText, BorderLayout.CENTER);
    body.add(top, BorderLayout.NORTH);

    // Controls without a caption get a blank one, so they line up with the ticker fields.
    body.add(
        TuiPanel.row(12, fieldRow, withCaption(" ", runButton), withCaption(" ", statusLabel)),
        BorderLayout.CENTER);
    body.add(errorLabel, BorderLayout.SOUTH);
    panel.getContent().add(body, BorderLayout.CENTER);
    return panel;
  }

  /** Builds the results: a title line, then tiles for return, buy and hold, trades and wins. */
  private JComponent buildResults() {
    final JPanel heading = new JPanel(new BorderLayout(0, 4));
    heading.setOpaque(false);
    heading.add(resultTitleLabel, BorderLayout.NORTH);
    heading.add(periodLabel, BorderLayout.CENTER);

    final JPanel tiles = new JPanel(new GridLayout(1, 4, 16, 0));
    tiles.setOpaque(false);
    tiles.add(TuiPanel.tile(StrategiesViewModel.TOTAL_RETURN_LABEL, totalReturnLabel, null));
    tiles.add(
        TuiPanel.tile(StrategiesViewModel.VERSUS_BUY_AND_HOLD_LABEL, versusLabel, buyAndHoldLabel));
    tiles.add(
        TuiPanel.tile(
            StrategiesViewModel.TRADES_LABEL,
            tradesLabel,
            Theme.label(StrategiesViewModel.TRADES_DETAIL, 12f, false, Theme.MUTED)));
    tiles.add(TuiPanel.tile(StrategiesViewModel.WIN_RATE_LABEL, winRateLabel, winDetailLabel));

    final JPanel results = new JPanel(new BorderLayout(0, 12));
    results.setOpaque(false);
    results.add(heading, BorderLayout.NORTH);
    results.add(tiles, BorderLayout.CENTER);
    // Keep the tiles at their natural height instead of stretching them down the window.
    final JPanel top = new JPanel(new BorderLayout());
    top.setOpaque(false);
    top.add(results, BorderLayout.NORTH);
    return top;
  }

  /**
   * Replaces the ticker fields with one per stock label, filled with the tickers stored in the
   * state, so switching strategies keeps what was typed.
   */
  private void rebuildTickerFields(List<String> stockLabels, List<String> tickers) {
    fieldRow.removeAll();
    tickerFields.clear();
    tickerHints.clear();
    for (int i = 0; i < stockLabels.size(); i++) {
      final JTextField field = tickerField();
      if (i < tickers.size()) {
        field.setText(tickers.get(i));
      }
      final JLabel hint = Theme.label(BLANK, 11f, false, Theme.DOWN);
      // Enter in any field runs the backtest; typing stores the tickers and clears the outline.
      field.addActionListener(event -> runBacktest());
      whenEdited(field, hint);
      tickerFields.add(field);
      tickerHints.add(hint);
      fieldRow.add(field(stockLabels.get(i), field, hint));
    }
    shownStockLabels = stockLabels;
    fieldRow.revalidate();
    fieldRow.repaint();
  }

  /** Stores what is typed in the ticker fields in the state, as the user types. */
  private void storeTickers() {
    final List<String> tickers = new ArrayList<>();
    for (JTextField field : tickerFields) {
      tickers.add(field.getText());
    }
    final StrategiesState state = viewModel.getState();
    state.setTickers(tickers);
    viewModel.setState(state);
  }

  /** Turns the strategy pills and ticker fields on or off, so the form can't change mid-run. */
  private void setFormEnabled(boolean enabled) {
    for (TuiButton button : strategyButtons) {
      button.setEnabled(enabled);
    }
    for (JTextField field : tickerFields) {
      field.setEnabled(enabled);
    }
    runButton.setEnabled(enabled);
  }

  /** Runs the backtest off the Swing thread, since it may wait on network requests. */
  private void runBacktest() {
    if (running) {
      return;
    }
    // Lock the form and show progress while the network requests run. The presenter copies the
    // state from the worker thread, so a ticker typed meanwhile would be lost.
    running = true;
    setFormEnabled(false);
    statusLabel.setText(StrategiesViewModel.RUNNING_TEXT);

    // Read the strategy and tickers now, on the Swing thread; the worker only passes them to the
    // controller. The presenter then updates the view model, which calls propertyChange().
    final StrategiesState state = viewModel.getState();
    final String strategyId = state.getSelectedStrategyId();
    final List<String> tickers = state.getTickers();
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        backtestController.execute(strategyId, tickers);
        return null;
      }

      @Override
      protected void done() {
        // Back on the Swing thread: unlock the form. get() rethrows anything the use case
        // threw that the presenter didn't handle, so it is shown instead of lost.
        running = false;
        setFormEnabled(true);
        statusLabel.setText(BLANK);
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          errorLabel.setText(
              StrategiesViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage());
        }
      }
    }.execute();
  }

  /** Copies a state onto the screen. */
  private void refresh(StrategiesState state) {
    // Strategy: highlight its pill, show its description and one ticker field per stock.
    for (int i = 0; i < strategyButtons.size(); i++) {
      strategyButtons.get(i).setActive(
          StrategiesViewModel.STRATEGY_IDS.get(i).equals(state.getSelectedStrategyId()));
    }
    descriptionText.setText(orBlank(state.getStrategyDescription()));
    if (!state.getStockLabels().equals(shownStockLabels)) {
      rebuildTickerFields(state.getStockLabels(), state.getTickers());
    }

    // Errors: one for the request as a whole, and one per ticker field for an unknown symbol.
    errorLabel.setText(orBlank(state.getError()));
    final List<String> stockErrors = state.getStockErrors();
    for (int i = 0; i < tickerFields.size(); i++) {
      final String stockError = i < stockErrors.size() ? stockErrors.get(i) : "";
      mark(tickerFields.get(i), tickerHints.get(i), stockError);
    }
    // A field that held a company name or a description gets a list of stocks to pick from.
    // Only the first such list shows; after a pick the backtest runs again and shows the next.
    final List<List<String>> labels = state.getSuggestionLabels();
    for (int i = 0; i < Math.min(tickerFields.size(), labels.size()); i++) {
      if (!labels.get(i).isEmpty()) {
        suggestionsMenu.offer(
            tickerFields.get(i),
            labels.get(i),
            state.getSuggestionSymbols().get(i),
            this::runBacktest);
        break;
      }
    }

    // Results show "—" in each tile while there is no result.
    resultTitleLabel.setText(
        state.hasResult() ? state.getResultTitle() : StrategiesViewModel.NO_RESULT_TEXT);
    periodLabel.setText(orBlank(state.getPeriodText()));
    totalReturnLabel.setText(orDash(state.getTotalReturnText()));
    versusLabel.setText(orDash(state.getVersusBuyAndHoldText()));
    buyAndHoldLabel.setText(orBlank(state.getBuyAndHoldText()));
    tradesLabel.setText(orDash(state.getTradesText()));
    winRateLabel.setText(orDash(state.getWinRateText()));
    winDetailLabel.setText(orBlank(state.getWinDetailText()));
  }

  /** Stacks a caption, a ticker field and its error hint, all left-aligned. */
  private static JPanel field(String caption, JTextField input, JLabel hint) {
    final JPanel box = new JPanel();
    box.setOpaque(false);
    box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
    final JLabel label = Theme.label(caption, 12f, false, Theme.MUTED);
    for (JComponent part : new JComponent[] {label, input, hint}) {
      part.setAlignmentX(LEFT_ALIGNMENT);
      box.add(part);
    }
    label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
    return box;
  }

  /**
   * Puts a caption above a control and a blank line below it, so it lines up with the ticker
   * fields, which have a hint line underneath.
   */
  private static JPanel withCaption(String caption, JComponent component) {
    final JPanel box = new JPanel(new BorderLayout(0, 6));
    box.setOpaque(false);
    box.add(Theme.label(caption, 12f, false, Theme.MUTED), BorderLayout.NORTH);
    box.add(component, BorderLayout.CENTER);
    box.add(Theme.label(BLANK, 11f, false, Theme.MUTED), BorderLayout.SOUTH);
    return box;
  }

  /** A bold ticker field with an accent bar on its left. */
  private static JTextField tickerField() {
    final JTextField field = Theme.textField(14);
    field.setToolTipText(StrategiesViewModel.TICKER_TOOLTIP);
    field.setFont(Theme.font(14f, true));
    field.setBorder(normalFieldBorder());
    return field;
  }

  private static Border normalFieldBorder() {
    return BorderFactory.createCompoundBorder(
        BorderFactory.createMatteBorder(1, 3, 1, 1, Theme.ACCENT),
        BorderFactory.createEmptyBorder(8, 10, 8, 10));
  }

  /** A tile's large value, "—" until there is a result. */
  private static JLabel metricLabel() {
    return Theme.label(StrategiesViewModel.NO_VALUE, 24f, false, Theme.TEXT);
  }

  /** A tile's small grey line under its value. */
  private static JLabel detailLabel() {
    return Theme.label(BLANK, 12f, false, Theme.MUTED);
  }

  /** Outlines a field in red and shows the hint, or restores it when the error is empty. */
  private static void mark(JTextField field, JLabel hint, String error) {
    final boolean bad = error != null && !error.isEmpty();
    field.setBorder(bad ? Theme.fieldBorder(Theme.DOWN) : normalFieldBorder());
    hint.setText(orBlank(error));
  }

  /**
   * As the user types in a field, stores the tickers in the state and removes the field's red
   * outline, since they are correcting it.
   */
  private void whenEdited(JTextField field, JLabel hint) {
    field
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              private void edited() {
                storeTickers();
                mark(field, hint, "");
              }

              @Override
              public void insertUpdate(DocumentEvent event) {
                edited();
              }

              @Override
              public void removeUpdate(DocumentEvent event) {
                edited();
              }

              @Override
              public void changedUpdate(DocumentEvent event) {
                edited();
              }
            });
  }

  /** JLabels collapse when empty; a single space keeps the layout from jumping. */
  private static String orBlank(String text) {
    if (text == null || text.isEmpty()) {
      return BLANK;
    }
    return text;
  }

  /** Shows "—" in a result field that has nothing to show yet. */
  private static String orDash(String text) {
    if (text == null || text.isEmpty()) {
      return StrategiesViewModel.NO_VALUE;
    }
    return text;
  }
}
