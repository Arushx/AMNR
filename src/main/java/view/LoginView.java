package view;

import interface_adapter.login.LoginController;
import interface_adapter.login.LoginViewModel;
import java.awt.BorderLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import view.tui.Theme;
import view.tui.TuiButton;

/**
 * The screen shown when the app starts: a username and password form. A successful login opens
 * the tabs; "Create account" switches to {@link SignupView}.
 *
 * <p>The view only reads {@link LoginViewModel} and calls {@link LoginController}.
 */
public class LoginView extends JPanel implements PropertyChangeListener {

  private final LoginController controller;
  private final LoginViewModel viewModel;

  private final JTextField usernameField = Theme.textField(20);
  private final JPasswordField passwordField = AuthForm.passwordField();
  private final JLabel errorLabel = AuthForm.errorLabel(LoginViewModel.NO_ERROR);

  /**
   * Creates the screen and registers it with its view model.
   *
   * @param controller runs the login use case
   * @param viewModel what the form shows
   * @param openSignup called when the user wants to create an account
   */
  public LoginView(LoginController controller, LoginViewModel viewModel, Runnable openSignup) {
    super(new BorderLayout());
    this.controller = controller;
    this.viewModel = viewModel;
    viewModel.addPropertyChangeListener(this);
    // The view manager shows this screen by making it visible; put the cursor in the form then.
    addComponentListener(
        new ComponentAdapter() {
          @Override
          public void componentShown(ComponentEvent event) {
            focusFirstField();
          }
        });

    final TuiButton login =
        new TuiButton(LoginViewModel.LOGIN_BUTTON_LABEL, TuiButton.Style.PRIMARY);
    login.addActionListener(event -> submit());
    usernameField.addActionListener(event -> passwordField.requestFocusInWindow());
    passwordField.addActionListener(event -> submit());

    final TuiButton toSignup =
        new TuiButton(LoginViewModel.TO_SIGNUP_BUTTON_LABEL, TuiButton.Style.GHOST);
    toSignup.addActionListener(event -> openSignup.run());

    final AuthForm form = new AuthForm();
    form.addField(LoginViewModel.USERNAME_LABEL, usernameField);
    form.addField(LoginViewModel.PASSWORD_LABEL, passwordField);
    add(
        form.build(
            LoginViewModel.TITLE,
            LoginViewModel.SUBTITLE,
            errorLabel,
            login,
            LoginViewModel.TO_SIGNUP_PROMPT,
            toSignup),
        BorderLayout.CENTER);
  }

  /** Puts the cursor in the first empty field. */
  private void focusFirstField() {
    if (usernameField.getText().isEmpty()) {
      usernameField.requestFocusInWindow();
    } else {
      passwordField.requestFocusInWindow();
    }
  }

  private void submit() {
    controller.execute(usernameField.getText(), new String(passwordField.getPassword()));
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    SwingUtilities.invokeLater(this::refresh);
  }

  /** Copies the view model onto the screen. */
  private void refresh() {
    final String error = viewModel.getError();
    if (error == null) {
      // A reset (after logging in, or after signing up with the new username filled in).
      usernameField.setText(viewModel.getUsername());
      passwordField.setText(viewModel.getPassword());
      errorLabel.setText(LoginViewModel.NO_ERROR);
    } else {
      // Keep what the user typed so they can fix it.
      errorLabel.setText(error);
      passwordField.requestFocusInWindow();
      passwordField.selectAll();
    }
  }
}
