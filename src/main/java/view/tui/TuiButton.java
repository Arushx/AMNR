package view.tui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/**
 * A flat, square-cornered button drawn in the theme's colours. Its {@link Style} decides how it
 * looks; {@link #setActive(boolean)} marks the chosen item in a group (a tab, a range pill).
 */
public class TuiButton extends JButton {

  /** How a button looks. */
  public enum Style {
    /** Filled accent with dark text: the main action of a panel. */
    PRIMARY,
    /** Transparent with a 1px border: secondary actions. */
    GHOST,
    /** A segment in a pill group; the active one is raised. */
    PILL,
    /** A main-window tab; the active one is filled accent. */
    TAB,
    /** A borderless row, e.g. a preset or a menu entry; the active one is filled accent. */
    PLAIN
  }

  private final Style style;
  private boolean active;

  /**
   * Creates a button.
   *
   * @param text the label
   * @param style how it looks
   */
  public TuiButton(String text, Style style) {
    super(text);
    this.style = style;
    setFont(Theme.font(style == Style.TAB ? 12f : 13f, style != Style.GHOST));
    if (style == Style.TAB || style == Style.PILL || style == Style.PLAIN) {
      setFont(Theme.tracked(getFont()));
    }
    setContentAreaFilled(false);
    setFocusPainted(false);
    setOpaque(false);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setRolloverEnabled(true);
    setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
    setBorderPainted(false);
    setMargin(new Insets(0, 0, 0, 0));
  }

  /**
   * Marks this button as the chosen one in its group.
   *
   * @param active true to show it as selected
   */
  public void setActive(boolean active) {
    this.active = active;
    repaint();
  }

  @Override
  public Dimension getPreferredSize() {
    final Dimension size = super.getPreferredSize();
    final int minHeight = style == Style.TAB ? 48 : style == Style.PILL ? 30 : 36;
    return new Dimension(size.width, Math.max(size.height, minHeight));
  }

  @Override
  protected void paintComponent(Graphics g) {
    final ButtonModel model = getModel();
    final boolean hover = model.isRollover() && isEnabled();
    Color fill = null;
    Color text = Theme.TEXT;
    switch (style) {
      case PRIMARY:
        fill = isEnabled() ? Theme.ACCENT : Theme.BORDER;
        text = isEnabled() ? Theme.BG : Theme.MUTED;
        break;
      case GHOST:
        fill = hover ? Theme.PANEL_HOVER : null;
        break;
      case PILL:
        fill = active ? Theme.RAISED : hover ? Theme.PANEL_HOVER : null;
        text = active ? Theme.TEXT : Theme.MUTED;
        break;
      case TAB:
      case PLAIN:
      default:
        fill = active ? Theme.ACCENT : hover ? Theme.PANEL : null;
        text = active ? Theme.BG : style == Style.TAB ? Theme.MUTED : Theme.TEXT;
        break;
    }
    if (!isEnabled() && style != Style.PRIMARY) {
      text = Theme.DISABLED;
    }
    if (fill != null) {
      g.setColor(fill);
      g.fillRect(0, 0, getWidth(), getHeight());
    }
    if (style == Style.GHOST) {
      g.setColor(isEnabled() ? Theme.BORDER : Theme.RAISED);
      g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
    }
    setForeground(text);
    super.paintComponent(g);
  }
}
