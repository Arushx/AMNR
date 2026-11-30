package interface_adapter.risk_report;

import use_case.risk_report.RiskReportInputBoundary;
import use_case.risk_report.RiskReportInputData;

/**
 * Turns the ticker the user typed into a call to the risk report use case.
 *
 * <p>Takes a plain string so it has no dependency on Swing; validation happens in the use case.
 */
public class RiskReportController {

  private final RiskReportInputBoundary riskReportUseCase;

  /**
   * Creates the controller.
   *
   * @param riskReportUseCase the use case to run
   */
  public RiskReportController(RiskReportInputBoundary riskReportUseCase) {
    this.riskReportUseCase = riskReportUseCase;
  }

  /**
   * Runs the risk report use case.
   *
   * @param ticker the ticker typed
   */
  public void execute(String ticker) {
    riskReportUseCase.execute(new RiskReportInputData(ticker));
  }
}
