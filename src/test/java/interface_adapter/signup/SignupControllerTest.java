package interface_adapter.signup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInputData;

class SignupControllerTest {

  /** Records what the controller passed to the use case. */
  private static class RecordingUseCase implements SignupInputBoundary {
    SignupInputData received;
    boolean switchedToLogin;

    @Override
    public void execute(SignupInputData inputData) {
      received = inputData;
    }

    @Override
    public void switchToLoginView() {
      switchedToLogin = true;
    }
  }

  @Test
  void passesTypedValuesToUseCase() {
    RecordingUseCase useCase = new RecordingUseCase();

    new SignupController(useCase).execute("andrew", "pw", "pw2");

    assertEquals("andrew", useCase.received.getUsername());
    assertEquals("pw", useCase.received.getPassword());
    assertEquals("pw2", useCase.received.getRepeatPassword());
  }

  @Test
  void switchToLoginCallsUseCase() {
    RecordingUseCase useCase = new RecordingUseCase();

    new SignupController(useCase).switchToLoginView();

    assertTrue(useCase.switchedToLogin);
    assertNull(useCase.received);
  }
}
