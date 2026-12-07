package view;

import interface_adapter.explain_movement.ExplainMovementController;
import interface_adapter.explain_movement.ExplainMovementState;
import interface_adapter.explain_movement.ExplainMovementViewModel;
import interface_adapter.search_stock.SearchStockViewModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.plaf.basic.BasicScrollBarUI;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * What goes inside the Watchlist tab's existing "Why did it move?" box: an "Explain this move"
 * button and, after a click, which news likely moved the shown stock over the chosen range.
 *
 * <p>It reads the shown stock from {@link SearchStockViewModel} (only listening, never changing it)
 * and the chosen range from the Watchlist tab. A click runs the controller on a background thread,
 * since it contacts the APIs. Results come from {@link ExplainMovementViewModel}. Searching for
 * another stock or picking another range clears the result, so an explanation never sits next to
 * a chart it doesn't describe. All displayed text comes from the view models.
 */
public class ExplainMovementSection extends JPanel {

  private static final String CARD_IDLE = "idle";
  private static final String CARD_RESULT = "result";

  private final ExplainMovementController controller;
  private final ExplainMovementViewModel viewModel;
  private final SearchStockViewModel searchViewModel;
  private final Supplier<String> selectedRange;

  private final TuiButton explainButton =
      new TuiButton(ExplainMovementViewModel.BUTTON_LABEL, TuiButton.Style.PRIMARY);
  private final JLabel headerLabel = Theme.label("", 14f, true, Theme.TEXT);
  private final JTextArea messageText = textArea(Theme.MUTED);
  private final JTextArea summaryText = textArea(Theme.TEXT);
  private final JPanel sourceList = new JPanel();
  private final JLabel sentimentSourceLabel = Theme.label("", 11.5f, false, Theme.MUTED);
  private final CardLayout cards = new CardLayout();
  private final JPanel body = new JPanel(cards);

  private boolean running;
  /** False after the stock or range changed, so a late result for the old one isn't shown. */
  private boolean showResults;

  /**
   * Creates the section.
   *
   * @param controller runs the explain-movement use case
   * @param viewModel where the use case's results arrive
   * @param searchViewModel the Watchlist tab's search result, to know which stock is shown
   * @param selectedRange the Watchlist tab's chosen range button, e.g. "1M"
   */
  public ExplainMovementSection(
      ExplainMovementController controller,
      ExplainMovementViewModel viewModel,
      SearchStockViewModel searchViewModel,
      Supplier<String> selectedRange) {
    super(new BorderLayout(0, 8));
    this.controller = controller;
    this.viewModel = viewModel;
    this.searchViewModel = searchViewModel;
    this.selectedRange = selectedRange;
    setOpaque(false);
    setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

    explainButton.setToolTipText(ExplainMovementViewModel.BUTTON_TOOLTIP);
    explainButton.addActionListener(event -> explain());
    final JPanel top = new JPanel(new BorderLayout(12, 0));
    top.setOpaque(false);
    top.add(headerLabel, BorderLayout.CENTER);
    top.add(explainButton, BorderLayout.EAST);
    add(top, BorderLayout.NORTH);

    body.setOpaque(false);
    body.add(TuiPanel.emptyState(ExplainMovementViewModel.IDLE_TEXT), CARD_IDLE);
    body.add(buildResult(), CARD_RESULT);
    add(body, BorderLayout.CENTER);
    add(sentimentSourceLabel, BorderLayout.SOUTH);

    viewModel.addPropertyChangeListener(event -> SwingUtilities.invokeLater(this::showResult));
    searchViewModel.addPropertyChangeListener(event -> SwingUtilities.invokeLater(this::reset));
    reset();
  }

  private JComponent buildResult() {
    sourceList.setLayout(new BoxLayout(sourceList, BoxLayout.Y_AXIS));
    sourceList.setOpaque(false);
    final JPanel column = new WidthTrackingPanel();
    column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
    column.setOpaque(false);
    messageText.setAlignmentX(LEFT_ALIGNMENT);
    summaryText.setAlignmentX(LEFT_ALIGNMENT);
    sourceList.setAlignmentX(LEFT_ALIGNMENT);
    column.add(messageText);
    column.add(summaryText);
    column.add(Box.createVerticalStrut(6));
    column.add(sourceList);
    final JScrollPane scroll = new JScrollPane(column);
    scroll.setOpaque(false);
    scroll.getViewport().setOpaque(false);
    scroll.setBorder(BorderFactory.createEmptyBorder());
    scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    scroll.getVerticalScrollBar().setUnitIncrement(12);
    scroll.getVerticalScrollBar().setUI(new ThinScrollBarUi());
    scroll.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
    scroll.getVerticalScrollBar().setOpaque(false);
    return scroll;
  }

  /**
   * Asks for no width of its own, so a long summary wraps inside the box instead of making the box
   * (and its neighbour, the price alert box) change size.
   *
   * @return the preferred size, with no width
   */
  @Override
  public Dimension getPreferredSize() {
    return new Dimension(0, super.getPreferredSize().height);
  }

  /**
   * Like {@link #getPreferredSize()}: the layout must not widen the box for a long header.
   *
   * @return the minimum size, with no width
   */
  @Override
  public Dimension getMinimumSize() {
    return new Dimension(0, super.getMinimumSize().height);
  }

  /** Back to the button, for the stock now shown (or disabled when no stock is shown). */
  private void reset() {
    showResults = false;
    headerLabel.setText("");
    sentimentSourceLabel.setText("");
    cards.show(body, CARD_IDLE);
    explainButton.setEnabled(!running && !currentSymbol().isEmpty());
  }

  private void explain() {
    final String symbol = currentSymbol();
    final String range = selectedRange.get();
    if (running || symbol.isEmpty()) {
      return;
    }
    running = true;
    showResults = true;
    explainButton.setEnabled(false);
    headerLabel.setText("");
    sentimentSourceLabel.setText("");
    summaryText.setText("");
    sourceList.removeAll();
    messageText.setText(ExplainMovementViewModel.RUNNING_TEXT);
    messageText.setVisible(true);
    cards.show(body, CARD_RESULT);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        controller.execute(symbol, range);
        return null;
      }

      @Override
      protected void done() {
        running = false;
        explainButton.setEnabled(!currentSymbol().isEmpty());
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          if (showResults) {
            messageText.setText(
                ExplainMovementViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage());
          }
        }
      }
    }.execute();
  }

  /** Draws the view model's latest state, unless the stock or range changed since the click. */
  private void showResult() {
    if (!showResults) {
      return;
    }
    final ExplainMovementState state = viewModel.getState();
    headerLabel.setText(state.getHeaderText());
    headerLabel.setForeground(directionColor(state.getDirection()));
    messageText.setText(state.getMessageText());
    messageText.setVisible(!state.getMessageText().isEmpty());
    summaryText.setText(state.getSummaryText());
    summaryText.setVisible(!state.getSummaryText().isEmpty());
    sourceList.removeAll();
    for (ExplainMovementState.SourceRow row : state.getSources()) {
      sourceList.add(sourceRow(row));
    }
    sentimentSourceLabel.setText(state.getSentimentSourceText());
    cards.show(body, CARD_RESULT);
    revalidate();
    repaint();
  }

  /** One cited article: "[1] headline" (click to open), then "publisher, date   Negative". */
  private JComponent sourceRow(ExplainMovementState.SourceRow row) {
    final JLabel headline =
        Theme.label(row.getNumber() + " " + row.getHeadline(), 12.5f, false, Theme.ACCENT);
    headline.setToolTipText(row.getUrl());
    headline.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    headline.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent event) {
        openInBrowser(row.getUrl());
      }
    });
    final JPanel detail = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
    detail.setOpaque(false);
    detail.add(Theme.label(row.getDetail() + "    ", 11.5f, false, Theme.MUTED));
    detail.add(Theme.label(row.getSentiment(), 11.5f, true, sentimentColor(row.getSentiment())));

    final JPanel panel = new JPanel(new BorderLayout(0, 1));
    panel.setOpaque(false);
    panel.setAlignmentX(LEFT_ALIGNMENT);
    panel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
    panel.add(headline, BorderLayout.NORTH);
    panel.add(detail, BorderLayout.CENTER);
    return panel;
  }

  private String currentSymbol() {
    final String symbol = searchViewModel.getState().getSymbol();
    return symbol == null ? "" : symbol;
  }

  private static void openInBrowser(String url) {
    try {
      if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
        Desktop.getDesktop().browse(new URI(url));
      }
    } catch (Exception e) {
      // Opening a link is a convenience; the link is still shown in the tooltip.
    }
  }

  private static Color directionColor(String direction) {
    if ("UP".equals(direction)) {
      return Theme.UP;
    }
    if ("DOWN".equals(direction)) {
      return Theme.DOWN;
    }
    return Theme.TEXT;
  }

  private static Color sentimentColor(String sentiment) {
    if ("Positive".equals(sentiment)) {
      return Theme.UP;
    }
    if ("Negative".equals(sentiment)) {
      return Theme.DOWN;
    }
    return Theme.MUTED;
  }

  /** A wrapping, read-only block of plain text (never HTML, so headlines can't inject markup). */
  private static JTextArea textArea(Color color) {
    final JTextArea area = new JTextArea();
    area.setEditable(false);
    area.setFocusable(false);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    area.setOpaque(false);
    area.setFont(Theme.font(13f, false));
    area.setForeground(color);
    area.setBorder(BorderFactory.createEmptyBorder());
    return area;
  }

  /** A thin, flat scrollbar in the app's colours, with no arrow buttons. */
  private static final class ThinScrollBarUi extends BasicScrollBarUI {
    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle bounds) {
      // No track: the box's own background shows through.
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle bounds) {
      if (bounds.isEmpty()) {
        return;
      }
      g.setColor(Theme.RAISED);
      g.fillRoundRect(bounds.x + 2, bounds.y, bounds.width - 4, bounds.height, 4, 4);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
      return noButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
      return noButton();
    }

    private static JButton noButton() {
      final JButton button = new JButton();
      button.setPreferredSize(new Dimension(0, 0));
      return button;
    }
  }

  /** A panel that is always as wide as the scroll pane showing it, so text wraps to fit. */
  private static final class WidthTrackingPanel extends JPanel implements Scrollable {
    @Override
    public Dimension getPreferredScrollableViewportSize() {
      return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
      return 12;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
      return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
      return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
      return false;
    }
  }
}
