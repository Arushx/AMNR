package use_case.risk_report;

/** What the user asked: the risk report for this stock. */
public class RiskReportInputData {

  private final String symbol;

  /**
   * Creates the input.
   *
   * @param symbol the ticker symbol as typed, e.g. "nvda"
   */
  public RiskReportInputData(String symbol) {
    this.symbol = symbol;
  }

  public String getSymbol() {
    return symbol;
  }
}
