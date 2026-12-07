package use_case.logout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LogoutInteractorTest {

  /** Records what the interactor reported. */
  private static class RecordingPresenter implements LogoutOutputBoundary {
    LogoutOutputData success;

    @Override
    public void prepareSuccessView(LogoutOutputData outputData) {
      success = outputData;
    }
  }

  @Test
  void reportsWhoLoggedOut() {
    RecordingPresenter presenter = new RecordingPresenter();

    new LogoutInteractor(presenter).execute(new LogoutInputData("Andrew"));

    assertEquals("Andrew", presenter.success.getUsername());
  }
}
