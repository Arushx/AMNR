package use_case.logout;

/** Who is logging out. */
public class LogoutInputData {

  private final String username;

  /**
   * Creates the input data.
   *
   * @param username the logged-in user's username
   */
  public LogoutInputData(String username) {
    this.username = username;
  }

  public String getUsername() {
    return username;
  }
}
