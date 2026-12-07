package use_case.logout;

/** The result of logging out. */
public class LogoutOutputData {

  private final String username;

  /**
   * Creates the output data.
   *
   * @param username the user who logged out
   */
  public LogoutOutputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
