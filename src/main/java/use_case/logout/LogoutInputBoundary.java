package use_case.logout;

/** Entry point the logout controller calls to run the logout use case. */
public interface LogoutInputBoundary {

  /**
   * Logs the user out. The result is reported through {@link LogoutOutputBoundary}.
   *
   * @param inputData who is logging out
   */
  void execute(LogoutInputData inputData);
}
