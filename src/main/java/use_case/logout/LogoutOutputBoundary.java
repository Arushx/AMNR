package use_case.logout;

/** Receives the result of logging out and prepares what the user sees. */
public interface LogoutOutputBoundary {

  /**
   * Called once the user is logged out.
   *
   * @param outputData who logged out
   */
  void prepareSuccessView(LogoutOutputData outputData);
}
