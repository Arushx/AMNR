package view.tui;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * The header row of the main window: the AMNR brand, then one numbered tab per section
 * ("1 WATCHLIST", "2 RESEARCH", ...). Choosing a tab tells the listener its key.
 */
public class TabBar extends JPanel {

  private final JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
  private final Map<String, TuiButton> buttons = new LinkedHashMap<>();
  private final Consumer<String> onSelect;

  /**
   * Creates the tab bar.
   *
   * @param onSelect called with a tab's key when the user picks it
   */
  public TabBar(Consumer<String> onSelect) {
    super(new BorderLayout(28, 0));
    this.onSelect = onSelect;
    setBackground(Theme.BG);
    setBorder(
        BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(0, 24, 0, 24)));

    final JLabel brand = Theme.label("AMNR", 15f, true, Theme.TEXT);
    brand.setFont(Theme.tracked(brand.getFont()));
    final JLabel path = Theme.label("~/terminal", 12f, false, Theme.MUTED);
    final JPanel brandRow = TuiPanel.row(10, brand, path);
    brandRow.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
    add(brandRow, BorderLayout.WEST);

    tabs.setOpaque(false);
    add(tabs, BorderLayout.CENTER);
  }

  /**
   * Adds a tab. Tabs are numbered in the order they are added.
   *
   * @param key the identifier passed to the listener
   * @param title the label, e.g. "Watchlist"
   */
  public void addTab(String key, String title) {
    final int number = buttons.size() + 1;
    final TuiButton button =
        new TuiButton(number + " " + title.toUpperCase(java.util.Locale.US), TuiButton.Style.TAB);
    button.addActionListener(event -> onSelect.accept(key));
    buttons.put(key, button);
    tabs.add(button);
  }

  /**
   * Greys out a tab so it can't be opened, or makes it usable again.
   *
   * @param key the tab's key
   * @param enabled false to disable the tab
   * @param reason the tooltip shown while it is disabled, e.g. "Coming soon"
   */
  public void setTabEnabled(String key, boolean enabled, String reason) {
    final TuiButton button = buttons.get(key);
    if (button == null) {
      return;
    }
    button.setEnabled(enabled);
    button.setToolTipText(enabled ? null : reason);
    button.setCursor(
        Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
  }

  /**
   * Returns whether a tab can be opened.
   *
   * @param key the tab's key
   * @return false if the tab is disabled or doesn't exist
   */
  public boolean isTabEnabled(String key) {
    final TuiButton button = buttons.get(key);
    return button != null && button.isEnabled();
  }

  /**
   * Shows which tab is open.
   *
   * @param key the open tab's key
   */
  public void setActive(String key) {
    for (Map.Entry<String, TuiButton> entry : buttons.entrySet()) {
      entry.getValue().setActive(entry.getKey().equals(key));
    }
  }
}
