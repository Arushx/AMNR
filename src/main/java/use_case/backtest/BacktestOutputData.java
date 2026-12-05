package use_case.backtest;

import java.time.LocalDate;
import java.util.List;

/** The result of a successful backtest, as plain values. Immutable. */
public class BacktestOutputData {

  private final String strategyId;
  private final String strategyName;
  private final List<String> tickers;
  private final List<String> companyNames;
  private final LocalDate startDate;
  private final LocalDate endDate;
  private final int tradingDays;
  private final double totalReturn;
  private final double buyAndHoldReturn;
  private final int tradeCount;
  private final int winningTradeCount;
  private final double winRate;

  /**
   * Creates the output data.
   *
   * @param strategyId the strategy that was run
   * @param strategyName its name, e.g. "Pair trading"
   * @param tickers the stocks' ticker symbols, in the order of the strategy's stock labels; the
   *     first is the one traded
   * @param companyNames each stock's company name, in the same order; may be empty if unknown
   * @param startDate the first trading day of the backtest
   * @param endDate the last trading day of the backtest
   * @param tradingDays how many trading days the backtest covered
   * @param totalReturn the strategy's compounded return, e.g. 0.21 for +21%
   * @param buyAndHoldReturn the return from buying on the first day and selling on the last
   * @param tradeCount how many round trips the strategy made
   * @param winningTradeCount how many of them made money
   * @param winRate winning trades divided by all trades; 0 if there were none
   */
  public BacktestOutputData(
      String strategyId,
      String strategyName,
      List<String> tickers,
      List<String> companyNames,
      LocalDate startDate,
      LocalDate endDate,
      int tradingDays,
      double totalReturn,
      double buyAndHoldReturn,
      int tradeCount,
      int winningTradeCount,
      double winRate) {
    this.strategyId = strategyId;
    this.strategyName = strategyName;
    this.tickers = List.copyOf(tickers);
    this.companyNames = List.copyOf(companyNames);
    this.startDate = startDate;
    this.endDate = endDate;
    this.tradingDays = tradingDays;
    this.totalReturn = totalReturn;
    this.buyAndHoldReturn = buyAndHoldReturn;
    this.tradeCount = tradeCount;
    this.winningTradeCount = winningTradeCount;
    this.winRate = winRate;
  }

  public String getStrategyId() {
    return strategyId;
  }

  public String getStrategyName() {
    return strategyName;
  }

  public List<String> getTickers() {
    return tickers;
  }

  public List<String> getCompanyNames() {
    return companyNames;
  }

  public LocalDate getStartDate() {
    return startDate;
  }

  public LocalDate getEndDate() {
    return endDate;
  }

  public int getTradingDays() {
    return tradingDays;
  }

  public double getTotalReturn() {
    return totalReturn;
  }

  public double getBuyAndHoldReturn() {
    return buyAndHoldReturn;
  }

  public int getTradeCount() {
    return tradeCount;
  }

  public int getWinningTradeCount() {
    return winningTradeCount;
  }

  public double getWinRate() {
    return winRate;
  }
}
