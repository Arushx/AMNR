package view;

import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupViewModel;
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
 * The create-account screen: a username and the password typed twice. A successful signup goes
 * back to {@link LoginView} with the new username filled in.
 *
 * <p>The view only reads {@link SignupViewModel} and calls {@link SignupController}.
 */
public class SignupView extends JPanel implements PropertyChangeListener {

  private final SignupController controller;
  private final SignupViewModel viewModel;

  private final JTextField usernameField = Theme.textField(20);
  private final JPasswordField passwordField = AuthForm.passwordField();
  private final JPasswordField repeatPasswordField = AuthForm.passwordField();
  private final JLabel errorLabel = AuthForm.errorLabel(SignupViewModel.NO_ERROR);

  /**
   * Creates the screen and registers it with its view model.
   *
   * @param controller runs the signup use case
   * @param viewModel what the form shows
   * @param openLogin called when the user wants to go back to the login screen
   */
  public SignupView(SignupController controller, SignupViewModel viewModel, Runnable openLogin) {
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

    final TuiButton signup =
        new TuiButton(SignupViewModel.SIGNUP_BUTTON_LABEL, TuiButton.Style.PRIMARY);
    signup.addActionListener(event -> submit());
    usernameField.addActionListener(event -> passwordField.requestFocusInWindow());
    passwordField.addActionListener(event -> repeatPasswordField.requestFocusInWindow());
    repeatPasswordField.addActionListener(event -> submit());

    final TuiButton toLogin =
        new TuiButton(SignupViewModel.TO_LOGIN_BUTTON_LABEL, TuiButton.Style.GHOST);
    toLogin.addActionListener(event -> openLogin.run());

    final AuthForm form = new AuthForm();
    form.addField(SignupViewModel.USERNAME_LABEL, usernameField);
    form.addField(SignupViewModel.PASSWORD_LABEL, passwordField);
    form.addField(SignupViewModel.REPEAT_PASSWORD_LABEL, repeatPasswordField);
    add(
        form.build(
            SignupViewModel.TITLE,
            SignupViewModel.SUBTITLE,
            errorLabel,
            signup,
            SignupViewModel.TO_LOGIN_PROMPT,
            toLogin),
        BorderLayout.CENTER);
  }

  /** Puts the cursor in the username field. */
  private void focusFirstField() {
    usernameField.requestFocusInWindow();
  }

  private void submit() {
    controller.execute(
        usernameField.getText(),
        new String(passwordField.getPassword()),
        new String(repeatPasswordField.getPassword()));
  }

  @Override
  public void propertyChange(PropertyChangeEvent event) {
    SwingUtilities.invokeLater(this::refresh);
  }

  /** Copies the view model onto the screen. */
  private void refresh() {
    final String error = viewModel.getError();
    if (error == null) {
      // A reset after a successful signup.
      usernameField.setText(viewModel.getUsername());
      passwordField.setText(viewModel.getPassword());
      repeatPasswordField.setText(viewModel.getRepeatPassword());
      errorLabel.setText(SignupViewModel.NO_ERROR);
    } else {
      // Keep what the user typed so they can fix it.
      errorLabel.setText(error);
    }
  }
}
