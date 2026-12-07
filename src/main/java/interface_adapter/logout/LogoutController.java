package interface_adapter.logout;

import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInputData;

/** Turns the LOG OUT button into a call to the logout use case. */
public class LogoutController {

  private final LogoutInputBoundary logoutUseCase;

  /**
   * Creates the controller.
   *
   * @param logoutUseCase the use case to run
   */
  public LogoutController(LogoutInputBoundary logoutUseCase) {
    this.logoutUseCase = logoutUseCase;
  }

  /**
   * Runs the logout use case.
   *
   * @param username the logged-in user's username
   */
  public void execute(String username) {
    logoutUseCase.execute(new LogoutInputData(username));
  }
}
