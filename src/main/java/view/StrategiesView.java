package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import view.tui.LineChart;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Tab 3: Strategies and backtesting. The user sets up a pairs-trading or moving-average
 * crossover strategy, a test period and an initial investment.
 *
 * <p>The backtesting engine does not exist yet, so Run and Save are disabled and the results
 * area shows empty states. The layout is ready for its view model.
 */
public class StrategiesView extends JPanel {

  /** The card name of this tab. */
  public static final String VIEW_NAME = "strategies";

  private static final String PAIRS = "pairs";
  private static final String CROSSOVER = "ma";
  private static final String PENDING = "The backtesting engine is not built yet";

  private final JTextField nameField = Theme.textField(24);
  private final TuiButton pairsButton = new TuiButton("PAIRS TRADING", TuiButton.Style.PILL);
  private final TuiButton crossoverButton = new TuiButton("MA CROSSOVER", TuiButton.Style.PILL);
  private final CardLayout paramCards = new CardLayout();
  private final JPanel params = new JPanel(paramCards);
  private final JTextField stockA = Theme.textField(8);
  private final JTextField stockB = Theme.textField(8);

  /** Creates the tab. */
  public StrategiesView() {
    super(new BorderLayout(16, 16));
    setBackground(Theme.BG);
    setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
    add(buildSaved(), BorderLayout.WEST);

    final JPanel main = new JPanel(new BorderLayout(0, 16));
    main.setOpaque(false);
    main.add(buildConfig(), BorderLayout.NORTH);
    final JPanel results = new JPanel(new BorderLayout(0, 16));
    results.setOpaque(false);
    results.add(buildMetrics(), BorderLayout.NORTH);
    results.add(buildResults(), BorderLayout.CENTER);
    main.add(results, BorderLayout.CENTER);
    add(main, BorderLayout.CENTER);

    chooseType(PAIRS);
  }

  private JComponent buildSaved() {
    final TuiButton newButton = new TuiButton("+ NEW", TuiButton.Style.GHOST);
    newButton.setEnabled(false);
    newButton.setToolTipText(PENDING);
    final TuiPanel panel = new TuiPanel("Saved strategies", newButton);
    panel.getContent().add(
        TuiPanel.emptyState("Strategies you save appear here<br>with their last backtest return."),
        BorderLayout.NORTH);
    panel.setPreferredSize(new Dimension(300, 10));
    return panel;
  }

  private JComponent buildConfig() {
    final TuiPanel panel = new TuiPanel();
    final JPanel body = new JPanel(new BorderLayout(0, 16));
    body.setOpaque(false);
    body.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

    nameField.setText("Untitled strategy");
    nameField.setFont(Theme.font(17f, true));
    final JPanel toggle = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
    toggle.setBackground(Theme.BG);
    toggle.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    pairsButton.addActionListener(event -> chooseType(PAIRS));
    crossoverButton.addActionListener(event -> chooseType(CROSSOVER));
    toggle.add(pairsButton);
    toggle.add(crossoverButton);
    final JPanel top = new JPanel(new BorderLayout(12, 0));
    top.setOpaque(false);
    top.add(nameField, BorderLayout.CENTER);
    top.add(toggle, BorderLayout.EAST);
    body.add(top, BorderLayout.NORTH);

    params.setOpaque(false);
    stockA.setText("KO");
    stockB.setText("PEP");
    params.add(
        TuiPanel.row(12, caption("Stock A", stockA), caption("Stock B", stockB),
            caption("Lookback (days)", numberField("60")),
            caption("Entry z-score", numberField("2.0")),
            caption("Exit z-score", numberField("0.5"))),
        PAIRS);
    params.add(
        TuiPanel.row(12, caption("Stock", numberField("SPY")),
            caption("Short window (days)", numberField("50")),
            caption("Long window (days)", numberField("200"))),
        CROSSOVER);
    final JPanel shared =
        TuiPanel.row(12,
            caption("Test period", numberField("5Y")),
            caption("Initial investment", numberField("$10,000")));
    final JPanel allFields = new JPanel(new BorderLayout(0, 12));
    allFields.setOpaque(false);
    allFields.add(params, BorderLayout.NORTH);
    allFields.add(shared, BorderLayout.CENTER);
    body.add(allFields, BorderLayout.CENTER);

    final TuiButton save = new TuiButton("SAVE STRATEGY", TuiButton.Style.GHOST);
    final TuiButton run = new TuiButton("▶ RUN BACKTEST", TuiButton.Style.PRIMARY);
    for (TuiButton button : new TuiButton[] {save, run}) {
      button.setEnabled(false);
      button.setToolTipText(PENDING);
    }
    final JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    actions.setOpaque(false);
    actions.add(Theme.label(PENDING, 12f, false, Theme.MUTED));
    actions.add(save);
    actions.add(run);
    body.add(actions, BorderLayout.SOUTH);

    panel.getContent().add(body, BorderLayout.CENTER);
    return panel;
  }

  private JComponent buildMetrics() {
    final JPanel tiles = new JPanel(new GridLayout(1, 5, 16, 0));
    tiles.setOpaque(false);
    final String[][] metrics = {
      {"Total return", "Final value"},
      {"vs buy & hold", "Buy & hold return"},
      {"Max drawdown", "Peak-to-trough fall"},
      {"Trades", "Round trips"},
      {"Win rate", "Closed trades in profit"}
    };
    for (String[] metric : metrics) {
      tiles.add(
          TuiPanel.tile(
              metric[0], Theme.label("—", 24f, false, Theme.TEXT),
              Theme.label(metric[1], 12f, false, Theme.MUTED)));
    }
    return tiles;
  }

  private JComponent buildResults() {
    final TuiPanel value = new TuiPanel("Portfolio value", null);
    final LineChart chart = new LineChart("Run a backtest to see portfolio value vs buy & hold");
    chart.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
    value.getContent().add(chart, BorderLayout.CENTER);

    final TuiPanel history = new TuiPanel("Trade history", null);
    final DefaultTableModel model =
        new DefaultTableModel(new Object[] {"DATE", "ACTION", "PRICE", "P/L"}, 0) {
          @Override
          public boolean isCellEditable(int row, int column) {
            return false;
          }
        };
    final JTable table = new JTable(model);
    table.setRowHeight(30);
    table.setShowVerticalLines(false);
    table.getTableHeader().setReorderingAllowed(false);
    final DefaultTableCellRenderer header = new DefaultTableCellRenderer();
    header.setBackground(Theme.PANEL);
    header.setForeground(Theme.MUTED);
    header.setFont(Theme.tracked(Theme.font(11f, true)));
    header.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(8, 16, 8, 8)));
    table.getTableHeader().setDefaultRenderer(header);
    table.getTableHeader().setBackground(Theme.PANEL);
    table.setFillsViewportHeight(true);
    final JScrollPane scroll = new JScrollPane(table);
    scroll.getViewport().setBackground(Theme.PANEL);
    history.getContent().add(scroll, BorderLayout.CENTER);
    history.getContent().add(TuiPanel.emptyState("No trades yet"), BorderLayout.SOUTH);

    final JPanel row = new JPanel(new GridBagLayout());
    row.setOpaque(false);
    final GridBagConstraints c = new GridBagConstraints();
    c.fill = GridBagConstraints.BOTH;
    c.weighty = 1;
    c.weightx = 3;
    row.add(value, c);
    c.weightx = 2;
    c.insets = new java.awt.Insets(0, 16, 0, 0);
    row.add(history, c);
    return row;
  }

  private void chooseType(String type) {
    pairsButton.setActive(PAIRS.equals(type));
    crossoverButton.setActive(CROSSOVER.equals(type));
    paramCards.show(params, type);
  }

  private static JTextField numberField(String value) {
    final JTextField field = Theme.textField(10);
    field.setText(value);
    return field;
  }

  private static JPanel caption(String text, JComponent input) {
    final JPanel box = new JPanel(new BorderLayout(0, 6));
    box.setOpaque(false);
    final JLabel label = Theme.label(text, 12f, false, Theme.MUTED);
    box.add(label, BorderLayout.NORTH);
    box.add(input, BorderLayout.CENTER);
    return box;
  }
}
