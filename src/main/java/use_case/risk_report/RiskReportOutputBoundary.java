package use_case.risk_report;

/** What the use case tells the presenter when it is done. */
public interface RiskReportOutputBoundary {

  /**
   * Called when the report was computed.
   *
   * @param outputData the report
   */
  void prepareSuccessView(RiskReportOutputData outputData);

  /**
   * Called when no report could be made, e.g. an unknown ticker or no price data.
   *
   * @param errorMessage a message that is safe to show to the user
   */
  void prepareFailView(String errorMessage);
}
