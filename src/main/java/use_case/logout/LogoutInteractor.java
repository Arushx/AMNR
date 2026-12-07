package use_case.logout;

/**
 * Logs the user out.
 *
 * <p>Who is logged in is not stored anywhere, so there is no data access: logging out always
 * succeeds, and the presenter clears what the logged-in user saw.
 */
public class LogoutInteractor implements LogoutInputBoundary {

  private final LogoutOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param presenter receives the result
   */
  public LogoutInteractor(LogoutOutputBoundary presenter) {
    this.presenter = presenter;
  }

  @Override
  public void execute(LogoutInputData inputData) {
    presenter.prepareSuccessView(new LogoutOutputData(inputData.getUsername()));
  }
}
