package interface_adapter.signup;

import interface_adapter.ViewModel;

/** What the signup form shows: the three typed fields and the last error. */
public class SignupViewModel extends ViewModel {

  public static final String VIEW_NAME = "sign up";

  public static final String TITLE = "Create account";
  public static final String SUBTITLE = "Pick a username and password to save a watchlist.";
  public static final String USERNAME_LABEL = "Username";
  public static final String PASSWORD_LABEL = "Password";
  public static final String REPEAT_PASSWORD_LABEL = "Repeat password";
  public static final String SIGNUP_BUTTON_LABEL = "SIGN UP";
  public static final String TO_LOGIN_PROMPT = "Already have an account?";
  public static final String TO_LOGIN_BUTTON_LABEL = "BACK TO LOG IN";
  /** Shown in the error line while there is no error, so the line keeps its height. */
  public static final String NO_ERROR = " ";

  private String username = "";
  private String password = "";
  private String repeatPassword = "";
  private String error;

  /** Creates the view model with an empty form and no error. */
  public SignupViewModel() {
    super(VIEW_NAME);
  }

  public String getUsername() {
    return username;
  }

  public void setUsername(String username) {
    this.username = username;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public String getRepeatPassword() {
    return repeatPassword;
  }

  public void setRepeatPassword(String repeatPassword) {
    this.repeatPassword = repeatPassword;
  }

  /**
   * Returns the message to show.
   *
   * @return the error, or null for none
   */
  public String getError() {
    return error;
  }

  public void setError(String error) {
    this.error = error;
  }
}
