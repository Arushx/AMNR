package interface_adapter.login;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInputData;

class LoginControllerTest {

  /** Records what the controller passed to the use case. */
  private static class RecordingUseCase implements LoginInputBoundary {
    LoginInputData received;
    boolean switchedToSignup;

    @Override
    public void execute(LoginInputData inputData) {
      received = inputData;
    }

    @Override
    public void switchToSignupView() {
      switchedToSignup = true;
    }
  }

  @Test
  void passesTypedValuesToUseCase() {
    RecordingUseCase useCase = new RecordingUseCase();

    new LoginController(useCase).execute("andrew", "pw");

    assertEquals("andrew", useCase.received.getUsername());
    assertEquals("pw", useCase.received.getPassword());
  }

  @Test
  void switchToSignupCallsUseCase() {
    RecordingUseCase useCase = new RecordingUseCase();

    new LoginController(useCase).switchToSignupView();

    assertTrue(useCase.switchedToSignup);
    assertNull(useCase.received);
  }
}
