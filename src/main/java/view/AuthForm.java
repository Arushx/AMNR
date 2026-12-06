package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import view.tui.Theme;
import view.tui.TuiButton;
import view.tui.TuiPanel;

/**
 * Lays out the centred card shared by the login and signup screens: a heading, a hint, labelled
 * fields, an error line, the main button and a link to the other screen.
 */
final class AuthForm {

  private static final int CARD_WIDTH = 420;

  private final JPanel fields = new JPanel(new GridBagLayout());
  private final GridBagConstraints constraints = new GridBagConstraints();

  /** Starts an empty form; add fields, then call {@link #build}. */
  AuthForm() {
    fields.setOpaque(false);
    constraints.gridx = 0;
    constraints.fill = GridBagConstraints.HORIZONTAL;
    constraints.weightx = 1;
  }

  /**
   * Adds a caption above a field.
   *
   * @param caption the caption, e.g. "Username"
   * @param field the field the user types into
   */
  void addField(String caption, JTextField field) {
    constraints.insets = new Insets(0, 0, 6, 0);
    fields.add(Theme.label(caption, 12f, false, Theme.MUTED), constraints);
    constraints.insets = new Insets(0, 0, 14, 0);
    fields.add(field, constraints);
  }

  /**
   * Finishes the card and centres it in a full-window panel.
   *
   * @param title the card heading
   * @param subtitle a one-line hint under the heading
   * @param error the error line, kept by the caller to update
   * @param submit the main button
   * @param switchPrompt the text before the link to the other screen
   * @param switchButton the link to the other screen
   * @return the screen
   */
  JPanel build(
      String title,
      String subtitle,
      JLabel error,
      TuiButton submit,
      String switchPrompt,
      TuiButton switchButton) {
    final JPanel body = new JPanel(new GridBagLayout());
    body.setOpaque(false);
    body.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
    final GridBagConstraints c = new GridBagConstraints();
    c.gridx = 0;
    c.fill = GridBagConstraints.HORIZONTAL;
    c.weightx = 1;
    c.insets = new Insets(0, 0, 18, 0);
    body.add(Theme.label(subtitle, 12f, false, Theme.MUTED), c);
    c.insets = new Insets(0, 0, 0, 0);
    body.add(fields, c);
    c.insets = new Insets(0, 0, 10, 0);
    body.add(error, c);
    body.add(submit, c);
    c.insets = new Insets(8, 0, 0, 0);
    final JComponent switchRow =
        TuiPanel.row(10, Theme.label(switchPrompt, 12f, false, Theme.MUTED), switchButton);
    body.add(switchRow, c);

    final TuiPanel card = new TuiPanel(title, null);
    card.getContent().add(body);
    card.setPreferredSize(new Dimension(CARD_WIDTH, card.getPreferredSize().height));

    final JPanel screen = new JPanel(new GridBagLayout());
    screen.setBackground(Theme.BG);
    screen.add(card);
    return screen;
  }

  /**
   * Creates a password field styled like {@link Theme#textField(int)}.
   *
   * @return the field
   */
  static JPasswordField passwordField() {
    final JPasswordField field = new JPasswordField(20);
    final JTextField styled = Theme.textField(20);
    field.setFont(styled.getFont());
    field.setBackground(styled.getBackground());
    field.setForeground(styled.getForeground());
    field.setCaretColor(styled.getCaretColor());
    field.setBorder(styled.getBorder());
    return field;
  }

  /**
   * Creates the error line, red and empty to start with.
   *
   * @param noError the placeholder text that keeps the line's height
   * @return the label
   */
  static JLabel errorLabel(String noError) {
    final JLabel label = Theme.label(noError, 12f, false, Theme.DOWN);
    label.setAlignmentX(Component.LEFT_ALIGNMENT);
    return label;
  }
}
