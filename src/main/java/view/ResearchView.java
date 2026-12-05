package view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Tab 2: Research. A row of pills across the top picks a subtab (Pair analysis, Risk), and the
 * chosen subtab's view fills the rest of the tab.
 *
 * <p>The pills look like the strategy pills on the Strategies tab. Switching subtabs is only
 * navigation, so the view does it itself: it uses no use case and holds no business logic. Each
 * subtab is a full view with its own controller and view model, added by {@code AppBuilder}.
 */
public class ResearchView extends JPanel {

  /** The card name of this tab. */
  public static final String VIEW_NAME = "research";

  // The pills sit together in one outlined group, in the order the subtabs were added.
  private final JPanel toggle = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 3));
  private final Map<String, TuiButton> pills = new LinkedHashMap<>();

  // The subtab views, one card each; only the chosen one is on screen.
  private final CardLayout cards = new CardLayout();
  private final JPanel subtabs = new JPanel(cards);

  /** Creates the tab with no subtabs; add them with {@link #addSubtab}. */
  public ResearchView() {
    super(new BorderLayout());
    setBackground(Theme.BG);

    toggle.setBackground(Theme.BG);
    toggle.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    final JPanel top = TuiPanel.row(0, toggle);
    // No bottom padding: each subtab view has its own 16px border, which spaces it from the pills.
    top.setBorder(BorderFactory.createEmptyBorder(16, 16, 0, 16));
    add(top, BorderLayout.NORTH);

    subtabs.setOpaque(false);
    add(subtabs, BorderLayout.CENTER);
  }

  /**
   * Adds a subtab: a pill with the given title, and the view it shows. The first subtab added is
   * the one shown at first.
   *
   * @param key the name the subtab is shown by, e.g. the view's view name
   * @param title the pill's label
   * @param view the view shown when the pill is chosen
   */
  public void addSubtab(String key, String title, JComponent view) {
    final TuiButton pill = new TuiButton(title, TuiButton.Style.PILL);
    pill.addActionListener(event -> showSubtab(key));
    pills.put(key, pill);
    toggle.add(pill);
    subtabs.add(view, key);
    if (pills.size() == 1) {
      showSubtab(key);
    }
  }

  /**
   * Shows a subtab and highlights its pill. Does nothing for a key that was never added.
   *
   * @param key the name the subtab was added under
   */
  public void showSubtab(String key) {
    if (!pills.containsKey(key)) {
      return;
    }
    for (Map.Entry<String, TuiButton> entry : pills.entrySet()) {
      entry.getValue().setActive(entry.getKey().equals(key));
    }
    cards.show(subtabs, key);
  }
}
