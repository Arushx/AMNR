package interface_adapter.risk_report;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.risk_report.RiskReportInputData;

class RiskReportControllerTest {

  @Test
  void passesTheTypedTickerToTheUseCase() {
    List<RiskReportInputData> received = new ArrayList<>();
    RiskReportController controller = new RiskReportController(received::add);

    controller.execute(" nvda ");

    assertEquals(1, received.size());
    assertEquals(" nvda ", received.get(0).getSymbol());
  }
}
