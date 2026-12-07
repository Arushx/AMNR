package view;

import interface_adapter.price_alert.PriceAlertState;
import interface_adapter.price_alert.PriceAlertViewModel;
import interface_adapter.price_alert.SetPriceTargetController;
import interface_adapter.price_alert.SimulatePriceController;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * The Price alert panel in the Watchlist tab.
 *
 * <p>It shows a form first: a target price and which way the price has to reach it. Setting the
 * alert starts a replay of the shown stock's daily prices. A Swing {@link Timer} then asks the
 * Simulate Price use case to advance one day per tick while the replay is running. The panel shows
 * the replayed day, and a banner when the target is hit, which pauses the replay until the user
 * resumes it.
 *
 * <p>The panel only reads {@link PriceAlertViewModel} and calls the two controllers.
 */
public class PriceAlertPanel extends TuiPanel implements PropertyChangeListener {

  private static final String CARD_FORM = "form";
  private static final String CARD_REPLAY = "replay";
  private static final int MILLIS_PER_SECOND = 1000;
  /** The panel's width, kept fixed so a long message does not resize the row. */
  private static final int WIDTH = 480;

  private final SetPriceTargetController setTargetController;
  private final SimulatePriceController simulateController;
  private final PriceAlertViewModel viewModel;
  private final Supplier<String> shownSymbol;
  private final Runnable onReplayChanged;

  private final CardLayout cards = new CardLayout();
  private final JPanel body = new JPanel(cards);

  // Form
  private final JTextField priceField = Theme.textField(8);
  private final TuiButton risesPill = new TuiButton(PriceAlertViewModel.RISES_LABEL,
      TuiButton.Style.PILL);
  private final TuiButton fallsPill = new TuiButton(PriceAlertViewModel.FALLS_LABEL,
      TuiButton.Style.PILL);
  private final TuiButton setButton =
      new TuiButton(PriceAlertViewModel.SET_LABEL, TuiButton.Style.PRIMARY);
  private final TuiButton backButton =
      new TuiButton(PriceAlertViewModel.BACK_LABEL, TuiButton.Style.GHOST);
  private final JLabel formMessage = Theme.label(" ", 12f, false, Theme.MUTED);

  // Replay
  private final JLabel statusLabel = Theme.label("", 11f, true, Theme.MUTED);
  private final List<TuiButton> speedPills = new ArrayList<>();
  private final JPanel speedRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
  private final JLabel targetLabel = Theme.label("", 12f, false, Theme.MUTED);
  private final JLabel dayLabel = Theme.label("", 12f, false, Theme.MUTED);
  private final JLabel closeLabel = Theme.label("", 22f, true, Theme.TEXT);
  private final JLabel rangeLabel = Theme.label("", 11f, false, Theme.MUTED);
  private final JLabel hitCountLabel = Theme.label("", 12f, false, Theme.MUTED);
  private final JPanel banner = new JPanel(new BorderLayout(0, 2));
  private final JLabel bannerTitle = Theme.label(PriceAlertViewModel.HIT_TITLE, 11f, true,
      Theme.UP);
  private final JTextArea bannerText = new JTextArea();
  private final TuiButton pauseButton =
      new TuiButton(PriceAlertViewModel.PAUSE_LABEL, TuiButton.Style.GHOST);
  private final TuiButton newTargetButton =
      new TuiButton(PriceAlertViewModel.NEW_TARGET_LABEL, TuiButton.Style.GHOST);

  private final Timer clock;
  private boolean rising = true;
  /** True while the form is open on top of an existing replay. */
  private boolean editing;
  /** True from pressing SET ALERT until its result arrives. */
  private boolean settingTarget;
  /** The target the user last submitted, for drawing it on the chart once accepted. */
  private String submittedTargetText = "";
  private Double acceptedTarget;

  /**
   * Creates the panel and registers it with its view model.
   *
   * @param setTargetController starts a replay for a new target
   * @param simulateController advances, pauses and resumes the replay
   * @param viewModel the replay to display
   * @param shownSymbol gives the ticker of the stock on screen
   * @param onReplayChanged called after each update, so the chart can redraw the target and day
   */
  public PriceAlertPanel(
      SetPriceTargetController setTargetController,
      SimulatePriceController simulateController,
      PriceAlertViewModel viewModel,
      Supplier<String> shownSymbol,
      Runnable onReplayChanged) {
    super(PriceAlertViewModel.TITLE, null);
    this.setTargetController = setTargetController;
    this.simulateController = simulateController;
    this.viewModel = viewModel;
    this.shownSymbol = shownSymbol;
    this.onReplayChanged = onReplayChanged;
    viewModel.addPropertyChangeListener(this);

    clock = new Timer(MILLIS_PER_SECOND, event -> simulateController.advance());
    clock.setInitialDelay(MILLIS_PER_SECOND);
    speedRow.setOpaque(false);

    body.setOpaque(false);
    body.add(buildForm(), CARD_FORM);
    body.add(buildReplay(), CARD_REPLAY);
    getContent().add(body, BorderLayout.CENTER);
    getContent().add(buildStatusStrip(), BorderLayout.NORTH);
    speedRow.setVisible(false);
    backButton.setVisible(false);
    shownSymbolChanged();
  }

  @Override
  public Dimension getPreferredSize() {
    return new Dimension(WIDTH, super.getPreferredSize().height);
  }

  @Override
  public Dimension getMinimumSize() {
    return new Dimension(WIDTH, super.getMinimumSize().height);
  }

  /**
   * Returns the target to draw on the chart for a stock.
   *
   * @param symbol the ticker shown on the chart
   * @return the target price if the replay is on that stock, otherwise null
   */
  public Double targetFor(String symbol) {
    final PriceAlertState state = viewModel.getState();
    if (acceptedTarget == null || !state.isReady() || !state.getSymbol().equals(symbol)) {
      return null;
    }
    return acceptedTarget;
  }

  /**
   * Returns the day the replay is on, as a chart date label, so the chart can mark it.
   *
   * @param symbol the ticker shown on the chart
   * @return the day, e.g. "09 SEP 2026", or null if the replay is not on that stock
   */
  public String replayDayFor(String symbol) {
    final PriceAlertState state = viewModel.getState();
    if (!state.isReady() || !state.getSymbol().equals(symbol)) {
      return null;
    }
    return state.getChartDateText();
  }

  /**
   * Returns the tag for the replay's dot on the chart: the replayed day and its close.
   *
   * @return the tag text, e.g. "Sep 9, 2026  $83.28"
   */
  public String replayDayTag() {
    final PriceAlertState state = viewModel.getState();
    return state.getDateText() + "  " + state.getCloseText();
  }

  /**
   * Returns the colour of the replay's dot: green while a hit is shown, accent otherwise.
   *
   * @return the colour
   */
  public Color replayDayColour() {
    return banner.isVisible() ? Theme.UP : Theme.ACCENT;
  }

  /**
   * Returns the tag for the target line on the chart, e.g. "TARGET $85.00".
   *
   * @return the tag text
   */
  public String targetTag() {
    return acceptedTarget == null ? ""
        : String.format(Locale.US, PriceAlertViewModel.TARGET_TAG_FORMAT, acceptedTarget);
  }

  /** Updates the form for the stock now on screen. Call whenever the search shows a new stock. */
  public void shownSymbolChanged() {
    final String symbol = shownSymbol.get();
    final boolean hasStock = symbol != null && !symbol.isEmpty();
    setButton.setText(hasStock ? PriceAlertViewModel.SET_ON_PREFIX + symbol
        : PriceAlertViewModel.SET_LABEL);
    setButton.setEnabled(hasStock && !settingTarget);
    if (!settingTarget && viewModel.getState().getError() == null) {
      TuiPanel.show(formMessage,
          hasStock ? PriceAlertViewModel.REPLAY_HINT : PriceAlertViewModel.NO_STOCK_TEXT,
          Theme.MUTED);
    }
  }

  private JComponent buildStatusStrip() {
    final JPanel speeds = speedRow;
    for (int speed : PriceAlertViewModel.SPEEDS) {
      final TuiButton pill = new TuiButton(speed + "×", TuiButton.Style.PILL);
      pill.setActive(speed == 1);
      pill.addActionListener(event -> setSpeed(speed, pill));
      speedPills.add(pill);
      speeds.add(pill);
    }
    final JPanel strip = new JPanel(new BorderLayout(8, 0));
    strip.setOpaque(false);
    strip.setBorder(BorderFactory.createEmptyBorder(8, 16, 0, 12));
    strip.add(statusLabel, BorderLayout.WEST);
    strip.add(speeds, BorderLayout.EAST);
    return strip;
  }

  private JComponent buildForm() {
    final JPanel form = new JPanel(new GridBagLayout());
    form.setOpaque(false);
    form.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
    final GridBagConstraints c = new GridBagConstraints();
    c.anchor = GridBagConstraints.WEST;
    c.fill = GridBagConstraints.HORIZONTAL;

    c.gridy = 0;
    c.insets = new Insets(0, 0, 4, 12);
    form.add(Theme.label(PriceAlertViewModel.TARGET_CAPTION, 11f, false, Theme.MUTED), c);
    c.insets = new Insets(0, 0, 4, 0);
    form.add(Theme.label(PriceAlertViewModel.DIRECTION_CAPTION, 11f, false, Theme.MUTED), c);

    priceField.addActionListener(event -> submitTarget());
    final JPanel priceRow = new JPanel(new BorderLayout(6, 0));
    priceRow.setOpaque(false);
    priceRow.add(Theme.label("$", 15f, false, Theme.MUTED), BorderLayout.WEST);
    priceRow.add(priceField, BorderLayout.CENTER);
    final JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
    pills.setBackground(Theme.BG);
    pills.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    risesPill.addActionListener(event -> setDirection(true));
    fallsPill.addActionListener(event -> setDirection(false));
    pills.add(risesPill);
    pills.add(fallsPill);
    setDirection(true);

    c.gridy = 1;
    c.weightx = 1;
    c.insets = new Insets(0, 0, 0, 12);
    form.add(priceRow, c);
    c.weightx = 0;
    c.fill = GridBagConstraints.NONE;
    c.insets = new Insets(0, 0, 0, 0);
    form.add(pills, c);

    setButton.addActionListener(event -> submitTarget());
    backButton.addActionListener(event -> {
      editing = false;
      refresh();
    });
    c.gridy = 2;
    c.gridwidth = 2;
    c.insets = new Insets(14, 0, 8, 0);
    form.add(TuiPanel.row(8, setButton, backButton), c);

    c.gridy = 3;
    c.weighty = 1;
    c.anchor = GridBagConstraints.NORTHWEST;
    c.insets = new Insets(0, 0, 0, 0);
    form.add(formMessage, c);
    return form;
  }

  private JComponent buildReplay() {
    final JPanel replay = new JPanel(new BorderLayout(0, 8));
    replay.setOpaque(false);
    replay.setBorder(BorderFactory.createEmptyBorder(10, 16, 12, 16));

    final JPanel info = new JPanel();
    info.setOpaque(false);
    info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
    addStacked(info,
        targetLabel, 6,
        dayLabel, 2,
        TuiPanel.row(10, closeLabel, rangeLabel), 8,
        banner, 0);
    replay.add(info, BorderLayout.NORTH);

    banner.setBackground(Theme.alpha(Theme.UP, 28));
    banner.setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 3, 0, 0, Theme.UP),
            BorderFactory.createEmptyBorder(6, 10, 6, 10)));
    banner.add(bannerTitle, BorderLayout.NORTH);
    bannerText.setFont(Theme.font(12f, false));
    bannerText.setForeground(Theme.TEXT);
    bannerText.setOpaque(false);
    bannerText.setEditable(false);
    bannerText.setFocusable(false);
    bannerText.setLineWrap(true);
    bannerText.setWrapStyleWord(true);
    bannerText.setBorder(BorderFactory.createEmptyBorder());
    banner.add(bannerText, BorderLayout.CENTER);
    banner.setVisible(false);

    pauseButton.addActionListener(event -> togglePause());
    newTargetButton.addActionListener(event -> openForm());
    final JPanel controls = new JPanel(new BorderLayout(8, 0));
    controls.setOpaque(false);
    controls.add(hitCountLabel, BorderLayout.WEST);
    controls.add(TuiPanel.row(8, pauseButton, newTargetButton), BorderLayout.EAST);
    replay.add(controls, BorderLayout.SOUTH);
    return replay;
  }

  /** Adds components top to bottom, each followed by the gap after it. */
  private static void addStacked(JPanel column, Object... componentsAndGaps) {
    for (int i = 0; i < componentsAndGaps.length; i += 2) {
      final JComponent part = (JComponent) componentsAndGaps[i];
      part.setAlignmentX(Component.LEFT_ALIGNMENT);
      column.add(part);
      final int gap = (Integer) componentsAndGaps[i + 1];
      if (gap > 0) {
        column.add(Box.createVerticalStrut(gap));
      }
    }
  }

  private void setDirection(boolean rises) {
    rising = rises;
    risesPill.setActive(rises);
    fallsPill.setActive(!rises);
  }

  private void setSpeed(int daysPerSecond, TuiButton chosen) {
    for (TuiButton pill : speedPills) {
      pill.setActive(pill == chosen);
    }
    clock.setDelay(MILLIS_PER_SECOND / daysPerSecond);
    clock.setInitialDelay(MILLIS_PER_SECOND / daysPerSecond);
  }

  /** Starts a replay for the typed target, off the Swing thread since it may fetch prices. */
  private void submitTarget() {
    final String symbol = shownSymbol.get();
    if (settingTarget || symbol == null || symbol.isEmpty()) {
      return;
    }
    settingTarget = true;
    clock.stop();
    submittedTargetText = priceField.getText();
    final boolean rises = rising;
    setButton.setEnabled(false);
    TuiPanel.show(formMessage, PriceAlertViewModel.SETTING_TEXT, Theme.MUTED);
    new SwingWorker<Void, Void>() {
      @Override
      protected Void doInBackground() {
        setTargetController.execute(symbol, submittedTargetText, rises);
        return null;
      }

      @Override
      protected void done() {
        try {
          get();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
          settingTarget = false;
          shownSymbolChanged();
          TuiPanel.show(formMessage,
              PriceAlertViewModel.UNEXPECTED_ERROR_PREFIX + e.getCause().getMessage(), Theme.DOWN);
        }
      }
    }.execute();
  }

  private void togglePause() {
    if (viewModel.getState().isRunning()) {
      simulateController.pause();
    } else {
      simulateController.resume();
    }
  }

  /** Pauses the replay and shows the form, so the user can choose another target. */
  private void openForm() {
    if (viewModel.getState().isRunning()) {
      simulateController.pause();
    }
    editing = true;
    refresh();
    priceField.requestFocusInWindow();
    priceField.selectAll();
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    // Set Price Target's presenter runs on a worker thread; Swing must be updated on the EDT.
    SwingUtilities.invokeLater(this::refresh);
  }

  /** Copies the view model onto the panel and starts or stops the replay clock. */
  private void refresh() {
    final PriceAlertState state = viewModel.getState();
    if (settingTarget) {
      settingTarget = false;
      if (state.getError() == null) {
        editing = false;
        acceptedTarget = parseTarget(submittedTargetText);
      }
      shownSymbolChanged();
    }

    final boolean showForm = !state.isReady() || editing;
    speedRow.setVisible(!showForm);
    cards.show(body, showForm ? CARD_FORM : CARD_REPLAY);
    backButton.setVisible(state.isReady());
    if (showForm && state.getError() != null) {
      TuiPanel.show(formMessage, state.getError(), Theme.DOWN);
    }

    if (state.isReady()) {
      showReplay(state);
    }
    if (showForm) {
      TuiPanel.show(statusLabel, "", Theme.MUTED);
    }

    if (state.isRunning() && !showForm) {
      if (!clock.isRunning()) {
        clock.start();
      }
    } else {
      clock.stop();
    }
    onReplayChanged.run();
  }

  private void showReplay(PriceAlertState state) {
    targetLabel.setText(state.getTargetText());
    dayLabel.setText(state.getDayText() + "  ·  " + state.getDateText());
    closeLabel.setText(state.getCloseText());
    rangeLabel.setText(state.getRangeText().isEmpty() ? " " : state.getRangeText());
    hitCountLabel.setText(state.getHitCountText());

    final boolean hit = state.getNotification() != null;
    if (hit) {
      bannerText.setText(state.getNotification());
    }
    if (hit || state.isRunning()) {
      // Show a hit until the user carries on, and hide it once the replay moves again.
      banner.setVisible(hit);
      // The banner already names the target, so make room for it.
      targetLabel.setVisible(!hit);
    }

    final String status = banner.isVisible()
        ? PriceAlertViewModel.HIT_TITLE : state.getStatusText().toUpperCase(Locale.US);
    TuiPanel.show(statusLabel, "● " + status, statusColour(state, banner.isVisible()));

    pauseButton.setVisible(!state.isFinished());
    pauseButton.setText(state.isRunning()
        ? PriceAlertViewModel.PAUSE_LABEL : PriceAlertViewModel.RESUME_LABEL);
    if (state.isFinished()) {
      hitCountLabel.setText(state.getHitCountText() + "  ·  "
          + PriceAlertViewModel.FINISHED_TEXT);
    }
  }

  private static Color statusColour(PriceAlertState state, boolean hitShown) {
    if (hitShown) {
      return Theme.UP;
    }
    if (state.isRunning()) {
      return Theme.ACCENT;
    }
    return Theme.MUTED;
  }

  /** Reads back the number the user typed, which the use case has already accepted. */
  private static Double parseTarget(String text) {
    try {
      return Double.parseDouble(text.trim());
    } catch (NumberFormatException | NullPointerException e) {
      return null;
    }
  }
}
