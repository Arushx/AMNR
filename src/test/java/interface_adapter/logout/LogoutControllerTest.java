package interface_adapter.logout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInputData;

class LogoutControllerTest {

  @Test
  void passesUsernameToUseCase() {
    LogoutInputData[] received = new LogoutInputData[1];
    LogoutInputBoundary useCase = inputData -> received[0] = inputData;

    new LogoutController(useCase).execute("andrew");

    assertEquals("andrew", received[0].getUsername());
  }
}
