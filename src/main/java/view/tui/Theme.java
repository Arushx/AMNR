package view.tui;

import java.awt.Color;
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.border.Border;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/**
 * The colours, font and small widget factories shared by every view, matching the AMNR terminal
 * design: a dark ground, one monospace font, square 1px borders and uppercase panel headings.
 */
public final class Theme {

  /** Window background. */
  public static final Color BG = new Color(0x0B0F14);
  /** Panel background. */
  public static final Color PANEL = new Color(0x121821);
  /** Hover and selected-row background. */
  public static final Color PANEL_HOVER = new Color(0x18202B);
  /** Raised control background, e.g. a selected pill. */
  public static final Color RAISED = new Color(0x232C38);
  /** Every 1px border. */
  public static final Color BORDER = new Color(0x2E3846);
  /** Chart gridlines. */
  public static final Color GRID = new Color(0x2A3340);
  /** Main text. */
  public static final Color TEXT = new Color(0xE6EBF2);
  /** Secondary text: labels, headings, hints. */
  public static final Color MUTED = new Color(0x94A0B2);
  /** Disabled text and days without data. */
  public static final Color DISABLED = new Color(0x5A6577);
  /** Accent: active tab, primary buttons, first chart series. */
  public static final Color ACCENT = new Color(0x5B9DFF);
  /** A price that rose. */
  public static final Color UP = new Color(0x3DD68C);
  /** A price that fell, and error messages. */
  public static final Color DOWN = new Color(0xFF7A7A);
  /** Second chart series. */
  public static final Color SERIES_B = new Color(0xF5A54A);

  private static final String PREFERRED_FAMILY = "JetBrains Mono";
  private static String family;
  private static final Map<String, Font> FONTS = new HashMap<>();

  private Theme() {}

  /**
   * Returns the app font: JetBrains Mono when it is installed, otherwise the default monospace.
   *
   * @param size the point size
   * @param bold whether the font is bold
   * @return the font
   */
  public static Font font(float size, boolean bold) {
    if (family == null) {
      // A Font for a missing family falls back to "Dialog", so this checks the family is installed
      // without listing every font on the machine.
      family = PREFERRED_FAMILY.equals(new Font(PREFERRED_FAMILY, Font.PLAIN, 1).getFamily())
          ? PREFERRED_FAMILY
          : Font.MONOSPACED;
    }
    return FONTS.computeIfAbsent(
        size + (bold ? "b" : ""),
        key -> new Font(family, bold ? Font.BOLD : Font.PLAIN, 1).deriveFont(size));
  }

  /**
   * Returns a colour with the given transparency.
   *
   * @param color the base colour
   * @param alpha the opacity, 0 to 255
   * @return the translucent colour
   */
  public static Color alpha(Color color, int alpha) {
    return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
  }

  /**
   * Switches Swing to the cross-platform look and feel and sets its defaults to the theme. Call
   * once, before any component is created.
   */
  public static void install() {
    UIManager.put("swing.boldMetal", Boolean.FALSE);
    try {
      UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
    } catch (ClassNotFoundException
        | InstantiationException
        | IllegalAccessException
        | UnsupportedLookAndFeelException e) {
      // Keep the default look and feel; the explicit colours below still apply to most widgets.
    }
    final FontUIResource base = new FontUIResource(font(13f, false));
    for (String key :
        new String[] {
          "Label.font", "Button.font", "ToggleButton.font", "TextField.font", "Table.font",
          "TableHeader.font", "ToolTip.font", "MenuItem.font", "PopupMenu.font", "CheckBox.font"
        }) {
      UIManager.put(key, base);
    }
    color("Panel.background", BG);
    color("Button.disabledText", DISABLED);
    color("Label.disabledForeground", DISABLED);
    color("TextField.inactiveBackground", PANEL);
    color("Label.foreground", TEXT);
    color("TextField.background", BG);
    color("TextField.foreground", TEXT);
    color("TextField.caretForeground", TEXT);
    color("TextField.selectionBackground", alpha(ACCENT, 90));
    color("TextField.selectionForeground", TEXT);
    color("TextField.inactiveForeground", MUTED);
    color("ToolTip.background", PANEL_HOVER);
    color("ToolTip.foreground", TEXT);
    UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
    color("Table.background", PANEL);
    color("Table.foreground", TEXT);
    color("Table.gridColor", PANEL_HOVER);
    color("Table.selectionBackground", PANEL_HOVER);
    color("Table.selectionForeground", TEXT);
    color("TableHeader.background", PANEL);
    color("TableHeader.foreground", MUTED);
    color("Viewport.background", PANEL);
    color("ScrollPane.background", PANEL);
    color("ScrollBar.background", PANEL);
    color("ScrollBar.track", PANEL);
    color("ScrollBar.thumb", RAISED);
    color("ScrollBar.thumbHighlight", RAISED);
    color("ScrollBar.thumbShadow", RAISED);
    color("ScrollBar.thumbDarkShadow", RAISED);
    color("PopupMenu.background", PANEL_HOVER);
    UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(BORDER));
    color("MenuItem.background", PANEL_HOVER);
    color("MenuItem.foreground", TEXT);
    color("MenuItem.selectionBackground", RAISED);
    color("MenuItem.selectionForeground", TEXT);
    UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
  }

  private static void color(String key, Color value) {
    UIManager.put(key, new ColorUIResource(value));
  }

  /**
   * Creates an uppercase, letter-spaced, grey panel heading such as "MY WATCHLIST".
   *
   * @param text the heading text, in any case
   * @return the label
   */
  public static JLabel heading(String text) {
    final JLabel label = label(text.toUpperCase(Locale.US), 12f, true, MUTED);
    label.setFont(tracked(label.getFont()));
    return label;
  }

  /**
   * Returns the font with letters spread apart slightly, as the design's uppercase labels are.
   *
   * @param font the font to spread
   * @return the spread font
   */
  public static Font tracked(Font font) {
    final Map<TextAttribute, Object> attributes = new HashMap<>();
    attributes.put(TextAttribute.TRACKING, 0.06f);
    return font.deriveFont(attributes);
  }

  /**
   * Creates a label in the app font.
   *
   * @param text the text
   * @param size the point size
   * @param bold whether it is bold
   * @param color the text colour
   * @return the label
   */
  public static JLabel label(String text, float size, boolean bold, Color color) {
    final JLabel label = new JLabel(text);
    label.setFont(font(size, bold));
    label.setForeground(color);
    return label;
  }

  /**
   * Creates read-only text in the app font that wraps between words to the width it is given, for
   * text too long for one line. It looks like a label, but unlike a {@link JLabel} it wraps.
   *
   * @param text the text, shown as written
   * @param size the point size
   * @param color the text colour
   * @return the text area
   */
  public static JTextArea paragraph(String text, float size, Color color) {
    final JTextArea area = new JTextArea(text);
    area.setLineWrap(true);
    area.setWrapStyleWord(true);
    area.setEditable(false);
    area.setFocusable(false);
    area.setOpaque(false);
    area.setBorder(BorderFactory.createEmptyBorder());
    area.setFont(font(size, false));
    area.setForeground(color);
    return area;
  }

  /**
   * Creates a text field with the theme's dark background and square border.
   *
   * @param columns the preferred width in characters
   * @return the field
   */
  public static JTextField textField(int columns) {
    final JTextField field = new JTextField(columns);
    field.setFont(font(13f, false));
    field.setBackground(BG);
    field.setForeground(TEXT);
    field.setCaretColor(TEXT);
    field.setBorder(fieldBorder(BORDER));
    return field;
  }

  /**
   * Returns the border of a text field: a 1px line plus inner padding.
   *
   * @param line the line colour, e.g. {@link #BORDER} or {@link #DOWN} for an error
   * @return the border
   */
  public static Border fieldBorder(Color line) {
    return BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(line), BorderFactory.createEmptyBorder(8, 10, 8, 10));
  }
}
