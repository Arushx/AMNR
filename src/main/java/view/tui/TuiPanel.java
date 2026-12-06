package view.tui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextPane;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/**
 * A bordered box like a terminal pane: a 1px border, the panel background, an optional header
 * strip with an uppercase heading, and a content area.
 */
public class TuiPanel extends JPanel {

  private final JPanel content = new JPanel(new BorderLayout());

  /**
   * Creates a panel with a header.
   *
   * @param title the heading, shown in uppercase; null for no header
   * @param headerRight an optional component at the right of the header, or null
   */
  public TuiPanel(String title, JComponent headerRight) {
    super(new BorderLayout());
    setBackground(Theme.PANEL);
    setBorder(BorderFactory.createLineBorder(Theme.BORDER));
    if (title != null) {
      final JPanel header = new JPanel(new BorderLayout(12, 0));
      header.setOpaque(false);
      header.setBorder(
          BorderFactory.createCompoundBorder(
              BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
              BorderFactory.createEmptyBorder(10, 16, 10, 16)));
      header.add(Theme.heading(title), BorderLayout.WEST);
      if (headerRight != null) {
        header.add(headerRight, BorderLayout.EAST);
      }
      add(header, BorderLayout.NORTH);
    }
    content.setOpaque(false);
    add(content, BorderLayout.CENTER);
  }

  /**
   * Creates a panel without a header.
   */
  public TuiPanel() {
    this(null, null);
  }

  /**
   * Returns the area below the header; add the panel's body here.
   *
   * @return the content area, which uses a {@link BorderLayout}
   */
  public JPanel getContent() {
    return content;
  }

  /**
   * Creates a centred grey message for a panel with nothing to show yet. The message sits in the
   * middle of whatever space the panel gives it.
   *
   * @param text the message; may contain {@code \n} line breaks
   * @return the component showing the message
   */
  public static JComponent emptyState(String text) {
    final JTextPane message = new JTextPane();
    final SimpleAttributeSet centred = new SimpleAttributeSet();
    StyleConstants.setAlignment(centred, StyleConstants.ALIGN_CENTER);
    message.setParagraphAttributes(centred, false);
    message.setText(text);
    message.setEditable(false);
    message.setFocusable(false);
    message.setOpaque(false);
    message.setBorder(BorderFactory.createEmptyBorder());
    message.setFont(Theme.font(13f, false));
    message.setForeground(Theme.MUTED);

    // GridBagLayout centres its one child both ways at the child's preferred size.
    final JPanel holder = new JPanel(new GridBagLayout());
    holder.setOpaque(false);
    holder.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));
    holder.add(message);
    return holder;
  }

  /**
   * Creates a transparent row that lays out its children left to right.
   *
   * @param gap the space between children
   * @param children the components to add
   * @return the row
   */
  public static JPanel row(int gap, Component... children) {
    final JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0)) {
      @Override
      public java.awt.Insets getInsets() {
        // FlowLayout puts the gap before the first child too; pull it back so rows line up.
        final java.awt.Insets insets = super.getInsets();
        return new java.awt.Insets(insets.top, insets.left - gap, insets.bottom, insets.right);
      }
    };
    row.setOpaque(false);
    for (Component child : children) {
      row.add(child);
    }
    return row;
  }

  /**
   * Creates a small labelled metric: a grey label over a large value.
   *
   * @param label the caption, e.g. "Total return"
   * @param value the value, usually a label, which callers keep to update
   * @param sub an optional grey line under the value, or null
   * @return the tile
   */
  public static TuiPanel tile(String label, JComponent value, JComponent sub) {
    final TuiPanel tile = new TuiPanel();
    final JPanel stack = new JPanel();
    stack.setOpaque(false);
    stack.setLayout(new javax.swing.BoxLayout(stack, javax.swing.BoxLayout.Y_AXIS));
    stack.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
    final JLabel caption = Theme.label(label, 12f, false, Theme.MUTED);
    for (JComponent part : new JComponent[] {caption, value, sub}) {
      if (part != null) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        stack.add(part);
        stack.add(javax.swing.Box.createVerticalStrut(6));
      }
    }
    tile.getContent().add(stack, BorderLayout.CENTER);
    return tile;
  }

  /**
   * Sets a label's text and colour together, e.g. a price change in green or red.
   *
   * @param label the label
   * @param text the text
   * @param color the colour
   */
  public static void show(JLabel label, String text, Color color) {
    label.setText(text);
    label.setForeground(color);
  }
}
