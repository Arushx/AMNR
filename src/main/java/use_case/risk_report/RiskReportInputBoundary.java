package use_case.risk_report;

/** The "volatility and drawdown risk report" use case, as the controller sees it. */
public interface RiskReportInputBoundary {

  /**
   * Works out how bumpy and risky a stock has been over its recent daily prices.
   *
   * @param inputData the stock
   */
  void execute(RiskReportInputData inputData);
}
