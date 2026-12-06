package interface_adapter.strategies;

import java.util.List;

/**
 * Everything the strategies view shows or the user has typed, already formatted. It has three
 * parts:
 *
 * <ul>
 *   <li>the chosen strategy: its id, name, description and the label of each ticker field;
 *   <li>the tickers typed into those fields, which the view stores here as the user types;
 *   <li>the outcome of the last backtest: either the result texts, a message per ticker field for
 *       an unknown symbol, or one error for the request as a whole.
 * </ul>
 *
 * <p>Presenters copy the current state with {@link #StrategiesState(StrategiesState)}, change the
 * copy, and store it with {@link StrategiesViewModel#setState}, so the view never reads a state
 * that is halfway through being updated.
 */
public class StrategiesState {

  private String selectedStrategyId = "";
  private String strategyName = "";
  private String strategyDescription = "";
  private List<String> stockLabels = List.of();
  private List<String> tickers = List.of();
  private List<String> stockErrors = List.of();
  private List<List<String>> suggestionLabels = List.of();
  private List<List<String>> suggestionSymbols = List.of();
  private String error;

  private String resultTitle = "";
  private String periodText = "";
  private String totalReturnText = "";
  private String buyAndHoldText = "";
  private String versusBuyAndHoldText = "";
  private String tradesText = "";
  private String winRateText = "";
  private String winDetailText = "";

  /** Creates an empty state: no strategy chosen, nothing typed, no result. */
  public StrategiesState() {
  }

  /**
   * Creates a copy of another state.
   *
   * @param copy the state to copy
   */
  public StrategiesState(StrategiesState copy) {
    selectedStrategyId = copy.selectedStrategyId;
    strategyName = copy.strategyName;
    strategyDescription = copy.strategyDescription;
    stockLabels = copy.stockLabels;
    tickers = copy.tickers;
    stockErrors = copy.stockErrors;
    suggestionLabels = copy.suggestionLabels;
    suggestionSymbols = copy.suggestionSymbols;
    error = copy.error;
    resultTitle = copy.resultTitle;
    periodText = copy.periodText;
    totalReturnText = copy.totalReturnText;
    buyAndHoldText = copy.buyAndHoldText;
    versusBuyAndHoldText = copy.versusBuyAndHoldText;
    tradesText = copy.tradesText;
    winRateText = copy.winRateText;
    winDetailText = copy.winDetailText;
  }

  /**
   * Returns the chosen strategy's id.
   *
   * @return the id, or "" before a strategy is chosen
   */
  public String getSelectedStrategyId() {
    return selectedStrategyId;
  }

  public void setSelectedStrategyId(String selectedStrategyId) {
    this.selectedStrategyId = selectedStrategyId;
  }

  public String getStrategyName() {
    return strategyName;
  }

  public void setStrategyName(String strategyName) {
    this.strategyName = strategyName;
  }

  public String getStrategyDescription() {
    return strategyDescription;
  }

  public void setStrategyDescription(String strategyDescription) {
    this.strategyDescription = strategyDescription;
  }

  /**
   * Returns the label of each ticker field the chosen strategy needs, in order, e.g. "Traded
   * stock" and "Reference stock". The view shows one field per label.
   *
   * @return the labels; empty before a strategy is chosen
   */
  public List<String> getStockLabels() {
    return stockLabels;
  }

  public void setStockLabels(List<String> stockLabels) {
    this.stockLabels = List.copyOf(stockLabels);
  }

  /**
   * Returns what is typed in each ticker field, in the same order as {@link #getStockLabels()}.
   *
   * @return the text of each field, as typed
   */
  public List<String> getTickers() {
    return tickers;
  }

  public void setTickers(List<String> tickers) {
    this.tickers = List.copyOf(tickers);
  }

  /**
   * Returns the problem with each ticker field, in the same order as {@link #getStockLabels()}.
   *
   * @return one message per field, "" when that field is fine; may be empty when all are fine
   */
  public List<String> getStockErrors() {
    return stockErrors;
  }

  public void setStockErrors(List<String> stockErrors) {
    this.stockErrors = List.copyOf(stockErrors);
  }

  /**
   * Returns, for each ticker field, the stocks to offer when it held a company name or a
   * description instead of a symbol, e.g. "KO  Coca-Cola Co".
   *
   * @return one list per field, in the same order as {@link #getStockLabels()}; may be empty
   */
  public List<List<String>> getSuggestionLabels() {
    return suggestionLabels;
  }

  /**
   * Returns the tickers of {@link #getSuggestionLabels()}, in the same order.
   *
   * @return one list per field; may be empty
   */
  public List<List<String>> getSuggestionSymbols() {
    return suggestionSymbols;
  }

  /**
   * Sets the stocks to offer for each ticker field.
   *
   * @param labels what to show for each stock, one list per field
   * @param symbols each stock's ticker, in the same order
   */
  public void setSuggestions(List<List<String>> labels, List<List<String>> symbols) {
    this.suggestionLabels = List.copyOf(labels);
    this.suggestionSymbols = List.copyOf(symbols);
  }

  /**
   * Returns the error about the request as a whole.
   *
   * @return the message, or null when there is no error
   */
  public String getError() {
    return error;
  }

  /**
   * Sets the error about the request as a whole.
   *
   * @param error the message, or null for none
   */
  public void setError(String error) {
    this.error = error;
  }

  /**
   * Returns what was backtested, e.g. "Pair trading · KO (Coca-Cola Co) vs PEP (PepsiCo Inc)".
   *
   * @return the text, or "" when there is no result
   */
  public String getResultTitle() {
    return resultTitle;
  }

  public void setResultTitle(String resultTitle) {
    this.resultTitle = resultTitle;
  }

  /**
   * Returns the period the backtest covered, e.g. "07 JUL 2026 – 27 NOV 2026 · 100 trading days".
   *
   * @return the text, or "" when there is no result
   */
  public String getPeriodText() {
    return periodText;
  }

  public void setPeriodText(String periodText) {
    this.periodText = periodText;
  }

  /**
   * Returns the strategy's return, e.g. "+4.50%".
   *
   * @return the text, or "" when there is no result
   */
  public String getTotalReturnText() {
    return totalReturnText;
  }

  public void setTotalReturnText(String totalReturnText) {
    this.totalReturnText = totalReturnText;
  }

  /**
   * Returns the buy and hold return, e.g. "Buy & hold +30.00%".
   *
   * @return the text, or "" when there is no result
   */
  public String getBuyAndHoldText() {
    return buyAndHoldText;
  }

  public void setBuyAndHoldText(String buyAndHoldText) {
    this.buyAndHoldText = buyAndHoldText;
  }

  /**
   * Returns how far the strategy beat (or trailed) buy and hold, e.g. "-25.50 pts".
   *
   * @return the text, or "" when there is no result
   */
  public String getVersusBuyAndHoldText() {
    return versusBuyAndHoldText;
  }

  public void setVersusBuyAndHoldText(String versusBuyAndHoldText) {
    this.versusBuyAndHoldText = versusBuyAndHoldText;
  }

  /**
   * Returns the number of round trips, e.g. "12".
   *
   * @return the text, or "" when there is no result
   */
  public String getTradesText() {
    return tradesText;
  }

  public void setTradesText(String tradesText) {
    this.tradesText = tradesText;
  }

  /**
   * Returns the share of trades in profit, e.g. "58%", or {@link StrategiesViewModel#NO_VALUE}
   * with no trades.
   *
   * @return the text, or "" when there is no result
   */
  public String getWinRateText() {
    return winRateText;
  }

  public void setWinRateText(String winRateText) {
    this.winRateText = winRateText;
  }

  /**
   * Returns the win rate's detail, e.g. "7 of 12 trades in profit".
   *
   * @return the text, or "" when there is no result
   */
  public String getWinDetailText() {
    return winDetailText;
  }

  public void setWinDetailText(String winDetailText) {
    this.winDetailText = winDetailText;
  }

  /**
   * Returns whether there is a backtest result to show.
   *
   * @return true once a backtest has succeeded, until the result is cleared
   */
  public boolean hasResult() {
    return !resultTitle.isEmpty();
  }

  /** Empties every result field, so an old result isn't mistaken for the current one. */
  public void clearResult() {
    resultTitle = "";
    periodText = "";
    totalReturnText = "";
    buyAndHoldText = "";
    versusBuyAndHoldText = "";
    tradesText = "";
    winRateText = "";
    winDetailText = "";
  }
}
