package view;

import interface_adapter.pairanalysis.PairAnalysisController;
import interface_adapter.pairanalysis.PairAnalysisViewModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import view.tui.LineChart;
import view.tui.ScatterChart;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Tab 2: Research. The user enters two ticker symbols and sees the correlation of their daily
 * returns, the first step in deciding whether they could be traded as a pair, with charts of
 * their rescaled prices, the spread's z-score and a scatter of daily returns.
 *
 * <p>A symbol that doesn't match any known stock gets a red outline and a hint underneath. The
 * view only reads {@link PairAnalysisViewModel} and calls {@link PairAnalysisController}; it holds
 * no business logic.
 */
public class PairAnalysisView extends JPanel implements PropertyChangeListener {

  /** A single space: an empty JLabel collapses to zero height, so this keeps rows in place. */
  private static final String BLANK = " ";

  // The Clean Architecture pieces this view talks to: it calls the controller when the user acts
  // and reads everything it shows from the view model.
  private final PairAnalysisController controller;
  private final PairAnalysisViewModel viewModel;

  // Input form: two ticker fields (each with a red hint line under it for "unknown symbol"),
  // the Analyze button, and a status line that reads "Calculating…" while the use case runs.
  private final JTextField firstField = tickerField(Theme.ACCENT);
  private final JTextField secondField = tickerField(Theme.SERIES_B);
  private final JLabel firstHint = hintLabel();
  private final JLabel secondHint = hintLabel();
  private final TuiButton computeButton =
      new TuiButton(PairAnalysisViewModel.ANALYZE_BUTTON_LABEL, TuiButton.Style.PRIMARY);
  private final JLabel statusLabel = Theme.label(BLANK, 12f, false, Theme.MUTED);

  // Result tiles: the correlation number, the pair's names, the detail text, and the error line
  // shown under the form.
  private final JLabel correlationLabel =
      Theme.label(PairAnalysisViewModel.NO_VALUE, 32f, false, Theme.TEXT);
  private final JLabel pairLabel =
      Theme.label(PairAnalysisViewModel.NO_VALUE, 14f, true, Theme.TEXT);
  private final JLabel detailLabel = wrapping();
  private final JLabel errorLabel = Theme.label(BLANK, 13f, false, Theme.DOWN);

  // Charts and their captions. Each chart shows its empty message until a result arrives.
  private final LineChart priceChart = new LineChart(PairAnalysisViewModel.PRICE_CHART_EMPTY);
  private final LineChart spreadChart =
      new LineChart(PairAnalysisViewModel.SPREAD_CHART_EMPTY);
  private final ScatterChart scatterChart =
      new ScatterChart(PairAnalysisViewModel.RETURNS_CHART_EMPTY);
  private final JLabel firstLegend = Theme.label("", 12f, true, Theme.ACCENT);
  private final JLabel secondLegend = Theme.label("", 12f, true, Theme.SERIES_B);
  private final JLabel scatterAxes = Theme.label(BLANK, 12f, false, Theme.MUTED);

  // Each ticker field's own border (its coloured marker), so it can be put back after the red
  // "unknown symbol" outline is removed.
  private final Border firstFieldBorder = firstField.getBorder();
  private final Border secondFieldBorder = secondField.getBorder();

  /** Lists the stocks to pick from when a field held a name or description, not a symbol. */
  private final JPopupMenu suggestionsMenu = new JPopupMenu();

  /** True while an analysis is running, so a second click or Enter doesn't start another. */
  private boolean running;

  /**
   * Creates the view and registers it with its view model.
   *
   * @param controller starts a pair analysis
   * @param viewModel the information to display
   */
  public PairAnalysisView(PairAnalysisController controller, PairAnalysisViewModel viewModel) {
    super(new BorderLayout(0, 16));
    this.controller = controller;
    this.viewModel = viewModel;
    viewModel.addPropertyChangeListener(this);

    // Layout, top to bottom: the input form, the three result tiles, then the charts, which take
    // whatever height is left.
    setBackground(Theme.BG);
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildSearchRow(), BorderLayout.NORTH);

    final JPanel body = new JPanel(new BorderLayout(0, 16));
    body.setOpaque(false);
    body.add(buildResultRow(), BorderLayout.NORTH);
    body.add(buildChartGrid(), BorderLayout.CENTER);
    add(body, BorderLayout.CENTER);

    // Clicking Analyze or pressing Enter in either field runs the analysis. Editing a field that
    // was marked as unknown clears its red outline straight away.
    computeButton.addActionListener(event -> runAnalysis());
    firstField.addActionListener(event -> runAnalysis());
    secondField.addActionListener(event -> runAnalysis());
    clearErrorWhenEdited(firstField, firstHint, firstFieldBorder);
    clearErrorWhenEdited(secondField, secondHint, secondFieldBorder);
  }

  public String getViewName() {
    return PairAnalysisViewModel.VIEW_NAME;
  }

  /**
   * Puts a ticker in the Stock A field, e.g. when the user chose "Compare in Research".
   *
   * @param ticker the symbol
   */
  public void setFirstTicker(String ticker) {
    firstField.setText(ticker);
    secondField.requestFocusInWindow();
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    // The presenter may run on the background worker thread; Swing must be updated on the EDT.
    SwingUtilities.invokeLater(this::refresh);
  }

  /** Builds the top panel: Stock A, Stock B, Analyze, and the error line. */
  private JComponent buildSearchRow() {
    final TuiPanel panel = new TuiPanel();
    final JPanel row = TuiPanel.row(12);
    row.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

    // Controls without a caption get a blank one, so every control in the row lines up.
    row.add(field(PairAnalysisViewModel.FIRST_TICKER_LABEL, firstField, firstHint));
    row.add(field(PairAnalysisViewModel.SECOND_TICKER_LABEL, secondField, secondHint));
    row.add(withCaption(" ", computeButton));
    row.add(withCaption(" ", statusLabel));
    panel.getContent().add(row, BorderLayout.CENTER);
    errorLabel.setBorder(BorderFactory.createEmptyBorder(0, 20, 10, 20));
    panel.getContent().add(errorLabel, BorderLayout.SOUTH);
    return panel;
  }

  /** Builds the row of three result tiles: correlation, pair, and detail. */
  private JComponent buildResultRow() {
    final JPanel tiles = new JPanel(new GridLayout(1, 3, 16, 0));
    tiles.setOpaque(false);

    tiles.add(TuiPanel.tile(PairAnalysisViewModel.CORRELATION_LABEL, correlationLabel, null));

    tiles.add(TuiPanel.tile(PairAnalysisViewModel.PAIR_LABEL, pairLabel, null));
    tiles.add(TuiPanel.tile(PairAnalysisViewModel.DETAIL_LABEL, detailLabel, null));
    return tiles;
  }

  /**
   * Builds the chart area: normalized prices above the spread z-score on the left, and the daily
   * returns scatter on the right, spanning both rows.
   */
  private JComponent buildChartGrid() {
    // Price chart: Stock A solid in blue, Stock B dashed in orange, matching the field markers.
    priceChart.setSecondColor(Theme.SERIES_B);
    priceChart.setPreferredSize(new Dimension(600, 240));
    // Spread chart: dashed lines at −2, 0 and +2 standard deviations, and no shading under the
    // line, since a z-score swings above and below zero.
    spreadChart.setReferenceLines(List.of(-2.0, 0.0, 2.0));
    spreadChart.setFillArea(false);
    spreadChart.setPreferredSize(new Dimension(600, 170));

    // Wrap each chart in a titled panel; the price panel shows the legend in its header and the
    // scatter panel names its axes underneath.
    final JPanel legend = TuiPanel.row(14, firstLegend, secondLegend);
    final TuiPanel price = new TuiPanel(PairAnalysisViewModel.PRICE_CHART_TITLE, legend);
    price.getContent().add(padded(priceChart), BorderLayout.CENTER);
    final TuiPanel spread = new TuiPanel(
        PairAnalysisViewModel.SPREAD_CHART_TITLE,
        Theme.label(PairAnalysisViewModel.SPREAD_CHART_NOTE, 11f, false, Theme.MUTED));
    spread.getContent().add(padded(spreadChart), BorderLayout.CENTER);
    final TuiPanel scatter = new TuiPanel(PairAnalysisViewModel.RETURNS_CHART_TITLE, null);
    scatter.getContent().add(padded(scatterChart), BorderLayout.CENTER);
    scatterAxes.setBorder(BorderFactory.createEmptyBorder(0, 16, 12, 16));
    scatter.getContent().add(scatterAxes, BorderLayout.SOUTH);

    // Two columns: the left one (price over spread) gets twice the width of the scatter, and the
    // price chart gets a little more height than the spread chart.
    final JPanel grid = new JPanel(new GridBagLayout());
    grid.setOpaque(false);
    final GridBagConstraints c = new GridBagConstraints();
    c.fill = GridBagConstraints.BOTH;
    c.gridx = 0;
    c.gridy = 0;
    c.weightx = 2;
    c.weighty = 3;
    c.insets = new Insets(0, 0, 16, 16);
    grid.add(price, c);
    c.gridy = 1;
    c.weighty = 2;
    c.insets = new Insets(0, 0, 0, 16);
    grid.add(spread, c);
    c.gridx = 1;
    c.gridy = 0;
    c.gridheight = 2;
    c.weightx = 1;
    c.insets = new Insets(0, 0, 0, 0);
    grid.add(scatter, c);
    return grid;
  }

  /** Puts some space between a chart and the edges of its panel. */
  private static JComponent padded(JComponent chart) {
    final JPanel box = new JPanel(new BorderLayout());
    box.setOpaque(false);
    box.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
    box.add(chart, BorderLayout.CENTER);
    return box;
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

  /** A bold ticker field with a coloured bar on its left matching that stock's chart colour. */
  private static JTextField tickerField(Color marker) {
    final JTextField field = Theme.textField(14);
    field.setToolTipText(PairAnalysisViewModel.TICKER_TOOLTIP);
    field.setFont(Theme.font(14f, true));
    field.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 3, 1, 1, marker),
            BorderFactory.createEmptyBorder(8, 10, 8, 10)));
    return field;
  }

  /** The small red line under a ticker field that says the symbol is unknown. */
  private static JLabel hintLabel() {
    return Theme.label(BLANK, 11f, false, Theme.DOWN);
  }

  /** A label with a fixed size, so long detail text wraps instead of widening the tile. */
  private static JLabel wrapping() {
    final JLabel label = Theme.label(PairAnalysisViewModel.NO_VALUE, 13f, false, Theme.TEXT);
    label.setPreferredSize(new Dimension(260, 40));
    return label;
  }

  /** Runs the use case off the Swing thread, since it may wait on network requests. */
  private void runAnalysis() {
    if (running) {
      return;
    }
    // Lock the button and show progress while the network requests run.
    running = true;
    computeButton.setEnabled(false);
    statusLabel.setText(PairAnalysisViewModel.CALCULATING_TEXT);

    // Read the fields now, on the Swing thread; the worker only passes them to the controller.
    // The presenter then updates the view model, which calls propertyChange() with the result.
    final String first = firstField.getText();
    final String second = secondField.getText();
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(first, second);
        return null;
      }

      @Override
      protected void done() {
        // Back on the Swing thread: unlock the button. get() rethrows anything the use case
        // threw that the presenter didn't handle, so it is shown instead of lost.
        running = false;
        computeButton.setEnabled(true);
        statusLabel.setText(BLANK);
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          errorLabel.setText(
              PairAnalysisViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage());
        }
      }
    }.execute();
  }

  /** Copies the view model onto the screen. */
  private void refresh() {
    // Result tiles show "—" while there is no result; the detail text is wrapped in <html> so it
    // can break onto a second line.
    pairLabel.setText(orDash(viewModel.getPairText()));
    correlationLabel.setText(orDash(viewModel.getCorrelationText()));
    detailLabel.setText("<html>" + orDash(viewModel.getDetailText()) + "</html>");
    refreshCharts();
    // Errors: one for the request as a whole, and one per ticker field for an unknown symbol.
    errorLabel.setText(orBlank(viewModel.getError()));
    mark(firstField, firstHint, firstFieldBorder, viewModel.getFirstSymbolError());
    mark(secondField, secondHint, secondFieldBorder, viewModel.getSecondSymbolError());
    // A field that held a company name or a description gets a list of stocks to pick from.
    // Only one list shows at a time; after a pick the analysis runs again and shows the other.
    if (!viewModel.getFirstSuggestionLabels().isEmpty()) {
      showSuggestions(
          firstField, viewModel.getFirstSuggestionLabels(), viewModel.getFirstSuggestionSymbols());
    } else if (!viewModel.getSecondSuggestionLabels().isEmpty()) {
      showSuggestions(
          secondField,
          viewModel.getSecondSuggestionLabels(),
          viewModel.getSecondSuggestionSymbols());
    }
  }

  /** Shows the suggested stocks under a field; picking one fills the field and runs again. */
  private void showSuggestions(JTextField field, List<String> labels, List<String> symbols) {
    suggestionsMenu.removeAll();
    for (int i = 0; i < labels.size(); i++) {
      final String symbol = symbols.get(i);
      final JMenuItem item = new JMenuItem(labels.get(i));
      item.setFont(Theme.font(13f, false));
      item.addActionListener(event -> {
        field.setText(symbol);
        runAnalysis();
      });
      suggestionsMenu.add(item);
    }
    if (field.isShowing()) {
      suggestionsMenu.show(field, 0, field.getHeight() + 2);
    }
  }

  /** Copies the chart series from the view model onto the three charts. */
  private void refreshCharts() {
    final List<String> dates = viewModel.getChartDateLabels();
    priceChart.setSeries(dates, viewModel.getFirstNormalized(), Theme.ACCENT);
    priceChart.setSecondSeries(viewModel.getSecondNormalized());
    spreadChart.setSeries(dates, viewModel.getSpreadScores(), Theme.TEXT);
    scatterChart.setPoints(viewModel.getFirstReturns(), viewModel.getSecondReturns());
    firstLegend.setText(viewModel.getFirstLegendText());
    secondLegend.setText(viewModel.getSecondLegendText());
    scatterAxes.setText(orBlank(viewModel.getReturnsAxesText()));
  }

  /** Outlines a field in red and shows the hint, or restores it when there is no error. */
  private static void mark(JTextField field, JLabel hint, Border normal, String error) {
    field.setBorder(error == null ? normal : Theme.fieldBorder(Theme.DOWN));
    hint.setText(orBlank(error));
  }

  /** Removes a field's red outline as soon as the user starts correcting it. */
  private static void clearErrorWhenEdited(JTextField field, JLabel hint, Border normal) {
    field
        .getDocument()
        .addDocumentListener(
            new DocumentListener() {
              @Override
              public void insertUpdate(DocumentEvent event) {
                mark(field, hint, normal, null);
              }

              @Override
              public void removeUpdate(DocumentEvent event) {
                mark(field, hint, normal, null);
              }

              @Override
              public void changedUpdate(DocumentEvent event) {
                mark(field, hint, normal, null);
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
      return PairAnalysisViewModel.NO_VALUE;
    }
    return text;
  }
}
