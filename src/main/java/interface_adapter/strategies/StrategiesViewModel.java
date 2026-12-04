package interface_adapter.strategies;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import use_case.strategy.AfterHoursStrategyFactory;
import use_case.strategy.MomentumStrategyFactory;
import use_case.strategy.PairTradingStrategyFactory;
import use_case.strategy.RandomStrategyFactory;

/**
 * Stores the information the strategies view needs to display.
 *
 * <p>Two presenters write here: the select strategy presenter (which strategy is chosen and which
 * stocks it needs) and the backtest presenter (the result). Every piece of text the view shows
 * comes from here: the fixed labels below, and what the presenters write before calling {@link
 * #firePropertyChanged()}. The view registers with {@link #addPropertyChangeListener} and redraws
 * from the getters when alerted. The view does no formatting of its own.
 */
public class StrategiesViewModel {

  public static final String VIEW_NAME = "strategies";

  /** The strategy ids the view offers, in button order. */
  public static final List<String> STRATEGY_IDS =
      List.of(
          PairTradingStrategyFactory.ID,
          AfterHoursStrategyFactory.ID,
          MomentumStrategyFactory.ID,
          RandomStrategyFactory.ID);
  /** The button label for each id in {@link #STRATEGY_IDS}, in the same order. */
  public static final List<String> STRATEGY_BUTTON_LABELS =
      List.of("PAIR TRADING", "AFTER-HOURS", "TREND", "RANDOM");

  public static final String RUN_BUTTON_LABEL = "▶ RUN BACKTEST";
  public static final String RUNNING_TEXT = "Running backtest…";
  public static final String UNEXPECTED_ERROR_PREFIX = "Something went wrong: ";

  public static final String TOTAL_RETURN_LABEL = "Total return";
  public static final String VERSUS_BUY_AND_HOLD_LABEL = "vs buy & hold";
  public static final String TRADES_LABEL = "Trades";
  public static final String TRADES_DETAIL = "Round trips, one share at a time";
  public static final String WIN_RATE_LABEL = "Win rate";
  /** Shown above the result tiles before a backtest has run. */
  public static final String NO_RESULT_TEXT = "Enter the stocks and run a backtest";
  /** Shown in a result field while there is no result. */
  public static final String NO_VALUE = "—";

  private final PropertyChangeSupport support = new PropertyChangeSupport(this);

  private String selectedStrategyId = "";
  private String strategyName = "";
  private String strategyDescription = "";
  private List<String> stockLabels = List.of();
  private List<String> stockErrors = List.of();
  private String error;

  private String resultTitle = "";
  private String periodText = "";
  private String totalReturnText = "";
  private String buyAndHoldText = "";
  private String versusBuyAndHoldText = "";
  private String tradesText = "";
  private String winRateText = "";
  private String winDetailText = "";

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
   * Returns the share of trades in profit, e.g. "58%", or {@link #NO_VALUE} with no trades.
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

  /**
   * Tells listeners the view model has changed. Fires with no old value so every call notifies,
   * even if nothing differs from last time.
   */
  public void firePropertyChanged() {
    support.firePropertyChange(VIEW_NAME, null, this);
  }

  /**
   * Registers a listener to be told whenever {@link #firePropertyChanged()} is called.
   *
   * @param listener the listener, usually the view
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
